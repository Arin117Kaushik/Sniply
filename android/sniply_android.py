"""Starts app.py inside the Android app.

yt-dlp, ffmpeg and ffprobe are not on PATH there: they ship inside the app as native libraries.
This swaps those three names for the real programs whenever app.py or clip.py runs one.
"""
import os
import subprocess
import sys

BIN = os.environ["SNIPLY_BIN"]
TOOLS = {
    "yt-dlp": [sys.executable, os.environ["SNIPLY_YTDLP"], "--js-runtimes", f"quickjs:{BIN}/libqjs.so",
               "--ffmpeg-location", f"{BIN}/libffmpeg.so"],
    "ffmpeg": [f"{BIN}/libffmpeg.so"],
    "ffprobe": [f"{BIN}/libffprobe.so"],
}
_popen_init = subprocess.Popen.__init__


def popen_init(self, args, *rest, **kw):
    if isinstance(args, list) and args and args[0] in TOOLS:
        args = TOOLS[args[0]] + list(args[1:])
    _popen_init(self, args, *rest, **kw)


subprocess.Popen.__init__ = popen_init
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import app  # noqa: E402

app.main()
