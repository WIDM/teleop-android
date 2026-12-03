# Test tools

These are the only copies to maintain: change them here, not in any older copy elsewhere.

Run on the computer that runs the Android emulator. They need Python 3 and websockets 12:

```
pip install -r tools/requirements.txt
```

- `fake_s4_server.py`: a stand-in for the S4 server, no simulator needed. Its default port is 8767; start it with `--port 8766` and connect the app to `10.0.2.2:8766`.
  - `--refuse-reset`: every `reset_scene` is answered `rejected busy` (it still clears the stop first, as the real server does).
  - `--drop-on-estop`: every `estop` is acked, then the connection closes without a `state`, so the phone's STOP is never confirmed.
- `poke_estop.py`: a second client that sends one `estop` (or `estop_reset` with `--reset`), as if another phone pressed STOP. Its default port is 8766.
