#!/usr/bin/env python3
"""Persistent, loopback-only read-only TOPDON gateway. No vehicle TX operations."""
import argparse
import fcntl
import http.server
import json
import os
import secrets
import select
import signal
import stat
import time
from pathlib import Path
from urllib.parse import parse_qs, urlsplit

DEVICE="/dev/serial/by-id/usb-1a86_USB_Single_Serial_5A4C032262-if00"
HOST="127.0.0.1"
PORT=18762
MAX_SECONDS=5
MAX_BYTES=2048

def token_from_file(path):
    p=Path(path)
    p.parent.mkdir(mode=0o700,parents=True,exist_ok=True)
    try:
        fd=os.open(p,os.O_CREAT|os.O_EXCL|os.O_WRONLY|os.O_NOFOLLOW,0o600)
    except FileExistsError:
        pass
    else:
        with os.fdopen(fd,"w") as f: f.write(secrets.token_hex(32)+"\n")
    s=p.stat()
    if not stat.S_ISREG(s.st_mode) or s.st_mode&0o077:
        raise PermissionError("Token file permissions must be 0600")
    value=p.read_text().strip()
    if len(value)!=64 or any(c not in "0123456789abcdef" for c in value):
        raise ValueError("Invalid bearer token")
    return value

class DeviceState:
    def __init__(self,device=DEVICE):
        self.device=device
        self.fd=None
        self.state="DISCONNECTED"
        self.last_success=None
        self.last_rx=None
        self.total_rx=0
        self.errors=[]
        self.next_retry=0.0
        self.failures=0
        self.identity=None

    def event(self,message):
        self.errors.append({"time":int(time.time()),"event":message[:100]})
        self.errors=self.errors[-20:]

    def close(self):
        if self.fd is not None:
            try: os.close(self.fd)
            except OSError: pass
            self.fd=None
        self.identity=None

    def tick(self):
        now=time.monotonic()
        if self.fd is not None:
            try:
                st=os.stat(self.device)
                if not stat.S_ISCHR(st.st_mode) or (st.st_dev,st.st_ino)!=self.identity:
                    raise OSError("USB device changed")
                os.fstat(self.fd)
                self.state="CONNECTED"
                return
            except OSError:
                self.close()
                self.state="RECOVERING"
                self.event("USB removed or changed")
                self.next_retry=now+1
        if now<self.next_retry: return
        self.state="CONNECTING"
        try:
            if not os.path.exists(self.device):
                raise FileNotFoundError("TOPDON adapter absent")
            resolved=os.path.realpath(self.device)
            if not resolved.startswith("/dev/ttyACM"):
                raise OSError("Unexpected serial path")
            st=os.stat(self.device)
            if not stat.S_ISCHR(st.st_mode): raise OSError("Not a character device")
            fd=os.open(self.device,os.O_RDONLY|os.O_NONBLOCK|os.O_NOCTTY|os.O_CLOEXEC)
            opened=os.fstat(fd)
            if (opened.st_dev,opened.st_ino)!=(st.st_dev,st.st_ino):
                os.close(fd)
                raise OSError("Device changed during open")
            self.fd=fd
            self.identity=(st.st_dev,st.st_ino)
            self.state="CONNECTED"
            self.failures=0
            self.last_success=int(time.time())
            self.event("Serial opened read-only")
        except (OSError,ValueError) as e:
            self.close()
            self.failures=min(self.failures+1,7)
            self.state="DISCONNECTED" if isinstance(e,FileNotFoundError) else "RECOVERING"
            delay=min(30,2**min(self.failures-1,5))
            self.next_retry=now+delay*secrets.SystemRandom().uniform(.75,1.25)
            self.event(type(e).__name__)

    def snapshot(self):
        self.tick()
        return {"state":self.state,"device_detected":os.path.exists(self.device),
                "serial_open":self.fd is not None,"mode":"read_only",
                "adapter":"TOPDON USB Serial","usb_id":"1A86:55D3",
                "protocol_verified":False,"vehicle_connected":False,
                "vehicle_commands_enabled":False,"last_success":self.last_success,
                "last_rx":self.last_rx,"total_rx_bytes":self.total_rx,
                "retry_after_ms":max(0,int((self.next_retry-time.monotonic())*1000)),
                "events":self.errors[-8:]}

    def passive(self,seconds):
        self.tick()
        count=0
        sample=bytearray()
        if self.fd is None:
            out=self.snapshot()
            out.update(passive_rx_bytes=0,passive_sample_hex="")
            return out
        deadline=time.monotonic()+seconds
        while time.monotonic()<deadline and count<MAX_BYTES:
            try:
                ready,_,_=select.select([self.fd],[],[],min(.25,max(0,deadline-time.monotonic())))
                if ready:
                    chunk=os.read(self.fd,min(512,MAX_BYTES-count))
                    if not chunk: raise OSError("Serial hangup")
                    count+=len(chunk)
                    sample.extend(chunk[:max(0,128-len(sample))])
                    self.total_rx+=len(chunk)
                    self.last_rx=int(time.time())
            except OSError as e:
                self.event(type(e).__name__)
                self.close()
                self.state="RECOVERING"
                self.next_retry=time.monotonic()+1
                break
        out=self.snapshot()
        out.update(passive_rx_bytes=count,passive_sample_hex=sample.hex())
        return out

def handler(token,state):
    class Handler(http.server.BaseHTTPRequestHandler):
        protocol_version="HTTP/1.1"
        def log_message(self,*args): pass
        def send_json(self,code,data):
            payload=json.dumps(data,separators=(",",":")).encode()
            self.send_response(code)
            for k,v in {"Content-Type":"application/json","Content-Length":str(len(payload)),
                        "Cache-Control":"no-store","Connection":"close"}.items():
                self.send_header(k,v)
            self.end_headers()
            try:self.wfile.write(payload)
            except (BrokenPipeError,ConnectionResetError):pass
            self.close_connection=True
        def do_GET(self):
            if not secrets.compare_digest(self.headers.get("Authorization",""),"Bearer "+token):
                return self.send_json(401,{"error":"unauthorized"})
            url=urlsplit(self.path)
            if url.path in ("/v1/status","/v1/health") and not url.query:
                return self.send_json(200,state.snapshot())
            if url.path=="/v1/passive":
                try:
                    p=parse_qs(url.query,strict_parsing=True)
                    if set(p)!={"seconds"} or len(p["seconds"])!=1: raise ValueError()
                    seconds=float(p["seconds"][0])
                    if not 0<=seconds<=MAX_SECONDS: raise ValueError()
                except (ValueError,OverflowError):
                    return self.send_json(400,{"error":"invalid_duration"})
                return self.send_json(200,state.passive(seconds))
            self.send_json(404,{"error":"not_found"})
        def do_POST(self):self.send_json(405,{"error":"read_only"})
        def do_PUT(self):self.send_json(405,{"error":"read_only"})
        def do_DELETE(self):self.send_json(405,{"error":"read_only"})
    return Handler

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--token-file",default=str(Path.home()/".local/share/fantest/topdon-qa.token"))
    parser.add_argument("--lock-file",default=str(Path.home()/".local/share/fantest/topdon-bridge.lock"))
    args=parser.parse_args()
    lockfd=os.open(args.lock_file,os.O_CREAT|os.O_RDWR,0o600)
    try:fcntl.flock(lockfd,fcntl.LOCK_EX|fcntl.LOCK_NB)
    except BlockingIOError:raise SystemExit("Bridge already running")
    token=token_from_file(args.token_file)
    state=DeviceState()
    server=http.server.HTTPServer((HOST,PORT),handler(token,state))
    server.timeout=1
    running=True
    def stop(*_):
        nonlocal running
        running=False
    signal.signal(signal.SIGTERM,stop)
    signal.signal(signal.SIGINT,stop)
    print("BRIDGE_READY LOOPBACK_ONLY READ_ONLY",flush=True)
    try:
        while running:
            state.tick()
            server.handle_request()
    finally:
        state.close()
        server.server_close()
        os.close(lockfd)
        print("BRIDGE_STOPPED",flush=True)

if __name__=="__main__":
    main()
