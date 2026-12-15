import pathlib
import re
import subprocess
import tempfile

html = pathlib.Path("index.html").read_text(encoding="utf-8")
scripts = re.findall(r"<script\b([^>]*)>(.*?)</script\s*>", html, re.I | re.S)
checked = 0
with tempfile.TemporaryDirectory() as directory:
    for index, (attrs, body) in enumerate(scripts):
        if not body.strip():
            continue
        script_type = re.search(r""" \btype\s*=\s*["']([^"']+)["'] """.strip(), attrs, re.I)
        if script_type and script_type.group(1).lower() not in ("text/javascript", "application/javascript", "module"):
            continue
        path = pathlib.Path(directory) / f"inline-{index}.js"
        path.write_text(body, encoding="utf-8")
        subprocess.run(["node", "--check", str(path)], check=True)
        checked += 1
print(f"JavaScript syntax check passed for {checked} inline script blocks.")
