#!/bin/bash
# Installs the built app on the running emulator and walks through it.
set -o pipefail
mkdir -p shots
adb install -r out/edmedprices-walk.apk && python3 -u scripts/walk.py shots 2>&1 | tee out/walk.log
