"""Second client for testing: sends one `estop` (or `estop_reset`) to the server,
as if another phone pressed STOP. Use it to check that the app follows the
server's E-stop state.

    python tools/poke_estop.py                 # estop on ws://127.0.0.1:8766
    python tools/poke_estop.py --reset         # estop_reset instead
    python tools/poke_estop.py --port 8767     # other port
"""

import argparse
import asyncio
import json
import time

import websockets


def msg(kind, seq, payload):
    return json.dumps({"v": 1, "type": kind, "ts": int(time.time() * 1000), "seq": seq, "payload": payload})


async def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=8766)
    parser.add_argument("--reset", action="store_true", help="send estop_reset instead of estop")
    args = parser.parse_args()
    kind = "estop_reset" if args.reset else "estop"
    async with websockets.connect(f"ws://{args.host}:{args.port}") as ws:
        await ws.send(msg("hello", 1, {"client": "phone", "name": "poke-estop"}))
        await ws.send(msg(kind, 2, {}))
        end = time.time() + 1.0
        while time.time() < end:
            try:
                reply = json.loads(await asyncio.wait_for(ws.recv(), end - time.time()))
            except asyncio.TimeoutError:
                break
            if reply.get("type") in ("ack", "error"):
                print(reply["type"], json.dumps(reply.get("payload")))


if __name__ == "__main__":
    asyncio.run(main())
