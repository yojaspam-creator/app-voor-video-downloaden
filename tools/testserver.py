#!/usr/bin/env python3
"""Lokale webserver voor EngineOnDeviceTest.

Gebruik: python3 tools/testserver.py MAP
MAP bevat clip.mp4 (een korte video) en yt-dlp (het officiële bestand van GitHub). De server bootst
ook de releasepagina van yt-dlp na, met een goede, een kapotte en een vervalste versie.
"""
import hashlib
import pathlib
import re
import subprocess
import sys
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

root = pathlib.Path(sys.argv[1])
good = (root / "yt-dlp").read_bytes()
version = subprocess.run(
    [sys.executable, str(root / "yt-dlp"), "--version"], capture_output=True, text=True, check=True
).stdout.strip()
broken = b"dit is geen programma"
releases = {
    "goed": (version, good, hashlib.sha256(good).hexdigest()),
    "kapot": ("2099.01.01", broken, hashlib.sha256(broken).hexdigest()),
    "verkeerde-checksum": ("2099.01.02", good, "0" * 64),
}


class Handler(BaseHTTPRequestHandler):
    def do_HEAD(self):
        self.respond(body=False)

    def do_GET(self):
        self.respond(body=True)

    def respond(self, body):
        parts = self.path.strip("/").split("/")
        if parts == ["clip.mp4"]:
            self.send((root / "clip.mp4").read_bytes(), body, "video/mp4")
        elif parts == ["langzaam.mp4"]:
            self.send_response(200)
            self.send_header("Content-Type", "video/mp4")
            self.send_header("Content-Length", "100000000")
            self.end_headers()
            try:
                while body:
                    self.wfile.write(b"\0" * 1000)
                    time.sleep(0.1)
            except OSError:
                pass
        elif parts[0] in releases and parts[1:] == ["latest", "download", "SHA2-256SUMS"]:
            self.send_response(302)
            self.send_header("Location", f"/{parts[0]}/download/{releases[parts[0]][0]}/SHA2-256SUMS")
            self.send_header("Content-Length", "0")
            self.end_headers()
        elif parts[0] in releases and len(parts) == 4 and parts[3] == "yt-dlp":
            self.send(releases[parts[0]][1], body)
        elif parts[0] in releases and len(parts) == 4 and parts[3] == "SHA2-256SUMS":
            self.send(f"{releases[parts[0]][2]}  yt-dlp\n".encode(), body)
        else:
            self.send_error(404)

    def send(self, data, body, content_type="application/octet-stream"):
        wanted = re.match(r"bytes=(\d+)-(\d*)$", self.headers.get("Range", ""))
        if wanted:
            total = len(data)
            start = int(wanted[1])
            data = data[start:int(wanted[2]) + 1 if wanted[2] else total]
            self.send_response(206)
            self.send_header("Content-Range", f"bytes {start}-{start + len(data) - 1}/{total}")
        else:
            self.send_response(200)
        self.send_header("Accept-Ranges", "bytes")
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        if body:
            self.wfile.write(data)


ThreadingHTTPServer(("0.0.0.0", 8123), Handler).serve_forever()
