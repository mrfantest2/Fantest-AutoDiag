# TopScan recorded-event conversion (offline engineering utility)

This utility converts only a selected recording's SQLite row export. It is not a native TOPDON driver, a .live decoder, raw CAN acquisition, or a supported official export API. AutoDiag never accesses TopScan's private database.

Input: UTF-8 lines containing SORT|JSON_LIST_STR, ordered contiguously from zero. The initial row contains parameter metadata; subsequent rows contain index/value deltas. Use only the intended recording's LIVE_DATA_RECORD_DB rows, never an entire account database. Extraction requires authorized device access. Preserve the original recording. This extraction path remains engineering-only: a consumer-available official export from the TopScan app has not been verified as of CP020.

Run:
```
python topscan_recording_csv.py selected-record.ndjson recorded-events.csv --recording-id 1793127825812
python -m unittest discover -s . -v
```

`--recording-id` is optional provenance for the selected recording; it is stamped into the CSV comments only when supplied and never invented. The output always names the offline source, the `TOPSCAN_SORT_JSON_LIST_V1` export format and the originating official app package (`com.topdon.diag.topscan`).

Open the resulting CSV through AutoDiag > Scanner > Recorded (Recorded diagnostics). That is the distinct recorded-OBD-parameters flow; it is separate from the CAN Listener raw-frame importer, which must not receive decoded OBD rows. No root access is needed to open the converted CSV.

The converter retains event order and each recorded display string. It does not invent playback_ms timestamps or extrapolate unchanged parameters into fresh samples. Every unit is explicitly UNVERIFIED, including absent units. No temperature normalization, charting, rate calculation, or physical interpretation is performed. The known real recording contains mixed temperature values/labels, so its metadata must not be treated as physically consistent.

Limits match the Android importer: 1 MiB converter envelope and 5000 parameter events. Unknown deltas, metadata changes, missing sequence rows, malformed input and fields incompatible with the Android CSV reader are rejected. The CLI validates before writing and refuses to overwrite an existing output. It uses Python's standard library only.

Actual private recordings and device/account data must not be committed to the repository or included in public source snapshots. Synthetic unit tests are included.
