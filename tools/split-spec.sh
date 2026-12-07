#!/usr/bin/env bash
# Splits docs/archive/FULL-SPEC.md into docs/spec/*.md at each "## " heading.
set -euo pipefail
SRC="docs/archive/FULL-SPEC.md"
OUT="docs/spec"
SKIP="docs/archive/skipped"
[ -f "$SRC" ] || { echo "Missing $SRC"; exit 1; }
mkdir -p "$OUT" "$SKIP"
rm -f "$OUT"/*.md "$SKIP"/*.md
awk -v out="$OUT" -v skip="$SKIP" '
function target(h) {
  if (h ~ /^Role/)                      return out  "/01-role.md"
  if (h ~ /^Context/)                   return out  "/02-context.md"
  if (h ~ /^Goal/)                      return out  "/03-goal.md"
  if (h ~ /^Technical requirements/)    return out  "/04-technical-requirements.md"
  if (h ~ /^YouTube API access/)        return out  "/05-youtube-api.md"
  if (h ~ /^YouTube accounts/)          return out  "/06-accounts.md"
  if (h ~ /^AutoUploader/)              return out  "/07-autouploader.md"
  if (h ~ /^Taskbar progress/)          return out  "/08-taskbar.md"
  if (h ~ /^Preparation for a web/)     return out  "/09-future-web-api.md"
  if (h ~ /^Preparation for a command/) return out  "/10-future-cli.md"
  if (h ~ /^Data storage/)              return out  "/11-data-storage.md"
  if (h ~ /^Internationalization/)      return out  "/12-i18n.md"
  if (h ~ /^Packaging and launching/)   return out  "/13-packaging.md"
  if (h ~ /^Development method/)        return out  "/14-tdd-method.md"
  if (h ~ /^Step-by-step delivery/)     return skip "/git-delivery-old.md"
  if (h ~ /^Testing/)                   return out  "/16-testing.md"
  if (h ~ /^How to work/)               return skip "/how-to-work-old.md"
  if (h ~ /^Constraints/)               return out  "/17-constraints.md"
  if (h ~ /^Out of scope/)              return out  "/18-out-of-scope.md"
  return out "/99-other.md"
}
NR == 1 { file = out "/00-header.md" }
/^## /  { if (file != "") close(file); file = target(substr($0, 4)) }
{ print >> file }
' "$SRC"
sed -i 's#<PATH>#legacy-csharp/#g' "$OUT"/*.md
echo "Created:"
wc -l "$OUT"/*.md