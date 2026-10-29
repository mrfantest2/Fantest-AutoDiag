#!/usr/bin/env python3
"""Fail if a packaged 64-bit ELF is not ready for 16 KB Android pages."""
import struct
import sys
import zipfile

def verify(path):
    checked = 0
    failures = []
    with zipfile.ZipFile(path) as apk:
        for entry in apk.infolist():
            if not entry.filename.startswith(("lib/arm64-v8a/", "lib/x86_64/")) or not entry.filename.endswith(".so"):
                continue
            checked += 1
            data = apk.read(entry)
            if data[:6] != b"\x7fELF\x02\x01":
                failures.append(entry.filename + ": expected little-endian ELF64")
                continue
            phoff = struct.unpack_from("<Q", data, 32)[0]
            size, count = struct.unpack_from("<HH", data, 54)
            loads = 0
            for i in range(count):
                kind, flags, offset, vaddr, paddr, filesz, memsz, align = struct.unpack_from("<IIQQQQQQ", data, phoff + i * size)
                if kind == 1:
                    loads += 1
                    if align < 16384 or (vaddr - offset) % 16384:
                        failures.append(entry.filename + ": LOAD not 16 KB aligned")
                if kind == 0x6474e552 and (vaddr + memsz) % 16384:
                    failures.append(entry.filename + ": RELRO end not 16 KB aligned")
            if not loads:
                failures.append(entry.filename + ": no LOAD segments")
            if entry.compress_type == zipfile.ZIP_STORED:
                with open(path, "rb") as raw:
                    raw.seek(entry.header_offset + 26)
                    namesz, extrasz = struct.unpack("<HH", raw.read(4))
                start = entry.header_offset + 30 + namesz + extrasz
                if start % 16384:
                    failures.append(entry.filename + ": APK data not 16 KB aligned")
            print(entry.filename + ": inspected")
    if not checked:
        failures.append("No 64-bit native libraries found")
    for failure in failures:
        print("FAIL: " + failure)
    print(f"{checked} native libraries; {len(failures)} alignment failures")
    return 1 if failures else 0

if __name__ == "__main__":
    sys.exit(verify(sys.argv[1]))
