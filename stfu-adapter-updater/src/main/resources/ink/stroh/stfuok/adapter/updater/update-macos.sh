#!/bin/sh
# stfu-ok Updater helper for macOS (DEC Q128, Q130, J6, J7).
# Arguments: app process id, update zip, app bundle, log file, then the ditto, xattr and open programs.
# Waits until the app has ended, keeps the bundle as <bundle>.old, unpacks the new one, starts it and removes the
# backup; on any failure it restores the backup and starts the old version. Everything goes to the log file.
pid="$1"; zip="$2"; bundle="$3"; log="$4"; ditto="$5"; xattr="$6"; open="$7"
backup="$bundle.old"
mkdir -p "$(dirname "$log")"
exec >>"$log" 2>&1
echo "$(date -u +%Y-%m-%dT%H:%M:%SZ) updating $bundle from $zip"
while kill -0 "$pid" 2>/dev/null; do sleep 1; done

restore() {
    echo "install failed: $1; the old version stays"
    rm -rf "$bundle"
    mv "$backup" "$bundle"
    "$open" -n "$bundle"
    exit 1
}

rm -rf "$backup"
if ! mv "$bundle" "$backup"; then
    echo "install failed: $bundle cannot be replaced (no write access?); update by hand"
    "$open" -n "$bundle"
    exit 1
fi
"$ditto" -x -k "$zip" "$(dirname "$bundle")" || restore "unpacking failed"
[ -d "$bundle" ] || restore "the archive holds no $(basename "$bundle")"
"$xattr" -dr com.apple.quarantine "$bundle"
"$open" -n "$bundle" || restore "the new version does not start"
rm -rf "$backup"
rm -f "$zip"
echo "updated"
