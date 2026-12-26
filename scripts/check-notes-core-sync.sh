#!/usr/bin/env bash
# Checks that VictorFiles uses this repo's notes-core and keeps no copy of its own.
#
# Since Victorious93/VictorFiles#101, VictorFiles compiles notes-core from a pinned
# git submodule at third_party/VictorNotes instead of keeping its own copy.
#
# Usage: scripts/check-notes-core-sync.sh /path/to/VictorFiles
#   exit 0: VictorFiles has no notes engine copy, and its submodule holds the same notes-core files
#   exit 1: drift, a leftover copy, or the submodule is missing or not checked out
# A VictorFiles checkout from before #101 still has its own copy; that copy is compared directly.
set -euo pipefail
VF="${1:?path to a VictorFiles checkout}"
HERE="$(cd "$(dirname "$0")/.." && pwd)"
rc=0
REL="src/main/kotlin/ai/victorious/filemanager/core/notes"

if [ -d "$VF/core/$REL" ]; then
  echo "VictorFiles still has its own notes engine copy (checkout from before the submodule switch)."
  for kind in main test; do
    diff -ru "$VF/core/src/$kind/kotlin/ai/victorious/filemanager/core/notes" \
             "$HERE/notes-core/src/$kind/kotlin/ai/victorious/filemanager/core/notes" || rc=1
  done
  if [ "$rc" = 0 ]; then echo "notes-core matches VictorFiles"; else echo "notes-core differs from VictorFiles (see above)"; fi
  exit "$rc"
fi

SUB="$VF/third_party/VictorNotes"
if [ ! -f "$SUB/notes-core/build.gradle.kts" ]; then
  echo "VictorFiles has no notes engine copy, but its third_party/VictorNotes submodule is not checked out."
  echo "Run in VictorFiles: git submodule update --init --recursive"
  exit 1
fi

PIN="$(git -C "$VF" ls-tree HEAD third_party/VictorNotes 2>/dev/null | awk '{print $3}')"
GOT="$(git -C "$SUB" rev-parse HEAD 2>/dev/null || true)"
echo "VictorFiles pins VictorNotes at ${PIN:-unknown}; submodule checkout is ${GOT:-unknown}."
if [ -n "$PIN" ] && [ -n "$GOT" ] && [ "$PIN" != "$GOT" ]; then
  echo "Submodule checkout does not match the pinned commit."
  rc=1
fi

for kind in main test; do
  diff -ru "$SUB/notes-core/src/$kind/kotlin/ai/victorious/filemanager/core/notes" \
           "$HERE/notes-core/src/$kind/kotlin/ai/victorious/filemanager/core/notes" || rc=1
done

if [ "$rc" = 0 ]; then
  echo "VictorFiles uses notes-core from its VictorNotes submodule, and the files match this repo."
else
  echo "notes-core differs from the copy VictorFiles builds (see above)."
fi
exit "$rc"
