"""Fake S4 server for A-23 / A-24 (no Isaac Sim needed).

Answers like the real S4 for: hello, test, jog_start / jog_keepalive / jog_stop,
gripper_jog_start / jog_keepalive / gripper_jog_stop, estop, estop_reset and
reset_scene. It does not move a real arm; it prints every message it receives,
moves a pretend ee_pos while a jog hold is alive, and changes the `gripper` label
while a gripper hold is alive.

Run (Python 3 with websockets 12: pip install -r tools/requirements.txt):
    python tools/fake_s4_server.py --port 8766    # the default port is 8767
    python tools/fake_s4_server.py --port 8766 --refuse-reset    # every reset_scene is refused busy
    python tools/fake_s4_server.py --port 8766 --drop-on-estop   # every estop is acked, then the connection closes
From the Android emulator connect to 10.0.2.2:8766
"""

import argparse
import asyncio
import json
import time

import websockets

WATCHDOG_S = 0.75          # hold ends 750 ms after the last keepalive
STATE_SILENCE_S = 0.2      # push state after 200 ms of silence
SPEED_M_S = {"fine": 0.01, "coarse": 0.04}
AXES = {"x": 0, "y": 1, "z": 2}
BOX = [(-0.059, 0.101), (-0.221, -0.061), (0.080, 0.240)]
START_POS = [0.021, -0.141, 0.160]
GRIPPER_ACTIONS = ("open", "close")
RESET_S = 1.7              # the lab server takes about 1.7 s to reset the scene
REFUSE_RESET = False       # set by --refuse-reset
DROP_ON_ESTOP = False      # set by --drop-on-estop


def now_ms():
    return int(time.time() * 1000)


class Sim:
    def __init__(self):
        self.ee_pos = list(START_POS)
        self.gripper = "closed"   # label of the last gripper command, like the real S4
        self.estop = False
        self.estop_at = 0.0
        # {"conn", "seq", "kind": "jog"|"gripper_jog", "deadline", + axis/dir/step or action/step}
        self.hold = None
        self.resetting = False
        self.episode = 0
        self.out_seq = 0


SIM = Sim()


async def send(conn, msg_type, payload, seq):
    msg = {"v": 1, "type": msg_type, "ts": now_ms(), "seq": seq, "payload": payload}
    await conn.ws.send(json.dumps(msg))
    if msg_type not in ("state", "test"):
        print(f"  -> {msg_type} {json.dumps(payload)}")


def ik_label():
    if SIM.resetting:
        return "resetting"
    if SIM.hold:
        return "gripper_jogging" if SIM.hold["kind"] == "gripper_jog" else "jogging"
    return "estop" if SIM.estop else "idle"


def state_payload():
    return {
        "ee_pos": [round(v, 4) for v in SIM.ee_pos],
        "gripper": SIM.gripper,
        "ik": ik_label(),
        "estop": SIM.estop,
        "episode": SIM.episode,
        "rec": "none",
    }


async def send_state(conn):
    await send(conn, "state", state_payload(), conn.last_seq)


async def end_hold(status, reason):
    hold = SIM.hold
    if hold is None:
        return
    SIM.hold = None
    conn = hold["conn"]
    await send(conn, "ack", {"seq": hold["seq"], "status": status, "reason": reason}, hold["seq"])
    await send_state(conn)


class Conn:
    def __init__(self, ws):
        self.ws = ws
        self.last_seq = 0
        self.last_rx = time.monotonic()
        self.said_hello = False


async def handle_message(conn, msg):
    kind = msg.get("type")
    seq = msg.get("seq")
    payload = msg.get("payload", {})
    if not isinstance(seq, int) or seq <= conn.last_seq:
        print(f"  (dropped {kind}: seq {seq} not larger than {conn.last_seq})")
        return
    conn.last_seq = seq
    if kind != "test":
        print(f"<- {kind} seq={seq} {json.dumps(payload)}")

    def ack(status, reason):
        return send(conn, "ack", {"seq": seq, "status": status, "reason": reason}, seq)

    if not conn.said_hello:
        if kind != "hello" or set(payload) != {"client", "name"}:
            await send(conn, "error", {"code": "hello_required", "msg": "first message must be hello"}, seq)
            return
        conn.said_hello = True
        await send(conn, "welcome", {"session": "fake-session", "config": {"coarse_cm": 2.0, "fine_cm": 0.5}}, seq)
        await send_state(conn)
        return

    if kind == "test":
        await conn.ws.send(json.dumps(msg))          # echo unchanged
    elif kind == "jog_start":
        if SIM.estop:
            await ack("rejected", "estop_active")
        elif SIM.resetting:
            await ack("rejected", "sim_not_ready")
        elif SIM.hold is not None:
            await ack("rejected", "busy")
        elif (set(payload) - {"frame"} != {"axis", "dir", "step"}
              or payload.get("axis") not in AXES
              or payload.get("dir") not in (-1, 1) or type(payload.get("dir")) is not int
              or payload.get("step") not in SPEED_M_S):
            await ack("rejected", "invalid_jog_start")
        else:
            SIM.hold = dict(conn=conn, seq=seq, kind="jog", axis=payload["axis"], dir=payload["dir"],
                            step=payload["step"], deadline=time.monotonic() + WATCHDOG_S)
            # accepted = silence (no ack now)
    elif kind == "gripper_jog_start":
        if SIM.estop:
            await ack("rejected", "estop_active")
        elif SIM.resetting:
            await ack("rejected", "sim_not_ready")
        elif SIM.hold is not None:
            await ack("rejected", "busy")
        elif (set(payload) != {"action", "step"}
              or payload.get("action") not in GRIPPER_ACTIONS
              or payload.get("step") not in SPEED_M_S):
            await ack("rejected", "invalid_gripper_jog_start")
        else:
            SIM.hold = dict(conn=conn, seq=seq, kind="gripper_jog", action=payload["action"],
                            step=payload["step"], deadline=time.monotonic() + WATCHDOG_S)
            SIM.gripper = payload["action"]
            # accepted = silence (no ack now)
    elif kind == "jog_keepalive":
        # keeps a jog hold and a gripper hold alive alike
        if SIM.estop:
            await ack("rejected", "estop_active")
        elif SIM.hold and SIM.hold["conn"] is conn:
            SIM.hold["deadline"] = time.monotonic() + WATCHDOG_S
    elif kind in ("jog_stop", "gripper_jog_stop"):
        hold_kind = kind[:-len("_stop")]             # "jog" or "gripper_jog"
        if SIM.estop:
            await ack("rejected", "estop_active")
        elif SIM.hold and SIM.hold["conn"] is conn and SIM.hold["kind"] == hold_kind:
            await ack("ok", f"{hold_kind}_stop_requested")
            await send_state(conn)
            await asyncio.sleep(0.03)                  # "one or two physics steps"
            await end_hold("ok", f"{hold_kind}_stopped")
        else:
            await ack("rejected", f"{hold_kind}_not_active")
    elif kind == "reset_scene":
        # PROTOCOL "The emergency stop": reset_scene clears the stop as soon as the server reads it,
        # even when it then refuses the reset (so --refuse-reset clears it too).
        was_stopped = SIM.estop
        SIM.estop = False
        if was_stopped:
            print("  !! reset_scene read during estop -> estop cleared")
        refusal = None
        if REFUSE_RESET:
            refusal = "busy"                           # --refuse-reset: test the phone's failure path
        elif SIM.hold is not None:
            refusal = "busy"
        elif SIM.resetting:
            refusal = "sim_not_ready"
        if refusal is not None:
            await ack("rejected", refusal)
            if was_stopped:
                await send_state(conn)                 # the phone learns estop: false
        else:
            SIM.resetting = True
            await send_state(conn)
            asyncio.create_task(finish_reset(conn, seq))
    elif kind == "estop":
        SIM.estop = True
        SIM.estop_at = time.monotonic()
        await ack("ok", "estop_engaged")
        if DROP_ON_ESTOP:                              # --drop-on-estop: no state ever confirms the STOP
            SIM.hold = None
            print("  !! --drop-on-estop: closing the connection without a state")
            await conn.ws.close()
            return
        await send_state(conn)
        await end_hold("rejected", "estop")
    elif kind == "estop_reset":
        if not SIM.estop:
            await ack("rejected", "estop_not_active")
        elif time.monotonic() - SIM.estop_at < 1 / 60:
            await ack("rejected", "estop_not_frozen")
        else:
            SIM.estop = False
            await ack("ok", "estop_reset")
            await send_state(conn)
    else:
        await send(conn, "error", {"code": "unknown_type", "msg": f"unsupported type={kind}"}, seq)


async def finish_reset(conn, seq):
    await asyncio.sleep(RESET_S)
    SIM.ee_pos = list(START_POS)
    SIM.gripper = "closed"
    SIM.episode += 1
    SIM.resetting = False
    print(f"  .. scene reset done (episode {SIM.episode})")
    try:
        await send(conn, "ack", {"seq": seq, "status": "ok", "reason": "scene_reset"}, seq)
        await send_state(conn)
    except websockets.ConnectionClosed:
        pass


async def physics_loop():
    dt = 1 / 30
    while True:
        await asyncio.sleep(dt)
        hold = SIM.hold
        if hold is None:
            continue
        if time.monotonic() > hold["deadline"]:
            print("  !! watchdog: no keepalive for 750 ms")
            await end_hold("rejected", f"{hold['kind']}_watchdog_timeout")
            continue
        if hold["kind"] != "jog":
            continue                                   # a gripper hold does not move ee_pos
        i = AXES[hold["axis"]]
        lo, hi = BOX[i]
        SIM.ee_pos[i] = min(hi, max(lo, SIM.ee_pos[i] + hold["dir"] * SPEED_M_S[hold["step"]] * dt))


async def state_pusher(conn):
    while True:
        await asyncio.sleep(0.05)
        if conn.said_hello and time.monotonic() - conn.last_rx >= STATE_SILENCE_S:
            await send_state(conn)
            conn.last_rx = time.monotonic() - STATE_SILENCE_S + 0.2   # next one in 200 ms


async def handler(ws, path=None):
    conn = Conn(ws)
    print(f"== client connected {ws.remote_address}")
    pusher = asyncio.create_task(state_pusher(conn))
    try:
        async for text in ws:
            conn.last_rx = time.monotonic()
            try:
                msg = json.loads(text)
            except json.JSONDecodeError:
                print(f"  (not JSON: {text!r})")
                continue
            await handle_message(conn, msg)
    except websockets.ConnectionClosed:
        pass
    finally:
        pusher.cancel()
        if SIM.hold and SIM.hold["conn"] is conn:
            SIM.hold = None
            SIM.estop = True          # real S4: owner dropped mid-hold -> E-stop
            print("  !! owner dropped mid-hold -> estop latched")
        print("== client disconnected")


async def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=8767)
    parser.add_argument("--refuse-reset", action="store_true",
                        help="answer every reset_scene with rejected busy")
    parser.add_argument("--drop-on-estop", action="store_true",
                        help="answer every estop with its ack, then close the connection without a state")
    args = parser.parse_args()
    global REFUSE_RESET, DROP_ON_ESTOP
    DROP_ON_ESTOP = args.drop_on_estop
    if DROP_ON_ESTOP:
        print("(--drop-on-estop: every estop is acked, then the connection is closed without a state)")
    REFUSE_RESET = args.refuse_reset
    if REFUSE_RESET:
        print("(--refuse-reset: every reset_scene is answered rejected busy)")
    async with websockets.serve(handler, args.host, args.port):
        print(f"FAKE S4 READY ws://{args.host}:{args.port}  (emulator: ws://10.0.2.2:{args.port})")
        await physics_loop()


if __name__ == "__main__":
    asyncio.run(main())