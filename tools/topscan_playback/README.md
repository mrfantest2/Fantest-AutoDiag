# TopScan recorded-event conversion (offline engineering utility)

This utility converts only a selected recording's SQLite row export. It is not a native TOPDON driver, a .live decoder, raw CAN acquisition, or a supported official export API. AutoDiag never accesses TopScan's private database.

Input: UTF-8 lines containing SORT|JSON_LIST_STR, ordered contiguously from zero. The initial row contains parameter metadata; subsequent rows contain index/value deltas. Use only the intended recording's LIVE_DATA_RECORD_DB rows, never an entire account database. Extraction requires authorized device access. Preserve the original recording.

Run:
```
python topscan_recording_csv.py selected-record.ndjson recorded-events.csv
python -m unittest discover -s . -v
```

Open the resulting CSV through AutoDiag > CAN Listener > TOPDON Playback > Choose CSV. This is the separate offline parameter viewer, not Import CSV for raw CAN frames. No root access is needed to open the converted CSV.

The converter retains event order and each recorded display string. It does not invent playback_ms timestamps or extrapolate unchanged parameters into fresh samples. Every unit is explicitly UNVERIFIED, including absent units. No temperature normalization, charting, rate calculation, or physical interpretation is performed. The current recording contains mixed temperature values/labels, so its metadata must not be treated as physically consistent.

Limits match the Android viewer: 1 MiB and 5000 parameter events. Unknown deltas, metadata changes, missing sequence rows, malformed input and fields incompatible with the simple Android CSV reader are rejected. The CLI validates before writing and refuses to overwrite an existing output. It uses Python's standard library only.

Actual private recordings and device/account data must not be committed to the repository or included in public source snapshots. Synthetic unit tests are included.
