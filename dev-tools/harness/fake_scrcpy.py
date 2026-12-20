#!/usr/bin/env python3
"""按 scrcpy 4.0 协议文档实现的假服务端（反向连接模式），用来测试中继逻辑。"""
import os, socket, struct, sys, threading, time, signal

args = sys.argv[1:]
# app_process 的参数： / com.genymobile.scrcpy.Server 4.0 key=value ...
kv = {}
for a in args[3:]:
    if '=' in a:
        k, v = a.split('=', 1); kv[k] = v
print("fake-scrcpy args:", kv, flush=True)
open("/tmp/harness/args.log","a").write(" ".join("%s=%s"%(k,v) for k,v in kv.items())+"\n")
if os.environ.get("FAKE_FAIL_FULL") and "display_ime_policy" in kv:
    print("Exception in thread main: IllegalArgumentException: Invalid display_ime_policy", flush=True)
    sys.exit(1)
signal.signal(signal.SIGTERM, lambda *a: os._exit(0))

scid = kv["scid"]
port = int(open("/tmp/fakelocal/scrcpy_" + scid).read())
want_audio = kv.get("audio") == "true"
if "new_display" in kv:
    w, h = [int(x) for x in kv["new_display"].split("/")[0].split("x")]
else:   # 镜像：竖屏手机 1220x2712，按 max_size 缩放长边
    mx = int(kv.get("max_size", "1280")); h = mx; w = (1220 * mx // 2712) // 8 * 8

def conn():
    s = socket.create_connection(("127.0.0.1", port)); s.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1); return s

vs = conn()
au = conn() if want_audio else None
ct = conn()
vs.sendall(b"fake-device".ljust(64, b"\0"))
vs.sendall(struct.pack(">I", 0x68323634))      # "h264"
SPSPPS = bytes.fromhex("00000001674d4028") + b"\xaa" * 10 + bytes.fromhex("0000000168ee3c80")
lock = threading.Lock()

def session(): 
    with lock: vs.sendall(struct.pack(">III", 0x80000000, w, h))
def config():
    with lock: vs.sendall(struct.pack(">QI", 1 << 62, len(SPSPPS)) + SPSPPS)
def frame(pts, key):
    payload = os.urandom(20000 if key else 2000)
    flags = pts | ((1 << 61) if key else 0)
    with lock: vs.sendall(struct.pack(">QI", flags, len(payload)) + payload)

log = open("/tmp/harness/ctl.log", "a")
def ctl_reader():
    sizes = {0: 14, 2: 32, 11: 1, 17: 1}
    buf = b""
    f = ct.makefile("rb")
    while True:
        t = f.read(1)
        if not t: break
        t = t[0]
        if t in sizes:
            rest = f.read(sizes[t] - 1)
        elif t == 16:
            n = f.read(1)[0]; rest = bytes([n]) + f.read(n)
        elif t == 9:
            head = f.read(13); n = struct.unpack(">I", head[9:13])[0]; rest = head + f.read(n)
        else:
            log.write("UNKNOWN %d\n" % t); log.flush(); continue
        log.write("%d %s\n" % (t, (bytes([t]) + rest).hex())); log.flush()
        if t == 17:
            session(); config(); frame(0, True)
threading.Thread(target=ctl_reader, daemon=True).start()

def audio_loop():
    au.sendall(struct.pack(">I", 0x00726177))   # raw
    pts = 0
    while True:
        pcm = b"\x01\x02\x03\x04" * 480
        au.sendall(struct.pack(">QI", pts, len(pcm)) + pcm); pts += 10000; time.sleep(0.01)
if au: threading.Thread(target=audio_loop, daemon=True).start()

time.sleep(0.3)
session(); config()
pts = 0; n = 0
end = time.time() + float(os.environ.get("FAKE_SECONDS", "12"))
while time.time() < end:
    frame(pts, n % 60 == 0); n += 1; pts += 33333; time.sleep(1/30)
print("fake-scrcpy done", flush=True)
