# Sniply

<img src="web/logo.png" alt="Sniply" width="360">

Save an exact clip from a YouTube video without downloading the whole video, or save the photos, videos and sound from an Instagram post. It runs on your own computer or phone, so there are no ads and nothing goes through someone else's server.

Sniply used to be called ytclip. The commands and file names still say `ytclip`.

```bash
python clip.py "https://youtu.be/pf5tXJZM1Rw" 2:00 2:30
```

A 30 second 1080p clip takes about 15 seconds (closer to 40 for 60fps video). The file is H.264 + AAC in an `.mp4`, so it opens in Premiere, DaVinci Resolve, CapCut, WhatsApp and everything else.

There is also an app if you would rather not type commands:

```bash
python app.py
```

Paste a link, drag the two handles over the part you want, press **Download clip**. YouTube and Instagram share one page: Sniply works out which one you pasted, so there is nothing to switch.

<img src="docs/sniply-desktop.png" alt="Sniply on a computer: the clip picker for a YouTube video" width="720">

## Requirements

| | Computer | Android phone |
|---|---|---|
| System | Windows 10 or 11, macOS 11 or newer, or 64-bit Linux | Android 7.0 or newer (ARM phones, which is nearly all of them) |
| Memory | 4 GB RAM | 3 GB RAM |
| Processor | Any 64-bit dual-core. A faster one encodes clips faster | Any. A 30 second 1080p clip takes about a minute on a mid-range phone |
| Free space | About 300 MB for Python, yt-dlp and ffmpeg, plus room for your files | About 400 MB once the app has unpacked itself, plus room for your files |
| Software | Python 3.9+, yt-dlp, ffmpeg from 2025 or newer, Node.js or Deno (yt-dlp uses it to read YouTube) | Nothing. The app carries its own Python, yt-dlp and ffmpeg |
| Browser | Chrome, Edge or Brave for the app window. Any browser works as a normal tab | Not needed |
| Internet | Needed for every download | Needed for every download |

Tested on a Windows 11 laptop (Ryzen 5 7235HS, 12 GB RAM) and a OnePlus Nord 4 on Android 16. The minimums above come from what Python and ffmpeg need, not from testing on low-end hardware.

## Why this exists

`yt-dlp --download-sections` looks like it does this already, but in practice it is unpredictable:

| Problem | What you see | What Sniply does |
|---|---|---|
| Cuts land on the nearest keyframe | Clip starts up to several seconds early, or opens with a frozen frame | Re-encodes the section so the cut is frame exact |
| Output is often VP9 or AV1 | Editors refuse the file or show a black video | Always writes H.264 + AAC |
| YouTube throttles ffmpeg to about 50 KB/s | A 30 second clip takes 4 minutes | Requests the stream in 5 MB pieces, which is not throttled |
| New stream links answer 403 for a second or two | Random "403 Forbidden" failures | Waits and retries the open |
| YouTube bot-blocks one of your two network addresses | "Sign in to confirm you're not a bot" | Tries IPv4 first, then the other route |
| YouTube drops the audio connection during a slow encode | Clip with short or missing audio, and no error | Reconnects automatically, and checks audio and video length separately |
| Silent bad output | A file with no audio, or the wrong length | Checks every clip with ffprobe before calling it done |

## Install

You need three things on your PATH:

- [Python](https://www.python.org/downloads/) 3.9 or newer
- [yt-dlp](https://github.com/yt-dlp/yt-dlp#installation)
- [ffmpeg](https://ffmpeg.org/download.html) from 2025 or newer (it must include `ffprobe`)

On Windows:

```bash
winget install yt-dlp.yt-dlp
```

That one command installs yt-dlp and a matching ffmpeg. Then get this repo:

```bash
git clone https://github.com/Arin117Kaushik/ytclip.git
```

There is nothing else to install. The script uses only the Python standard library.

## Use

```
python clip.py URL START END [-o FOLDER_OR_FILE] [--res HEIGHT]
```

| Argument | Meaning | Example |
|---|---|---|
| `URL` | Any YouTube video link | `"https://youtu.be/pf5tXJZM1Rw"` |
| `START`, `END` | Seconds, `m:ss` or `h:mm:ss`, decimals allowed | `90`, `1:30`, `1:02:03.5` |
| `-o` | Folder to save into, or a full `.mp4` filename. Default is the current folder | `-o D:\Clips` or `-o intro.mp4` |
| `--res` | Maximum height. Default is `1080` | `--res 720` |
| `--vertical` | Crop to 9:16 for Reels and Shorts (keeps the middle of the picture) | `--vertical` |
| `--audio` | Save only the sound, as an `.mp3` | `--audio` |

Leave out `START` and `END` to download the whole video:

```bash
python clip.py "https://youtu.be/pf5tXJZM1Rw"
```

A whole video is not re-encoded, so it is fast (a 6 minute video takes about 15 seconds). In the app, tick **Download the whole video**.

Put the URL in quotes. Without them the shell breaks links that contain `&`.

Examples:

```bash
python clip.py "https://youtu.be/pf5tXJZM1Rw" 2:00 2:30
```

```bash
python clip.py "https://youtu.be/pf5tXJZM1Rw" 0 12.5 --res 720 -o intro.mp4
```

When you give a folder, the file is named after the video and the timestamps, for example `Video title [2m00s-2m30s].mp4`.

On Windows you can also run `ytclip.cmd` the same way, which saves typing `python clip.py`.

## Web page

```bash
python app.py
```

This opens Sniply in its own window, like a desktop app, using Chrome, Edge or Brave if one is installed (otherwise a normal browser tab). Closing the window quits Sniply.

To get a **Sniply** icon on your Desktop and in the Start Menu on Windows, run this once from the repo folder:

```bash
powershell -ExecutionPolicy Bypass -File install-shortcuts.ps1
```

After that you just double-click the icon. No terminal, no commands. If you move the repo folder, run the script again.

1. Paste a YouTube link. The thumbnail, title and length appear so you know it is the right video.
2. Drag the two purple handles along the strip of frames, or type exact times in **Start** and **End**. While you drag, the big preview shows the frame under your finger.
3. Press **Download clip**.

The switch at the top flips between YouTube and Instagram. Pasting a link flips it for you. The **x** in the link box clears everything so you can start over.

What else the page does:

| Feature | How it works |
|---|---|
| Several clips at once | **Add clip** adds another clip below the strip. Tap a clip to edit it with the handles. One press downloads them all, with a single lookup on YouTube |
| Preview | **Preview** shows the first and last frame of a clip before you download it |
| Timestamp links | A link copied with "Copy video URL at current time" fills in the start for you |
| Instagram | Paste a post, reel or carousel link. Every photo and video shows as a tile: tap to pick, then **Save**. **Sound only** turns a reel into an mp3. Public posts only, stories need a login |
| Link detection | The page works out what the link is as you paste it and shows only the controls that fit |
| Whole video | Switch **Clip** to **Whole video** |
| Vertical video | **Save as > 9:16** crops the middle of the picture for Reels and Shorts |
| Sound only | **Save as > mp3** |
| Save folder | Files go straight into your Downloads folder. Press **Change** to pick any other folder, and it is remembered. A phone using `--lan` gets a normal browser download instead |
| Remembered settings | Quality and "Save as" stay as you left them |

To use it from your phone, start it with `--lan` and open the address it prints. The phone must be on the same Wi-Fi.

```bash
python app.py --lan
```

`--lan` lets any device on your network use the page, so only use it on a network you trust. Without it, only your own computer can reach the page.

| Option | Meaning |
|---|---|
| `--port 9000` | Use another port. Default is `8765` |
| `--lan` | Allow other devices on your Wi-Fi |
| `--no-browser` | Do not open the browser automatically |

The page is one HTML file in `web/` with no build step and no dependencies. The server is Python standard library only and calls the same code as the terminal tool.

## On an Android phone

Sniply is a normal Android app. It carries everything it needs inside, so there is nothing else to install.

<p>
<img src="docs/sniply-phone-start.png" alt="Sniply on a phone, waiting for a link" width="190">
<img src="docs/sniply-phone-video.png" alt="A YouTube video loaded" width="190">
<img src="docs/sniply-phone-trim.png" alt="Trim handles, times and quality" width="190">
<img src="docs/sniply-phone-instagram.png" alt="An Instagram reel ready to save" width="190">
</p>

On a phone the **Download** button stays docked at the bottom, so it is always under your thumb. The pictures above are screenshots from a real phone.

1. On the phone, open [Releases](https://github.com/Arin117Kaushik/ytclip/releases/latest) and download `Sniply.apk`.
2. Open the downloaded file. Android asks once to allow installing apps from your browser or Files app: allow it, then tap **Install**.
3. Open **Sniply**. The very first start takes about half a minute while it unpacks itself.

Then use it like any app:

| Way | How |
|---|---|
| App icon | Open **Sniply** from your home screen or app drawer |
| Share | In YouTube or Instagram, tap **Share**, then **Sniply**. It opens with the link filled in |

Files save straight into the phone's **Downloads** folder and show up in the gallery. Keep the app open while a clip downloads.

A phone encodes slower than a computer: a 30 second 1080p clip takes about a minute, and mp3s take seconds. Choose 720p when you are in a hurry.

Sniply is not on the Play Store, which does not allow YouTube downloaders, so Android may warn that the app is from an unknown source. That warning is about where it came from, not about anything in it. The code is all in this repository.

Sniply updates yt-dlp by itself once a day. To update the app, install the newer `Sniply.apk` over the old one.

To build the app yourself: install Android Studio, then run `gradlew assembleRelease` in the `android` folder. It uses [youtubedl-android](https://github.com/yausername/youtubedl-android) for the bundled Python, yt-dlp, ffmpeg and QuickJS, and runs the same `app.py` as the computer version.

**Prefer Termux?** If you already use [Termux](https://termux.dev), this installs the command line version there: `curl -fsSL https://raw.githubusercontent.com/Arin117Kaushik/ytclip/main/termux-setup.sh | bash`, then run `ytclip`.

## How it works

1. `yt-dlp` resolves the video's stream addresses. That is one small request and no video data.
2. `ffmpeg` opens those streams, seeks straight to `START`, reads only the bytes for the clip and re-encodes them.
3. `ffprobe` checks the result has video, has audio, is the right length and decodes cleanly.

If a step fails, the next route is tried automatically:

1. Clip over IPv4
2. Clip over the default network route
3. Update yt-dlp, then clip again
4. Download the full video with yt-dlp's own downloader and cut it locally

Route 4 is slow but nearly always works, so you still get your clip.

## Troubleshooting

**Every route fails with "Sign in to confirm you're not a bot".** YouTube has flagged your connection, usually after many downloads in a short time. Wait an hour, or switch network (a phone hotspot works).

**"Unrecognized option 'request_size'".** Your ffmpeg is too old. Update it. The clip will still download through route 4 in the meantime.

**It worked yesterday and fails today.** YouTube changes things often. Run `yt-dlp -U`. The script also does this for you on route 3.

## Test

```bash
python clip.py --self-test
```

## Notes

Only download videos you have the right to use. Clips are re-encoded at CRF 18, which is visually lossless for normal use.

MIT licensed.

Icons: [Keyline Icons](https://keylineicons.com), MIT license.
