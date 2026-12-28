#!/bin/bash
# Builds Void.exe for 64-bit Windows.
set -e; cd "$(dirname "$0")"; rm -rf ui; cp -r ../assets ui
sed -i 's#<script src="spotify.js">#<link rel="icon" href="icon.png"><script src="boot.js"></script><script src="desktop.js"></script><script src="spotify.js">#' ui/index.html; cp icon.png ui/
x86_64-w64-mingw32-windres --preprocessor=gcc --preprocessor-arg=-E --preprocessor-arg=-xc --preprocessor-arg=-DRC_INVOKED void.rc -O coff -o rsrc_windows_amd64.syso
GOOS=windows GOARCH=amd64 CGO_ENABLED=0 go build -trimpath -ldflags "-s -w -H windowsgui" -o ../Void.exe .
CGO_ENABLED=0 go build -o ../out/void-test .
