import argparse, csv, json, re, subprocess, xml.etree.ElementTree as ET
from pathlib import Path
from datetime import datetime, timezone

ECU = re.compile(r"^(\$[0-9A-Fa-f]{3,8})\s+(.+)$")

def extract(xml_text):
    root = ET.fromstring(xml_text)
    values = [(n.get("text") or "").strip() for n in root.iter("node")]
    values = [v for v in values if v]
    rows = []
    for i, label in enumerate(values[:-1]):
        m = ECU.match(label)
        if not m: continue
        value = values[i + 1]
        if ECU.match(value): continue
        number = re.fullmatch(r"([+-]?\d+(?:\.\d+)?)\s*(%|°F|°C|rpm|km/h|mph|V)?", value)
        if number:
            rows.append((m.group(1).upper(), m.group(2), number.group(1), number.group(2) or ""))
        elif value in ("Off", "On", "CL", "OL", "--"):
            rows.append((m.group(1).upper(), m.group(2), value, ""))
    return rows

def adb(serial, *args):
    return subprocess.run(["adb", "-s", serial, *args], capture_output=True, check=True, timeout=35).stdout

def capture(serial, out):
    out.mkdir(parents=True, exist_ok=True)
    meta = {"captured_utc": datetime.now(timezone.utc).isoformat(),
            "source": "TOPDON visible playback", "playback_ms": None,
            "timestamp_note": "Capture time is not playback time",
            "method": "Read-only ADB screenshot and accessibility hierarchy"}
    (out / "screen.png").write_bytes(adb(serial, "exec-out", "screencap", "-p"))
    try:
        adb(serial, "shell", "uiautomator", "dump", "/sdcard/cp015-evidence.xml")
        xml = adb(serial, "exec-out", "cat", "/sdcard/cp015-evidence.xml").decode("utf-8")
        (out / "hierarchy.xml").write_text(xml, encoding="utf-8")
        rows = extract(xml)
        if rows:
            with (out / "measurements.csv").open("w", newline="", encoding="utf-8") as f:
                writer = csv.writer(f)
                writer.writerow(["ecu", "measurement", "value", "unit"])
                writer.writerows(rows)
        meta["extracted_rows"] = len(rows)
    except (subprocess.SubprocessError, ET.ParseError, UnicodeError) as e:
        meta["hierarchy_error"] = str(e)
        meta["extracted_rows"] = 0
    (out / "metadata.json").write_text(json.dumps(meta, indent=2), encoding="utf-8")
    return meta

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--serial", required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    print(json.dumps(capture(args.serial, args.out), indent=2))

