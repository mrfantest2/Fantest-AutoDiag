"""In-process diagnostic request/response fixture, strictly synthetic."""
import argparse
import json
import unittest
from deck_synthetic_telemetry import snapshot, SCENARIOS

METRICS = frozenset(("rpm", "speed_kmh", "coolant_c", "battery_v"))

def respond(request, scenario="idle"):
    data = snapshot(scenario)
    result = {key: data[key] for key in (
        "source", "mode", "scenario", "vehicle_connected",
        "protocol_verified", "vehicle_commands_enabled")}
    if not isinstance(request, dict) or set(request) != {"operation", "metric"}:
        return dict(result, ok=False, error="invalid_request")
    if request["operation"] != "read":
        return dict(result, ok=False, error="unsupported_operation")
    metric = request["metric"]
    if not isinstance(metric, str) or metric not in METRICS:
        return dict(result, ok=False, error="unsupported_metric")
    return dict(result, ok=True, metric=metric,
                value=data["telemetry"][metric])

class DiagnosticTests(unittest.TestCase):
    def test_all_metrics(self):
        for scenario in SCENARIOS:
            for metric in METRICS:
                result = respond({"operation": "read", "metric": metric}, scenario)
                self.assertTrue(result["ok"])
                self.assertEqual(result["value"], snapshot(scenario)["telemetry"][metric])

    def test_reject_nonread(self):
        for operation in ("write", "reset", "clear", None):
            self.assertFalse(respond({"operation": operation, "metric": "rpm"})["ok"])

    def test_invalid_metric(self):
        for metric in ("unknown", [], None, 0):
            self.assertEqual(respond({"operation": "read", "metric": metric})["error"],
                             "unsupported_metric")

    def test_invalid_request(self):
        for request in (None, [], {}, {"operation": "read"},
                        {"operation": "read", "metric": "rpm", "extra": True}):
            self.assertEqual(respond(request)["error"], "invalid_request")

    def test_provenance(self):
        for request in (None, {"operation": "read", "metric": "rpm"}):
            result = respond(request)
            self.assertEqual(result["source"], "synthetic")
            for flag in ("vehicle_connected", "protocol_verified", "vehicle_commands_enabled"):
                self.assertFalse(result[flag])

    def test_json_roundtrip(self):
        reply = respond({"operation": "read", "metric": "battery_v"}, "cruise")
        self.assertEqual(json.loads(json.dumps(reply)), reply)

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--scenario", choices=sorted(SCENARIOS), default="idle")
    parser.add_argument("--metric", choices=sorted(METRICS), default="rpm")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.self_test:
        suite = unittest.defaultTestLoader.loadTestsFromTestCase(DiagnosticTests)
        return 0 if unittest.TextTestRunner(verbosity=2).run(suite).wasSuccessful() else 1
    print(json.dumps(respond({"operation": "read", "metric": args.metric}, args.scenario),
                     indent=2))
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
