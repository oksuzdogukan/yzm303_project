#!/usr/bin/env python3
"""Render prompts from a Claude Code session log as PNG "screenshots".

Claude Code saves every conversation as a .jsonl file (one message per line):
  Windows: C:\\Users\\<user>\\.claude\\projects\\<project-folder>\\<session>.jsonl
  macOS/Linux: ~/.claude/projects/<project-folder>/<session>.jsonl

The image is not a real screenshot. The script finds the chosen prompt in the
log, takes the start of Claude's answer, writes a small chat-style HTML page and
saves it as PNG with headless Chrome. The image says so in its header.

Step 1: list the prompts (LOG may be one .jsonl file or the project folder):
  python render_prompts.py list LOG

Step 2: render the ones you choose, by number from the list or by local time:
  python render_prompts.py render LOG --author Ali --out ali \\
      --pick 12 01-plan "Planning the change" \\
      --pick "2026-12-13 12:11" 02-english "UI must be English"

Only the Python standard library and Google Chrome (or Chromium / Edge) are needed.
"""
import argparse
import glob
import html
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
from datetime import datetime, timedelta, timezone

SKIP_PREFIXES = (
    "This session is being continued from a previous conversation",
    "[Request interrupted",
    "Caveat:",
)


def log_files(path):
    if os.path.isdir(path):
        files = glob.glob(os.path.join(path, "*.jsonl"))
        if not files:
            sys.exit(f"No .jsonl files in {path}")
        return sorted(files)
    if not os.path.isfile(path):
        sys.exit(f"Not found: {path}")
    return [path]


def text_of(content):
    if isinstance(content, str):
        return content
    return "\n".join(b.get("text", "") for b in content if isinstance(b, dict) and b.get("type") == "text")


def clean_prompt(text):
    """Return the prompt as typed, or None when the line is not a typed prompt."""
    t = text.strip()
    if not t:
        return None
    # Pasted text is wrapped in tags; keep the text, mark where it was pasted.
    t = re.sub(r"<pasted_content[^>]*>", "[Pasted text]\n", t)
    t = re.sub(r"</pasted_content[^>]*>", "\n[End of pasted text]", t)
    t = t.strip()
    if t.startswith("<") or t.startswith(SKIP_PREFIXES):
        return None  # slash commands, system notes, compaction summaries
    return t


def load_prompts(files):
    """Each typed prompt with the answer text that follows it, sorted by time."""
    prompts = []
    for f in files:
        session = os.path.splitext(os.path.basename(f))[0][:8]
        current = None
        with open(f, encoding="utf-8") as fh:
            for line in fh:
                try:
                    d = json.loads(line)
                except ValueError:
                    continue
                if d.get("isSidechain"):
                    continue
                kind = d.get("type")
                msg = d.get("message") or {}
                if kind == "user" and not d.get("isMeta") and not d.get("isCompactSummary"):
                    prompt = clean_prompt(text_of(msg.get("content", "")))
                    if prompt is None:
                        continue
                    current = {
                        "time": datetime.fromisoformat(d["timestamp"].replace("Z", "+00:00")),
                        "session": session,
                        "prompt": prompt,
                        "answer": [],
                        "model": "",
                    }
                    prompts.append(current)
                elif kind == "assistant" and current is not None:
                    t = text_of(msg.get("content", [])).strip()
                    if t:
                        current["answer"].append(t)
                    if not current["model"] and msg.get("model"):
                        current["model"] = msg["model"]
    prompts.sort(key=lambda p: p["time"])
    return prompts


def local(t, tz):
    return t.astimezone(timezone(timedelta(hours=tz)))


def find(prompts, spec, tz):
    if spec.isdigit():
        i = int(spec)
        if not 1 <= i <= len(prompts):
            sys.exit(f"--pick {spec}: there are {len(prompts)} prompts")
        return prompts[i - 1]
    hits = [p for p in prompts if local(p["time"], tz).strftime("%Y-%m-%d %H:%M") == spec.strip()]
    if not hits:
        sys.exit(f'--pick "{spec}": no prompt at that local time (use the list command)')
    if len(hits) > 1:
        print(f'--pick "{spec}": {len(hits)} prompts in that minute, using the first', file=sys.stderr)
    return hits[0]


def model_name(model_id):
    m = re.match(r"claude-([a-z]+)-(\d+)-(\d+)", model_id or "")
    return f"Claude {m.group(1).title()} {m.group(2)}.{m.group(3)}" if m else (model_id or "Claude")


def shorten(text, limit):
    return (text[:limit].rstrip(), True) if len(text) > limit else (text, False)


PAGE = """<!DOCTYPE html><html><head><meta charset="utf-8"><style>
body{{margin:0;background:#1f1f1f;color:#d4d4d4;font:14px/1.5 "Segoe UI",-apple-system,"Helvetica Neue",Arial,sans-serif}}
.wrap{{padding:24px}}
.head{{color:#9d9d9d;font-size:13px;margin-bottom:18px}}
.who{{color:#9d9d9d;font-size:12px;margin:0 0 6px}}
.prompt{{margin:0 0 18px 120px;background:#2b2b2b;border:1px solid #3c3c3c;border-radius:6px;padding:12px 14px;color:#e8e8e8;white-space:pre-wrap;word-wrap:break-word}}
.answer{{white-space:pre-wrap;word-wrap:break-word}}
.more{{color:#9d9d9d;font-style:italic}}
</style></head><body><div class="wrap">
<div class="head">{title}<br>Rendered from the session log (session {session}). Prompt shown as typed; answer shortened.</div>
<div class="who">{author}</div><div class="prompt">{prompt}</div>
<div class="who">Claude</div><div class="answer">{answer}</div>
</div></body></html>"""


def rows(text, per_line):
    return sum(max(1, -(-len(line) // per_line)) for line in text.split("\n"))


def page_height(prompt, answer, width, minimum):
    """Rough height so the whole page fits (Chrome cannot size the shot itself)."""
    chars = max(40, (width - 48) // 8)
    return max(minimum, 200 + 21 * (rows(prompt, chars - 18) + rows(answer, chars)))


def find_chrome(given):
    if given:
        return given
    candidates = [
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
        os.path.expandvars(r"%LOCALAPPDATA%\Google\Chrome\Application\chrome.exe"),
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
        "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
        "/Applications/Chromium.app/Contents/MacOS/Chromium",
    ]
    for c in candidates:
        if os.path.isfile(c):
            return c
    for name in ("google-chrome", "google-chrome-stable", "chromium", "chromium-browser", "chrome"):
        if shutil.which(name):
            return shutil.which(name)
    sys.exit("Chrome not found; give its path with --chrome")


def cmd_list(args):
    prompts = load_prompts(log_files(args.log))
    for i, p in enumerate(prompts, 1):
        one_line = " ".join(p["prompt"].split())
        print(f'{i:4}  {local(p["time"], args.tz):%Y-%m-%d %H:%M}  {one_line[:args.width]}')


def cmd_render(args):
    if not args.pick:
        sys.exit("Nothing to render: add one or more --pick SPEC NAME TITLE")
    prompts = load_prompts(log_files(args.log))
    chrome = find_chrome(args.chrome)
    os.makedirs(args.out, exist_ok=True)
    tmp = tempfile.mkdtemp()
    for spec, name, title in args.pick:
        p = find(prompts, spec, args.tz)
        prompt, _ = shorten(p["prompt"], args.prompt_chars)
        prompt = html.escape(prompt) + (' <span class="more">[…]</span>' if len(p["prompt"]) > args.prompt_chars else "")
        answer_text = "\n\n".join(p["answer"]) or "(no text answer)"
        answer, cut = shorten(answer_text, args.chars)
        height = page_height(html.unescape(prompt), answer, args.width, args.height)
        answer = html.escape(answer) + (' <span class="more">[…]</span>' if cut else "")
        when = f'{local(p["time"], args.tz):%d/%m/%Y %H:%M} ({args.tz_label})'
        head = " · ".join(x for x in (title, when, f'{args.tool}, {model_name(p["model"])}') if x)
        page = os.path.join(tmp, name + ".html")
        with open(page, "w", encoding="utf-8") as fh:
            fh.write(PAGE.format(title=html.escape(head), session=p["session"],
                                 author=html.escape(args.author), prompt=prompt, answer=answer))
        png = os.path.abspath(os.path.join(args.out, name + ".png"))
        subprocess.run([chrome, "--headless=new", "--disable-gpu", "--hide-scrollbars",
                        f"--window-size={args.width},{height}", f"--screenshot={png}",
                        "file:///" + os.path.abspath(page).replace("\\", "/").lstrip("/")],
                       check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        print(f"{png}  <- {when}: {' '.join(p['prompt'].split())[:60]}")
    shutil.rmtree(tmp, ignore_errors=True)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--tz", type=float, default=3, help="hours added to the UTC log time (default 3, Turkey)")
    sub = ap.add_subparsers(dest="cmd", required=True)

    ls = sub.add_parser("list", help="number every typed prompt in the log")
    ls.add_argument("log", help=".jsonl file, or the folder that holds them")
    ls.add_argument("--width", type=int, default=100, help="characters of each prompt to show")
    ls.set_defaults(func=cmd_list)

    rd = sub.add_parser("render", help="save chosen prompts as PNG")
    rd.add_argument("log", help=".jsonl file, or the folder that holds them")
    rd.add_argument("--pick", nargs=3, action="append", metavar=("SPEC", "NAME", "TITLE"),
                    help='SPEC: number from "list" or local time "YYYY-MM-DD HH:MM"; NAME: file name without .png; '
                         'TITLE: short English caption ("" for none)')
    rd.add_argument("--out", default=".", help="folder for the PNG files")
    rd.add_argument("--author", default="You", help="name shown above the prompt")
    rd.add_argument("--tool", default="Claude Code", help='e.g. "Claude Code in VS Code"')
    rd.add_argument("--tz-label", default="Turkey time")
    rd.add_argument("--chars", type=int, default=900, help="characters of the answer to show")
    rd.add_argument("--prompt-chars", type=int, default=1200, help="characters of the prompt to show")
    rd.add_argument("--width", type=int, default=1048)
    rd.add_argument("--height", type=int, default=900, help="minimum height; grows for long text")
    rd.add_argument("--chrome", help="path to Chrome, Chromium or Edge if not found")
    rd.set_defaults(func=cmd_render)

    args = ap.parse_args()
    args.func(args)


if __name__ == "__main__":
    main()
