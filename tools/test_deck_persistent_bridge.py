import importlib.util
import os
import stat
import tempfile
import unittest
from pathlib import Path
from unittest import mock

spec=importlib.util.spec_from_file_location("bridge",str(Path(__file__).with_name("deck_persistent_bridge.py")))
bridge=importlib.util.module_from_spec(spec)
spec.loader.exec_module(bridge)

class PersistentBridgeTests(unittest.TestCase):
    def test_private_token(self):
        with tempfile.TemporaryDirectory() as p:
            f=Path(p)/"secret"
            a=bridge.token_from_file(f)
            self.assertEqual(a,bridge.token_from_file(f))
            self.assertEqual(len(a),64)
            self.assertEqual(stat.S_IMODE(f.stat().st_mode),0o600)
    def test_missing_usb(self):
        d=bridge.DeviceState("/dev/serial/by-id/missing-fantest")
        d.tick()
        self.assertEqual(d.state,"DISCONNECTED")
        self.assertFalse(d.snapshot()["serial_open"])
    def test_permission_failure(self):
        d=bridge.DeviceState()
        fake=mock.Mock(st_mode=stat.S_IFCHR|0o660,st_dev=1,st_ino=2)
        with mock.patch.object(bridge.os.path,"realpath",return_value="/dev/ttyACM1"),mock.patch.object(bridge.os,"stat",return_value=fake),mock.patch.object(bridge.os,"open",side_effect=PermissionError()):
            d.tick()
        self.assertEqual(d.state,"RECOVERING")
        self.assertIsNone(d.fd)
    def test_open_and_close(self):
        d=bridge.DeviceState()
        fake=mock.Mock(st_mode=stat.S_IFCHR|0o660,st_dev=1,st_ino=2)
        with mock.patch.object(bridge.os.path,"realpath",return_value="/dev/ttyACM1"),mock.patch.object(bridge.os,"stat",return_value=fake),mock.patch.object(bridge.os,"open",return_value=19) as op,mock.patch.object(bridge.os,"fstat",return_value=fake),mock.patch.object(bridge.os,"close") as cl:
            d.tick()
            self.assertEqual(d.state,"CONNECTED")
            self.assertEqual(op.call_args.args[1]&os.O_ACCMODE,os.O_RDONLY)
            d.close()
            cl.assert_called_once_with(19)
    def test_bounded_backoff(self):
        d=bridge.DeviceState("/dev/serial/by-id/missing-fantest")
        for i in range(20):
            d.next_retry=0
            d.tick()
        self.assertLessEqual(d.next_retry-bridge.time.monotonic(),38)
        self.assertLessEqual(d.failures,7)
if __name__=="__main__":unittest.main()