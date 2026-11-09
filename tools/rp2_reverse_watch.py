#!/usr/bin/env python3
"""Keep RP2 ADB reverse for loopback-only QA, never forward to public interfaces."""
import subprocess
ADB="/home/SD/Android/Sdk/platform-tools/adb"
SERIAL="rguodq99ovlnqcnj"
def run(*args):
    return subprocess.run([ADB,"-s",SERIAL,*args],capture_output=True,text=True,timeout=12)
def main():
    devices=subprocess.run([ADB,"devices"],capture_output=True,text=True,timeout=12)
    if SERIAL+"\tdevice" not in devices.stdout: return
    existing=run("reverse","--list")
    if existing.returncode==0 and "tcp:18762 tcp:18762" in existing.stdout: return
    outcome=run("reverse","tcp:18762","tcp:18762")
    if outcome.returncode: raise SystemExit("ADB reverse not available")
if __name__=="__main__": main()