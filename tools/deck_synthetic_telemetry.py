"""Offline synthetic telemetry fixture; no serial, Bluetooth, CAN or vehicle I/O."""
import argparse
import json
import unittest

SCENARIOS = {
    "idle": {"rpm": 850, "speed_kmh": 0, "coolant_c": 87, "battery_v": 13.8},
    "cruise": {"rpm": 2200, "speed_kmh": 65, "coolant_c": 91, "battery_v": 14.1},
    "parked": {"rpm": 0, "speed_kmh": 0, "coolant_c": 25, "battery_v": 12.6},
}

def snapshot(scenario):
    if scenario not in SCENARIOS:
        raise ValueError("Unknown synthetic scenario")
    return {
        "source": "synthetic",
        "mode": "offline_simulation",
        "scenario": scenario,
        "vehicle_connected": False,
        "protocol_verified": False,
        "vehicle_commands_enabled": False,
        "telemetry": dict(SCENARIOS[scenario]),
    }

class FixtureTests(unittest.TestCase):
    def test_idle(self):
        self.assertEqual(snapshot("idle")["telemetry"]["rpm"], 850)

    def test_cruise(self):
        self.assertEqual(snapshot("cruise")["telemetry"]["speed_kmh"], 65)

    def test_parked(self):
        self.assertEqual(snapshot("parked")["telemetry"]["rpm"], 0)

    def test_never_claims_hardware(self):
        for scenario in SCENARIOS:
            data = snapshot(scenario)
            self.assertEqual(data["source"], "synthetic")
            self.assertFalse(data["vehicle_connected"])
            self.assertFalse(data["protocol_verified"])
            self.assertFalse(data["vehicle_commands_enabled"])

    def test_unknown(self):
        with self.assertRaises(ValueError):
            snapshot("invalid")

    def test_isolated_snapshot(self):
        snapshot("idle")["telemetry"]["rpm"] = 1
        self.assertEqual(snapshot("idle")["telemetry"]["rpm"], 850)

    def test_json_roundtrip(self):
        data = snapshot("cruise")
        self.assertEqual(json.loads(json.dumps(data)), data)

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--scenario", choices=sorted(SCENARIOS), default="idle")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.self_test:
        suite = unittest.defaultTestLoader.loadTestsFromTestCase(FixtureTests)
        return 0 if unittest.TextTestRunner(verbosity=2).run(suite).wasSuccessful() else 1
    print(json.dumps(snapshot(args.scenario), indent=2))
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
