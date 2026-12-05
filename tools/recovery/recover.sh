#!/bin/sh
# Offline one-file recovery. No DeployMC/Java/plugin/network/eval/secrets/restart/ack.
set -eu

SOURCE_FILE=${1:?SOURCE_FILE}
TARGET=${2:?TARGET}
EXPECTED_SHA256=${3:?EXPECTED_SHA256}
BACKUP_DIR=${4:?BACKUP_DIR}

# Server and every supervisor must already be stopped by the operator.
[ -f "$SOURCE_FILE" ] || { echo "UNKNOWN source missing" >&2; exit 1; }
[ ! -L "$SOURCE_FILE" ] || { echo "UNKNOWN source link" >&2; exit 1; }
[ -f "$TARGET" ] || { echo "UNKNOWN target missing" >&2; exit 1; }
[ ! -L "$TARGET" ] || { echo "UNKNOWN target link" >&2; exit 1; }
case "$EXPECTED_SHA256" in
  *[!0-9a-f]*|'') echo "UNKNOWN hash" >&2; exit 1 ;;
esac
[ "${#EXPECTED_SHA256}" -eq 64 ] || { echo "UNKNOWN hash" >&2; exit 1; }

mkdir -p "$BACKUP_DIR"
[ ! -L "$BACKUP_DIR" ] || { echo "UNKNOWN backup link" >&2; exit 1; }

if command -v sha256sum >/dev/null 2>&1; then
  hash_file() { sha256sum "$1" | awk '{print $1}'; }
elif command -v shasum >/dev/null 2>&1; then
  hash_file() { shasum -a 256 "$1" | awk '{print $1}'; }
else
  echo "UNKNOWN sha256 unavailable" >&2; exit 1
fi

SOURCE_HASH=$(hash_file "$SOURCE_FILE")
[ "$SOURCE_HASH" = "$EXPECTED_SHA256" ] || { echo "UNKNOWN source hash mismatch" >&2; exit 1; }

BACKUP_FILE=$BACKUP_DIR/$(basename "$TARGET").before-recovery
cp -p "$TARGET" "$BACKUP_FILE" || { echo "UNKNOWN backup failed" >&2; exit 1; }
TARGET_BEFORE=$(hash_file "$TARGET")
[ "$(hash_file "$BACKUP_FILE")" = "$TARGET_BEFORE" ] || { echo "UNKNOWN backup mismatch" >&2; exit 1; }

TMP=$(mktemp "$(dirname "$TARGET")/.recover.XXXXXX")
trap 'rm -f "$TMP"' EXIT HUP INT TERM
cp "$SOURCE_FILE" "$TMP"
chmod 600 "$TMP" 2>/dev/null || true
[ "$(hash_file "$TMP")" = "$EXPECTED_SHA256" ] || { echo "UNKNOWN staged hash mismatch" >&2; exit 1; }
mv "$TMP" "$TARGET"
trap - EXIT HUP INT TERM

[ "$(hash_file "$TARGET")" = "$EXPECTED_SHA256" ] || { echo "UNKNOWN target hash mismatch" >&2; exit 1; }
echo "recovered; SHA-256 verified; backup=$BACKUP_FILE; no restart; no safe-state acknowledgment; no ROLLED_BACK claim"
