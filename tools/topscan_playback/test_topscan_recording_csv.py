import io
import json
import unittest
from topscan_recording_csv import convert


def record(order, fields):
    return str(order) + '|' + json.dumps(fields) + '\n'


class RecordingTests(unittest.TestCase):
    def initial(self):
        return {'index': 7, 'name': '$7E8 Engine coolant temperature',
                'conversion_after_value': '195.8', 'conversion_after_unit': 'deg.C'}

    def test_delta_keeps_identity_and_flags_units_without_converting(self):
        source = record(0, [self.initial()]) + record(1, [{'index': 7, 'conversion_after_value': '91'}])
        target = io.StringIO()
        self.assertEqual(2, convert(io.StringIO(source), target))
        lines = target.getvalue().splitlines()
        self.assertIn('$7E8,Engine coolant temperature,195.8,UNVERIFIED source unit: deg.C', lines)
        self.assertIn('$7E8,Engine coolant temperature,91,UNVERIFIED source unit: deg.C', lines)
        self.assertNotIn('playback_ms', target.getvalue())

    def test_unknown_delta_is_rejected(self):
        with self.assertRaises(ValueError):
            convert(io.StringIO(record(0, [{'index': 3, 'conversion_after_value': '9'}])), io.StringIO())

    def test_out_of_order_is_rejected(self):
        source = record(1, [self.initial()]) + record(0, [self.initial()])
        with self.assertRaises(ValueError):
            convert(io.StringIO(source), io.StringIO())

    def test_comma_field_is_rejected_for_android_csv_compatibility(self):
        p = self.initial(); p['name'] = '$7E8 Bad,name'
        with self.assertRaises(ValueError):
            convert(io.StringIO(record(0, [p])), io.StringIO())

    def test_missing_unit_is_explicit(self):
        p = self.initial(); p['conversion_after_unit'] = ''
        target = io.StringIO(); convert(io.StringIO(record(0, [p])), target)
        self.assertIn('UNVERIFIED source unit: absent', target.getvalue())

    def test_empty_input_is_rejected(self):
        with self.assertRaises(ValueError):
            convert(io.StringIO(''), io.StringIO())


if __name__ == '__main__':
    unittest.main()
