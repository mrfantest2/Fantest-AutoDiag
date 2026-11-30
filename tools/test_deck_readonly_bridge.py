"""Security and boundary tests for Deck's read-only USB QA gateway."""
import http.server
import json
import os
import stat
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from pathlib import Path
from unittest import mock

from deck_readonly_bridge import get_or_create_token, inspect_device, make_handler


class ReadOnlyBridgeTests(unittest.TestCase):
    def test_token_random_and_file_private(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder, "token")
            a = get_or_create_token(path)
            b = get_or_create_token(path)
            self.assertEqual(a, b)
            self.assertEqual(len(a), 64)
            self.assertEqual(stat.S_IMODE(path.stat().st_mode), 0o600)

    def test_refuses_exposed_token_file(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder, "token")
            path.write_text("f" * 64 + "\n", encoding="ascii")
            path.chmod(0o644)
            with self.assertRaises(PermissionError):
                get_or_create_token(path)

    def test_regular_file_never_opens(self):
        with tempfile.NamedTemporaryFile() as f:
            status = inspect_device(f.name, 0)
            self.assertFalse(status["serial_open"])
            self.assertFalse(status["device_detected"])
            self.assertFalse(status["vehicle_commands_enabled"])

    def test_serial_device_is_opened_read_only(self):
        fake_stat = mock.Mock(st_mode=stat.S_IFCHR | 0o660)
        with mock.patch("deck_readonly_bridge.os.path.realpath", return_value="/dev/ttyACM7"), \
             mock.patch("deck_readonly_bridge.os.stat", return_value=fake_stat), \
             mock.patch("deck_readonly_bridge.os.open", return_value=123) as opened, \
             mock.patch("deck_readonly_bridge.os.close") as closed:
            status = inspect_device("/dev/serial/by-id/fake", 0)
        self.assertTrue(status["serial_open"])
        self.assertEqual(opened.call_args.args[1] & os.O_ACCMODE, os.O_RDONLY)
        closed.assert_called_once_with(123)
        self.assertFalse(status["protocol_verified"])

    def test_http_requires_bearer_and_rejects_writes(self):
        token = "a" * 64
        server = http.server.HTTPServer(("127.0.0.1", 0), make_handler(token, "/dev/null"))
        port = server.server_address[1]
        task = threading.Thread(target=lambda: [server.handle_request() for _ in range(5)], daemon=True)
        task.start()
        try:
            def request(path, method="GET", secret=None):
                headers = {} if secret is None else {"Authorization": "Bearer " + secret}
                req = urllib.request.Request(f"http://127.0.0.1:{port}{path}", method=method, headers=headers)
                try:
                    with urllib.request.urlopen(req, timeout=3) as response:
                        return response.status, json.load(response)
                except urllib.error.HTTPError as error:
                    with error:
                        return error.code, json.load(error)
            self.assertEqual(request("/v1/status")[0], 401)
            code, payload = request("/v1/status", secret=token)
            self.assertEqual(code, 200)
            self.assertFalse(payload["vehicle_commands_enabled"])
            self.assertEqual(request("/v1/status", method="POST", secret=token)[0], 405)
            self.assertEqual(request("/v1/passive?seconds=999", secret=token)[0], 400)
            self.assertEqual(request("/v1/passive?broken", secret=token)[0], 400)
        finally:
            task.join(timeout=3)
            server.server_close()


if __name__ == "__main__":
    unittest.main()
