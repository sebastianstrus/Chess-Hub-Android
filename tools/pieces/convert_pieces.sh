#!/bin/sh
# Re-creates app/src/main/res/drawable/piece_*.xml from the SVG piece sets of the iOS app.
#   tools/pieces/convert_pieces.sh [path to the iOS project]
# Needs Android Studio (for its Java runtime and SVG converter).
set -e
here=$(cd "$(dirname "$0")" && pwd)
ios=${1:-"$HOME/Desktop/Chess-Hub"}
studio=${ANDROID_STUDIO:-"/Applications/Android Studio.app/Contents"}
"$studio/jbr/Contents/Home/bin/java" -cp "$studio/lib/*:$studio/plugins/android/lib/*" \
    "$here/ConvertPieces.java" \
    "$ios/Chess Hub/Resources/Assets.xcassets/Pieces" "$here/../../app/src/main/res/drawable"
