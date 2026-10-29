"""Convert a selected TopScan SQLite SORT|JSON_LIST_STR export, offline only.

This is an engineering-only utility. It is not a .live decoder, an adapter
driver, or a supported official export API, and it never accesses TopScan's
private database itself. Never infer sample times, ECU freshness or physical
units from this recording format.

The converter preserves each recorded display string, reconstructs parameter
identity by index, and labels every source unit UNVERIFIED. It invents no
playback timestamps, interpolation, rates or temperature normalization.

Provenance comments: the output always states the offline source, the export
format name (TOPSCAN_SORT_JSON_LIST_V1) and the originating official app
package. --recording-id stamps the selected recording's identifier when the
operator supplies it; it is omitted rather than invented otherwise. The
AutoDiag "Recorded diagnostics" importer reads these comments and rejects
files whose stated format disagrees with this converter.
"""
import argparse
import io
import json
import re

LIMIT = 1048576
SOURCE_APP = 'com.topdon.diag.topscan'


def _provenance_lines(recording_id):
    lines = [
        '# Source: TopScan database recording, offline conversion',
        '# Format: TOPSCAN_SORT_JSON_LIST_V1',
        '# Source-App: ' + SOURCE_APP,
    ]
    if recording_id:
        if not re.fullmatch(r'[A-Za-z0-9._:\-]{1,64}', recording_id):
            raise ValueError('Recording ID must be 1..64 identifier characters')
        lines.append('# Recording-ID: ' + recording_id)
    lines.append('# Values preserved; units UNVERIFIED; event order only; time unknown')
    return lines


def convert(source, target, recording_id=''):
    state = {}
    output = _provenance_lines(recording_id) + ['ecu,measurement,value,unit']
    sequence = 0
    size = 0
    count = 0
    while True:
        line = source.readline(LIMIT + 1)
        if not line:
            break
        size += len(line)
        if size > LIMIT:
            raise ValueError('Input exceeds 1 MiB')
        order, payload = line.rstrip('\n').split('|', 1)
        if int(order) != sequence:
            raise ValueError('Recording rows must be contiguous from zero')
        fields = json.loads(payload)
        if not isinstance(fields, list) or not fields or len(fields) > 512:
            raise ValueError('Expected bounded parameter list')
        seen = set()
        for item in fields:
            if not isinstance(item, dict):
                raise ValueError('Expected parameter object')
            index = item.get('index')
            if type(index) is not int or not 0 <= index < 10000 or index in seen:
                raise ValueError('Invalid or duplicate parameter index')
            seen.add(index)
            if sequence == 0:
                name = item.get('name')
                unit = item.get('conversion_after_unit')
                if not isinstance(name, str) or not isinstance(unit, str):
                    raise ValueError('Initial parameter metadata is required')
                match = re.fullmatch(r'(\$?[0-9A-Fa-f]{3,8}) (.+)', name)
                if not match:
                    raise ValueError('Invalid ECU/name metadata')
                state[index] = (match[1].upper(), match[2], unit)
            elif set(item) != {'index', 'conversion_after_value'}:
                raise ValueError('Unsupported delta schema')
            if index not in state:
                raise ValueError('Delta references unknown parameter')
            value = item.get('conversion_after_value')
            if not isinstance(value, str):
                raise ValueError('Display value must be a string')
            ecu, measurement, unit = state[index]
            columns = (ecu, measurement, value, 'UNVERIFIED source unit: ' + (unit or 'absent'))
            if any(not v.strip() or len(v) > 160 or any(c in v for c in ',\r\n') for v in columns):
                raise ValueError('Unsupported field for Android playback CSV')
            output.append(','.join(columns))
            count += 1
            if count > 5000:
                raise ValueError('Playback exceeds 5000 measurements')
        sequence += 1
    if not count:
        raise ValueError('No recording measurements')
    text = '\n'.join(output) + '\n'
    if len(text.encode('utf-8')) > LIMIT:
        raise ValueError('Output exceeds Android playback limit')
    target.write(text)
    return count


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('input', help='Selected recording SORT|JSON_LIST_STR text')
    parser.add_argument('output', help='New offline playback CSV path')
    parser.add_argument('--recording-id', default='',
                        help='Optional identifier of the selected recording, stamped as provenance')
    args = parser.parse_args()
    # Validate fully before opening the destination; never overwrite an existing file.
    buffer = io.StringIO()
    with open(args.input, encoding='utf-8') as source:
        count = convert(source, buffer, recording_id=args.recording_id)
    with open(args.output, 'x', encoding='utf-8', newline='') as target:
        target.write(buffer.getvalue())
    print(f'{count} recorded parameter events; units unverified; timestamps unavailable')
