#!/usr/bin/env python3
"""Moves a module's Android string/drawable resources to Compose Multiplatform resources and rewrites the Kotlin that uses them.

usage: tools/cmp_resources.py <module dir, e.g. feature/random> <kotlin package of the module, e.g. com.ilsecondodasinistra.discography.core.ui>

- res/values*/strings.xml -> src/commonMain/composeResources/values/strings.xml (`%%` -> `%`, `%d` -> `%1$d`: Compose resources only know numbered %s/%d)
- res/drawable/*.xml stay where they are unless listed in --drawables (vector drawables without gradients move)
- R.string.x / R.plurals.x / R.array.x / R.drawable.x -> Res.string.x ... with the imports Compose resources need
Idempotent on already converted files.
"""
import re, sys, glob, os, shutil

import subprocess
module, pkg = sys.argv[1], sys.argv[2]
drawables = [a for a in sys.argv[3:]]
res_pkg = pkg + ".generated.resources"
root = os.path.abspath(module)

# ---- 0. KMP layout: src/main/kotlin -> commonMain, src/test/kotlin -> jvmTest, src/main/res -> src/res_tmp (emptied below)
def gitmv(a, b):
    a, b = os.path.join(root, a), os.path.join(root, b)
    if os.path.exists(a) and not os.path.exists(b):
        os.makedirs(os.path.dirname(b), exist_ok=True)
        subprocess.run(["git", "mv", a, b], check=True)
gitmv("src/main/kotlin", "src/commonMain/kotlin")
gitmv("src/test/kotlin", "src/jvmTest/kotlin")
gitmv("src/main/res", "src/res_tmp")

# ---- strings.xml
old = os.path.join(root, "src/res_tmp/values/strings.xml")
new_dir = os.path.join(root, "src/commonMain/composeResources/values")
if os.path.exists(old):
    os.makedirs(new_dir, exist_ok=True)
    s = open(old).read()
    s = s.replace("%%", "%")
    # Android string escapes that Compose resources do not interpret (they would show up literally)
    s = s.replace("\\'", "'").replace('\\"', '"')
    s = re.sub(r"%d", "%1$d", s)
    open(os.path.join(new_dir, "strings.xml"), "w").write(s)
    os.remove(old)
    try: os.rmdir(os.path.dirname(old))
    except OSError: pass

# ---- drawables
for d in drawables:
    src = os.path.join(root, "src/res_tmp/drawable", d + ".xml")
    if os.path.exists(src):
        dst_dir = os.path.join(root, "src/commonMain/composeResources/drawable")
        os.makedirs(dst_dir, exist_ok=True)
        shutil.move(src, os.path.join(dst_dir, d + ".xml"))

# ---- Kotlin
ALIASES = {"stringResource", "pluralStringResource", "stringArrayResource", "painterResource"}
for f in glob.glob(root + "/src/**/*.kt", recursive=True):
    t = open(f).read()
    orig = t
    used = set(re.findall(r"\bR\.(?:string|plurals|array|drawable)\.([A-Za-z0-9_]+)", t))
    # only rewrite plain `R.` (this module's R), not `Foo.R.`/`CoreUiR.`
    t = re.sub(r"(?<![A-Za-z0-9_.])R\.(string|plurals|array|drawable)\.([A-Za-z0-9_]+)", r"Res.\1.\2", t)
    if t != orig:
        t = t.replace(f"import {pkg}.R\n", "")
        for a in ALIASES:
            t = t.replace(f"import androidx.compose.ui.res.{a}\n", f"import org.jetbrains.compose.resources.{a}\n")
        imports = [f"import {res_pkg}.Res"] + [f"import {res_pkg}.{n}" for n in sorted(used)]
        lines = t.split("\n")
        idx = next((i for i, l in enumerate(lines) if l.startswith("import ")), None)
        if idx is None:
            idx = next(i for i, l in enumerate(lines) if l.startswith("package ")) + 1
        for imp in imports:
            if imp not in lines:
                lines.insert(idx, imp)
        t = "\n".join(lines)
        open(f, "w").write(t)
        print("rewrote", os.path.relpath(f, root))
