"""Zet de APK's en update.json klaar voor een uitgave: python3 tools/uitgave.py VERSIE BASISADRES MAP"""
import hashlib
import json
import pathlib
import re
import shutil
import sys

version, base, target = sys.argv[1], sys.argv[2].rstrip("/"), pathlib.Path(sys.argv[3])
root = pathlib.Path(__file__).resolve().parent.parent
target.mkdir(parents=True, exist_ok=True)

section = re.search(rf"^## {re.escape(version)}\n(.*?)(?=^## |\Z)", (root / "WIJZIGINGEN.md").read_text(), re.M | re.S)
if not section:
    sys.exit(f"Zet eerst een tekst voor {version} in WIJZIGINGEN.md")
notes = section.group(1).strip()

assets = []
for source, kind in (("arm64-v8a", "arm64"), ("universal", "universeel")):
    name = f"FIDYO-{version}-{kind}.apk"
    data = (root / f"app/build/outputs/apk/release/app-{source}-release.apk").read_bytes()
    shutil.copyfile(root / f"app/build/outputs/apk/release/app-{source}-release.apk", target / name)
    assets.append({
        "name": name,
        "size": len(data),
        "digest": "sha256:" + hashlib.sha256(data).hexdigest(),
        "browser_download_url": f"{base}/{name}",
    })
(target / "update.json").write_text(
    json.dumps({"tag_name": f"v{version}", "body": notes, "assets": assets}, ensure_ascii=False, indent=2)
)
(target / "tekst.md").write_text(notes + "\n")
