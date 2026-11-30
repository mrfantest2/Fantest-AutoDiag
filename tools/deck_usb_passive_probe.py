#!/usr/bin/env python3
"""Passive-only CDC ACM probe. Never transmits or changes serial settings."""
import argparse
import os
import select
import stat
import time

DEFAULT_DEVICE = "/dev/serial/by-id/usb-1a86_USB_Single_Serial_5A4C032262-if00"

def inspect(device):
    real = os.path.realpath(device)
    if not os.path.exists(real):
        raise FileNotFoundError(f"Device not present: {device}")
    st = os.stat(real)
    if not stat.S_ISCHR(st.st_mode):
        raise ValueError("Refusing non-character device")
    print(f"DEVICE={real} MAJOR={os.major(st.st_rdev)} MINOR={os.minor(st.st_rdev)}")
    print(f"MODE={stat.filemode(st.st_mode)} UID={st.st_uid} GID={st.st_gid}")
    return real

def probe(device, seconds):
    real = inspect(device)
    fd = os.open(real, os.O_RDONLY | os.O_NONBLOCK | os.O_NOCTTY)
    try:
        print("OPEN=PASS READ_ONLY=true NO_TERMIOS_CHANGES=true")
        until = time.monotonic() + seconds
        count = 0
        while time.monotonic() < until:
            ready, _, _ = select.select([fd], [], [], min(0.5, max(0, until-time.monotonic())))
            if ready:
                try:
                    payload = os.read(fd, 512)
                except BlockingIOError:
                    continue
                if not payload:
                    break
                count += len(payload)
                print(f"PASSIVE_RX_BYTES={len(payload)}")
        print(f"PASSIVE_TOTAL_BYTES={count}")
    finally:
        os.close(fd)
        print("DEVICE_CLOSED=true")

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--device", default=DEFAULT_DEVICE)
    parser.add_argument("--seconds", type=float, default=3)
    parser.add_argument("--inspect-only", action="store_true")
    args = parser.parse_args()
    if not 0 <= args.seconds <= 30:
        parser.error("--seconds must be between 0 and 30")
    if args.inspect_only:
        inspect(args.device)
    else:
        probe(args.device, args.seconds)

if __name__ == "__main__":
    main()
