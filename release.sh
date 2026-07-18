#!/bin/bash
# Release script: bump version, tag, and push
# Usage: ./release.sh [patch|minor|major]
#   patch  -> 1.0.0 → 1.0.1  (default)
#   minor  -> 1.0.0 → 1.1.0
#   major  -> 1.0.0 → 2.0.0

set -euo pipefail

GRADLE_FILE="app/build.gradle.kts"
DISPLAY_TOGGLE="DisplayToggle.java"

bump="${1:-patch}"

# ---- Read current version ----
current_name=$(sed -n 's/.*versionName = "\(.*\)"/\1/p' "$GRADLE_FILE")
current_code=$(sed -n 's/.*versionCode = \([0-9]*\)/\1/p' "$GRADLE_FILE")

if [[ -z "$current_name" || -z "$current_code" ]]; then
  echo "❌ Cannot read version from $GRADLE_FILE"
  exit 1
fi

echo "Current version: $current_name (code $current_code)"

# ---- Parse semver ----
IFS='.' read -r major minor patch <<< "$current_name"
patch="${patch:-0}"

case "$bump" in
  major) ((major++)); minor=0; patch=0 ;;
  minor) ((minor++)); patch=0 ;;
  patch) ((patch++)) ;;
  *) echo "Unknown bump type: $bump"; exit 1 ;;
esac

new_name="${major}.${minor}.${patch}"
new_code=$((current_code + 1))

echo "New version:     $new_name (code $new_code)"

# ---- Update build.gradle.kts ----
sed -i "s/versionCode = $current_code/versionCode = $new_code/" "$GRADLE_FILE"
sed -i "s/versionName = \"$current_name\"/versionName = \"$new_name\"/" "$GRADLE_FILE"

# ---- Update DisplayToggle.java header comment ----
if grep -q "DisplayToggle - v$current_name" "$DISPLAY_TOGGLE" 2>/dev/null; then
  sed -i "s/DisplayToggle - v$current_name/DisplayToggle - v$new_name/" "$DISPLAY_TOGGLE"
fi

echo ""
echo "📝 Files updated:"
echo "   $GRADLE_FILE  ($current_name → $new_name, code $current_code → $new_code)"
if grep -q "DisplayToggle - v$new_name" "$DISPLAY_TOGGLE" 2>/dev/null; then
  echo "   $DISPLAY_TOGGLE  (version header)"
fi

# ---- Commit and tag ----
git add "$GRADLE_FILE"
git add "$DISPLAY_TOGGLE" 2>/dev/null || true
git commit -m "Bump version to $new_name"

tag="v$new_name"
git tag -a "$tag" -m "Release $new_name"

echo ""
echo "✅ Release ready: $tag"
echo ""
echo "Next step — push to trigger CI:"
echo "   git push origin master --tags"
