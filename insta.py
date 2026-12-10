"""Instagram posts: reels, videos, photos and carousels.

Read from the post's public embed page, the one other sites show when they embed a post.
It needs no login and lists every photo and video in the post, which yt-dlp does not.
Stories and private posts are not on that page, so they cannot be fetched this way.
"""
import json
import re
import shutil
import urllib.request
from pathlib import Path

import clip

LINK = re.compile(r"instagram\.com/(?:[\w.]+/)?(?:p|reels?|tv)/([\w-]+)")
# A full browser name gets a page without the post data in it. This short one gets the data.
HEADERS = {"User-Agent": "Mozilla/5.0"}


def is_instagram(url):
    return bool(re.match(r"https?://([\w-]+\.)?instagram\.com/", url))


def fetch(url, timeout=30):
    return urllib.request.urlopen(urllib.request.Request(url, headers=HEADERS), timeout=timeout)


def post(url):
    """The post's photos and videos: {"title", "items": [{"kind", "url", "thumb"}]}."""
    if "/stories/" in url:
        raise clip.Unfixable("Instagram stories need a login, so ytclip cannot get them. Posts and reels work.")
    found = LINK.search(url)
    if not found:
        raise clip.Unfixable("That Instagram link is not a post or a reel.")
    code = found.group(1)
    page = fetch(f"https://www.instagram.com/p/{code}/embed/captioned/").read().decode("utf-8", "replace")
    try:
        start = page.index('"contextJSON":') + len('"contextJSON":')
        media = json.loads(json.JSONDecoder().raw_decode(page, start)[0])["gql_data"]["shortcode_media"]
        nodes = [e["node"] for e in (media.get("edge_sidecar_to_children") or {}).get("edges", [])] or [media]
        items = [{"kind": "video" if n.get("is_video") else "photo",
                  "url": n.get("video_url") if n.get("is_video") else n["display_url"],
                  "thumb": n["display_url"]} for n in nodes]
    except (ValueError, KeyError, TypeError):
        raise clip.Unfixable("Instagram is not sharing this post. It may be private, deleted or age restricted.") from None
    owner = (media.get("owner") or {}).get("username") or "instagram"
    return {"title": f"{owner} {code}", "items": items}


def save(url, info, picks, folder, mode, tick):
    """Save the chosen items (indexes into info["items"]) into `folder`. Returns the paths.

    In "audio" mode videos become mp3s and photos are skipped.
    """
    folder = Path(folder).expanduser()
    folder.mkdir(parents=True, exist_ok=True)
    items = info["items"]
    picks = [i for i in picks if mode != "audio" or items[i]["kind"] == "video"]
    if not picks:
        raise clip.Unfixable("Nothing to save. Sound only needs a video in the post.")
    saved = []
    for done, i in enumerate(picks):
        item = items[i]
        name = clip.safe_name(info["title"]) + (f" {i + 1}" if len(items) > 1 else "")
        if item["kind"] == "video" and not item["url"]:
            if len(items) > 1:
                raise RuntimeError(f"Instagram hid video {i + 1} of this post")
            # The embed page hid the address, so let yt-dlp find it.
            path = clip.whole_video(url, 1080, folder / f"{name}.mp4", say=lambda _: None, tick=lambda _: None)
        else:
            path = folder / (name + (".mp4" if item["kind"] == "video" else ".jpg"))
            part = path.with_name(path.name + ".part")
            with fetch(item["url"], 120) as reply, part.open("wb") as out:
                shutil.copyfileobj(reply, out)
            part.replace(path)
        if mode == "audio":
            mp3 = path.with_suffix(".mp3")
            done_ok = clip.run(["ffmpeg", "-v", "error", "-y", "-i", str(path), "-vn", *clip.ENCODE["audio"], str(mp3)])
            path.unlink()
            if done_ok.returncode != 0 or not mp3.is_file():
                raise RuntimeError("Could not take the sound out of the video")
            path = mp3
        saved.append(path)
        tick((done + 1) * 100 / len(picks))
    return saved


if __name__ == "__main__":  # quick check against a public NASA carousel and reel
    import sys
    for link in sys.argv[1:] or ["https://www.instagram.com/p/DWq-l0gDegd/", "https://www.instagram.com/reel/DggJ6HXJodo/"]:
        found = post(link)
        assert found["items"] and all(it["url"] and it["thumb"] for it in found["items"]), found
        print(found["title"], [it["kind"] for it in found["items"]])
