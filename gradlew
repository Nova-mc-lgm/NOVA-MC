#!/usr/bin/env sh
set -eu
VERSION=9.6.0
GRADLE_HOME_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}/nova-gradle-$VERSION"
if [ ! -x "$GRADLE_HOME_DIR/gradle-$VERSION/bin/gradle" ]; then
  mkdir -p "$GRADLE_HOME_DIR"
  ZIP="$GRADLE_HOME_DIR/gradle-$VERSION-bin.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fL "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -o "$ZIP"
  else
    echo "curl is required to download Gradle $VERSION" >&2
    exit 1
  fi
  if ! command -v unzip >/dev/null 2>&1; then
    echo "unzip is required to extract Gradle $VERSION" >&2
    exit 1
  fi
  unzip -q -o "$ZIP" -d "$GRADLE_HOME_DIR"
  rm -f "$ZIP"
fi
exec "$GRADLE_HOME_DIR/gradle-$VERSION/bin/gradle" "$@"
