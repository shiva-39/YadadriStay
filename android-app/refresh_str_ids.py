"""Refresh the hardcoded string resource ids in StringResIds.kt.

The file holds raw ids because the library module cannot use R.string.
Adding any resource (for example the Razorpay checkout library) moves the
ids, so they must be refreshed from the merged R.txt after a build.
"""

import re
import sys

R_TXT = "app/build/intermediates/runtime_symbol_list/release/processReleaseResources/R.txt"
KT = "ui/src/main/java/com/yadadristay/presentation/components/StringResIds.kt"

ids = {}
with open(R_TXT, encoding="utf-8") as f:
    for line in f:
        parts = line.split()
        if len(parts) == 4 and parts[0] == "int" and parts[1] == "string":
            ids[parts[2]] = parts[3]

with open(KT, encoding="utf-8") as f:
    text = f.read()

pattern = re.compile(r"(    const val (\w+) = )(0x[0-9A-Fa-f]{8})")
missing, changed = [], []


def repl(m):
    name = m.group(2)
    new = ids.get(name)
    if new is None:
        missing.append(name)
        return m.group(0)
    if m.group(0) != m.group(1) + new:
        changed.append((name, m.group(3), new))
    return m.group(1) + new


new_text = pattern.sub(repl, text)

print(f"constants: {len(pattern.findall(text))}")
print(f"changed:   {len(changed)}")
for name, before, after in changed[:15]:
    print(f"  {name}: {before} -> {after}")
if missing:
    print("missing in R.txt:", ", ".join(missing))
    sys.exit(1)

with open(KT, "w", encoding="utf-8", newline="\n") as f:
    f.write(new_text)
print("written", KT)
