import io
import json
import unittest
from topscan_recording_csv import SOURCE_APP, convert


def record(order, fields):
    return str(order) + '|' + json.dumps(fields) + '\n'


class RecordingTests(unittest.TestCase):
    def initial(self):
        return {'index': 7, 'name': '$7E8 Engine coolant temperature',
                'conversion_after_value': '195.8', 'conversion_after_unit': 'deg.C'}

    def synthetic(self):
        """Synthetic QA values; format-true, no real vehicle data."""
        return {'index': 3, 'name': '$7E0 Engine speed',
                'conversion_after_value': '1200', 'conversion_after_unit': 'rpm'}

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

    def test_provenance_is_stamped_and_recording_id_only_when_supplied(self):
        with_id = io.StringIO()
        convert(io.StringIO(record(0, [self.synthetic()])), with_id, recording_id='1793127825812')
        lines = with_id.getvalue().splitlines()
        self.assertIn('# Source: TopScan database recording, offline conversion', lines)
        self.assertIn('# Format: TOPSCAN_SORT_JSON_LIST_V1', lines)
        self.assertIn('# Source-App: ' + SOURCE_APP, lines)
        self.assertIn('# Recording-ID: 1793127825812', lines)
        self.assertIn('$7E0,Engine speed,1200,UNVERIFIED source unit: rpm', lines)

    def test_recording_id_omitted_not_invented(self):
        target = io.StringIO()
        convert(io.StringIO(record(0, [self.synthetic()])), target)
        self.assertNotIn('Recording-ID', target.getvalue())
        self.assertIn('# Source-App: ' + SOURCE_APP, target.getvalue())

    def test_invalid_recording_id_is_rejected(self):
        with self.assertRaises(ValueError):
            convert(io.StringIO(record(0, [self.synthetic()])), io.StringIO(),
                    recording_id='bad id with spaces')
        with self.assertRaises(ValueError):
            convert(io.StringIO(record(0, [self.synthetic()])), io.StringIO(), recording_id='X' * 65)

    def test_output_stays_within_converter_limit(self):
        rows = record(0, [{'index': i, 'name': '$7E8 Parameter label %d' % i,
                           'conversion_after_value': '1', 'conversion_after_unit': 'u'}
                          for i in range(200)])
        target = io.StringIO()
        count = convert(io.StringIO(rows), target)
        self.assertEqual(200, count)
        self.assertLessEqual(len(target.getvalue().encode('utf-8')), 1048576)


if __name__ == '__main__':
    unittest.main()
