#!/usr/bin/env python3
"""One-way TOPDON CDC ACM QA gateway. NEVER writes to the USB serial adapter.

This service binds only to the Steam Deck's loopback interface. Access from the
authorized Redmi QA build requires an explicit ADB reverse mapping and a random
bearer token. It is not an OBD protocol implementation.
"""
import argparse
import http.server
import json
import os
import secrets
import select
import stat
import time
from pathlib import Path
from urllib.parse import parse_qs, urlsplit

DEVICE = "/dev/serial/by-id/usb-1a86_USB_Single_Serial_5A4C032262-if00"
HOST = "127.0.0.1"
PORT = 18762
MAX_CAPTURE_SECONDS = 5
MAX_CAPTURE_BYTES = 2048


def get_or_create_token(path):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    try:
        fd = os.open(str(path), os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    except FileExistsError:
        pass
    else:
        with os.fdopen(fd, "w", encoding="ascii") as stream:
            stream.write(secrets.token_hex(32) + "\n")
    mode = path.stat().st_mode
    if (mode & 0o077) or not stat.S_ISREG(mode):
        raise PermissionError("Token must be a regular file with no group/other access")
    token = path.read_text(encoding="ascii").strip()
    if len(token) != 64 or any(c not in "0123456789abcdef" for c in token):
        raise ValueError("Invalid token; refusing to serve")
    return token


def inspect_device(device=DEVICE, duration=0.0):
    """Read-only, bounded capture of unsolicited bytes. No configuration writes."""
    result = {
        "device_detected": False,
        "serial_open": False,
        "passive_rx_bytes": 0,
        "passive_sample_hex": "",
        "protocol_verified": False,
        "vehicle_connected": False,
        "vehicle_commands_enabled": False,
        "mode": "read_only",
    }
    try:
        real = os.path.realpath(device)
        st = os.stat(real)
        if not stat.S_ISCHR(st.st_mode) or not real.startswith("/dev/ttyACM"):
            raise OSError("Unexpected serial device")
        result["device_detected"] = True
        fd = os.open(real, os.O_RDONLY | os.O_NONBLOCK | os.O_NOCTTY | os.O_CLOEXEC)
        try:
            result["serial_open"] = True
            until = time.monotonic() + min(max(duration, 0), MAX_CAPTURE_SECONDS)
            sample = bytearray()
            received = 0
            while time.monotonic() < until and received < MAX_CAPTURE_BYTES:
                ready, _, _ = select.select([fd], [], [], min(0.25, max(0, until - time.monotonic())))
                if not ready:
                    continue
                try:
                    chunk = os.read(fd, min(512, MAX_CAPTURE_BYTES - received))
                except BlockingIOError:
                    continue
                if not chunk:
                    break
                received += len(chunk)
                if len(sample) < 128:
                    sample.extend(chunk[:128 - len(sample)])
            result["passive_rx_bytes"] = received
            result["passive_sample_hex"] = sample.hex()
        finally:
            os.close(fd)
    except (OSError, ValueError) as error:
        result["error"] = type(error).__name__
    return result


def make_handler(token, device):
    class Handler(http.server.BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def log_message(self, fmt, *args):
            pass  # Do not log bearer credentials or captured bytes.

        def send_json(self, code, payload):
            raw = json.dumps(payload, separators=(",", ":"), sort_keys=True).encode("utf-8")
            self.send_response(code)
            self.send_header("Content-Type", "application/json")
            self.send_header("Cache-Control", "no-store")
            self.send_header("X-Content-Type-Options", "nosniff")
            self.send_header("Content-Length", str(len(raw)))
            self.send_header("Connection", "close")
            self.end_headers()
            self.wfile.write(raw)
            self.close_connection = True

        def do_GET(self):
            supplied = self.headers.get("Authorization", "")
            if not secrets.compare_digest(supplied, "Bearer " + token):
                self.send_json(401, {"error": "unauthorized"})
                return
            url = urlsplit(self.path)
            if url.path == "/v1/status":
                if url.query:
                    self.send_json(400, {"error": "no_query_allowed"})
                else:
                    self.send_json(200, inspect_device(device))
            elif url.path == "/v1/passive":
                try:
                    params = parse_qs(url.query, strict_parsing=True)
                except ValueError:
                    self.send_json(400, {"error": "invalid_duration"})
                    return
                if set(params) != {"seconds"} or len(params["seconds"]) != 1:
                    self.send_json(400, {"error": "invalid_duration"})
                    return
                try:
                    seconds = float(params["seconds"][0])
                    if not 0 <= seconds <= MAX_CAPTURE_SECONDS:
                        raise ValueError()
                except ValueError:
                    self.send_json(400, {"error": "invalid_duration"})
                    return
                self.send_json(200, inspect_device(device, seconds))
            else:
                self.send_json(404, {"error": "not_found"})

        def do_POST(self):
            self.send_json(405, {"error": "read_only"})

        def do_PUT(self):
            self.send_json(405, {"error": "read_only"})

    return Handler


def serve(token_path, device=DEVICE, port=PORT, seconds=180):
    token = get_or_create_token(token_path)
    server = http.server.HTTPServer((HOST, port), make_handler(token, device))
    server.timeout = 0.5
    until = time.monotonic() + seconds
    print(f"LISTEN={HOST}:{port} AUTH=REQUIRED READ_ONLY=true TTL_SECONDS={seconds}", flush=True)
    try:
        while time.monotonic() < until:
            server.handle_request()
    finally:
        server.server_close()
        print("BRIDGE_STOPPED=true", flush=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--token-file", default=str(Path.home() / ".local/share/fantest/topdon-qa.token"))
    parser.add_argument("--seconds", type=int, default=180)
    parser.add_argument("--port", type=int, default=PORT)
    args = parser.parse_args()
    if not 1 <= args.seconds <= 300:
        parser.error("--seconds must be 1..300")
    if not 1024 <= args.port <= 65535:
        parser.error("--port must be 1024..65535")
    serve(args.token_file, port=args.port, seconds=args.seconds)


if __name__ == "__main__":
    main()
