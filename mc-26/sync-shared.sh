#!/bin/bash
set -e
cd "$(dirname "$0")"
src=../mc-1.21.11/src/main
for p in shattering render proto show config; do
  rsync -a --delete "$src/java/dev/scrollsmp/fx/$p/" "src/main/java/dev/scrollsmp/fx/$p/"
done
rsync -a "$src/java/dev/scrollsmp/fx/FxCore.java" src/main/java/dev/scrollsmp/fx/FxCore.java
rsync -a --delete --exclude shaders "$src/resources/assets/scrollsfx/" src/main/resources/assets/scrollsfx/
