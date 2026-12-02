#!/usr/bin/env python3
"""Copies the shared Getting Started section into every tutorial README.

Every tutorial must START with the same Getting Started section. Instead of keeping many copies in
sync by hand, edit Getting-Started/README.md and run:

    python3 tools/sync_getting_started.py

Any README.md (one folder deep) that contains the GETTING-STARTED:BEGIN / END markers gets the
section between the markers replaced with the shared copy.
"""
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parent.parent
BEGIN, END = "<!-- GETTING-STARTED:BEGIN -->", "<!-- GETTING-STARTED:END -->"
shared = (ROOT / "Getting-Started" / "README.md").read_text()
block = shared[shared.index(BEGIN) : shared.index(END) + len(END)]

for readme in sorted(ROOT.glob("*/README.md")):
    if readme.parent.name == "Getting-Started":
        continue
    text = readme.read_text()
    if BEGIN not in text:
        continue
    new = re.sub(re.escape(BEGIN) + ".*?" + re.escape(END), lambda _: block, text, flags=re.S)
    if new != text:
        readme.write_text(new)
        print(f"updated {readme.relative_to(ROOT)}")
    else:
        print(f"already up to date: {readme.relative_to(ROOT)}")
