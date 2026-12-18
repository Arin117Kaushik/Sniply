"""Starts app.py inside the Android app.

yt-dlp, ffmpeg and ffprobe are not on PATH there: they ship inside the app as native libraries.
This swaps those three names for the real programs whenever app.py or clip.py runs one.
"""
import os
import shutil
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
import clip  # noqa: E402


def update_ytdlp():
    """Self-update yt-dlp, but keep the old copy and put it back if the new one does not run."""
    path = os.environ["SNIPLY_YTDLP"]
    backup = path + ".bak"
    shutil.copy2(path, backup)
    try:
        subprocess.run(["yt-dlp", "-U"], capture_output=True, stdin=subprocess.DEVNULL, timeout=180)
        works = subprocess.run(["yt-dlp", "--version"], capture_output=True, stdin=subprocess.DEVNULL, timeout=60)
        if works.returncode != 0:
            raise RuntimeError("the updated yt-dlp does not start")
    except Exception:
        shutil.copy2(backup, path)  # a broken update must never leave the app without a working yt-dlp
        return False
    return True


clip.update_ytdlp = update_ytdlp  # clip's own version assumes pip or a system yt-dlp

app.main()
