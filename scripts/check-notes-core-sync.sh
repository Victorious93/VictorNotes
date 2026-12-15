#!/usr/bin/env bash
# Shows any difference between notes-core and a VictorFiles checkout.
# Usage: scripts/check-notes-core-sync.sh /path/to/VictorFiles
set -euo pipefail
VF="${1:?path to a VictorFiles checkout}"
HERE="$(cd "$(dirname "$0")/.." && pwd)"
rc=0
for kind in main test; do
  diff -ru "$VF/core/src/$kind/kotlin/ai/victorious/filemanager/core/notes" \
           "$HERE/notes-core/src/$kind/kotlin/ai/victorious/filemanager/core/notes" || rc=1
done
if [ "$rc" = 0 ]; then echo "notes-core matches VictorFiles"; else echo "notes-core differs from VictorFiles (see above)"; fi
exit "$rc"
