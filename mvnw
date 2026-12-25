#!/bin/sh
# Apache Maven Wrapper (only-script) for POSIX shells
set -eu

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
PROPS_FILE="$SCRIPT_DIR/.mvn/wrapper/maven-wrapper.properties"

if [ ! -f "$PROPS_FILE" ]; then
  echo "ERROR: Cannot find $PROPS_FILE" >&2
  exit 1
fi

DIST_URL="$(grep '^distributionUrl=' "$PROPS_FILE" | cut -d'=' -f2-)"
if [ -z "$DIST_URL" ]; then
  echo "ERROR: distributionUrl not set in $PROPS_FILE" >&2
  exit 1
fi

DIST_ZIP="$(basename "$DIST_URL")"
DIST_NAME="${DIST_ZIP%-bin.zip}"
MAVEN_HOME_BASE="${MAVEN_USER_HOME:-$HOME/.m2}/wrapper/dists"
MAVEN_DIST_DIR="$MAVEN_HOME_BASE/$DIST_NAME"
MVN_BIN="$MAVEN_DIST_DIR/$DIST_NAME/bin/mvn"

if [ ! -x "$MVN_BIN" ]; then
  echo "Downloading $DIST_URL..."
  mkdir -p "$MAVEN_DIST_DIR"
  TMP_ZIP="$MAVEN_DIST_DIR/$DIST_ZIP"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$DIST_URL" -o "$TMP_ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget -q "$DIST_URL" -O "$TMP_ZIP"
  else
    echo "ERROR: curl or wget is required to download Maven." >&2
    exit 1
  fi
  unzip -q -o "$TMP_ZIP" -d "$MAVEN_DIST_DIR"
  rm -f "$TMP_ZIP"
fi

exec "$MVN_BIN" "$@"
