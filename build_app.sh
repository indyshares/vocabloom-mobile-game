#!/usr/bin/env bash
set -euo pipefail

# ==============================================================================
# VOCABLOOM Build Script (Linux / macOS / Git Bash / WSL)
# Usage:
#   ./build_app.sh [debug|test|verify|release|bundle] [--offline] [--help]
# ==============================================================================

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MODE="debug"
EXTRA_ARGS=()

print_help() {
  cat <<'EOF'
VOCABLOOM Android Build Helper

Usage:
  ./build_app.sh [mode] [options]

Modes:
  debug     Build Debug APK (:app:assembleDebug) [default]
  test      Run Unit & Robolectric tests (:app:testDebugUnitTest)
  verify    Run all tests AND build Debug APK (:app:testDebugUnitTest :app:assembleDebug)
  release   Build signed Release APK (:app:assembleRelease)
  bundle    Build signed Release AAB (:app:bundleRelease)

Options:
  --offline Pass --offline to Gradle
  --info    Pass --info to Gradle
  --stacktrace Pass --stacktrace to Gradle
  -h, --help Show this help message

Release Signing Environment Variables (required only for release/bundle):
  STORE_PASSWORD   Keystore password
  KEY_PASSWORD     Key password (alias: upload)
  KEYSTORE_PATH    Optional path to .jks/.keystore (default: ./my-upload-key.jks)
EOF
}

for arg in "$@"; do
  case "$arg" in
    debug|test|verify|release|bundle)
      MODE="$arg"
      ;;
    --offline|--info|--stacktrace|--no-daemon|--rerun-tasks)
      EXTRA_ARGS+=("$arg")
      ;;
    -h|--help)
      print_help
      exit 0
      ;;
    *)
      echo "[ERROR] Unknown argument: $arg"
      echo "Run './build_app.sh --help' for usage."
      exit 1
      ;;
  esac
done

echo "============================================================"
echo " VOCABLOOM Build Script (mode: $MODE)"
echo "============================================================"

# 1. Verify Java (JDK 11+)
if ! command -v java >/dev/null 2>&1; then
  if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    export PATH="$JAVA_HOME/bin:$PATH"
  else
    echo "[ERROR] Java (JDK 11+) was not found in PATH or JAVA_HOME."
    echo "Please install JDK 17 or JDK 21 and set JAVA_HOME."
    exit 1
  fi
fi

JAVA_VER_RAW="$(java -version 2>&1 | head -n 1)"
echo "[OK] Java: $JAVA_VER_RAW"

# 2. Verify Android SDK (without creating local.properties)
if [ -z "${ANDROID_SDK_ROOT:-}" ]; then
  if [ -n "${ANDROID_HOME:-}" ] && [ -d "$ANDROID_HOME" ]; then
    export ANDROID_SDK_ROOT="$ANDROID_HOME"
  else
    for candidate in \
      "$HOME/Android/Sdk" \
      "$HOME/Library/Android/sdk" \
      "/usr/lib/android-sdk" \
      "/opt/android-sdk"; do
      if [ -d "$candidate" ]; then
        export ANDROID_SDK_ROOT="$candidate"
        export ANDROID_HOME="$candidate"
        break
      fi
    done
  fi
fi

if [ -z "${ANDROID_SDK_ROOT:-}" ] || [ ! -d "$ANDROID_SDK_ROOT" ]; then
  echo "[ERROR] Android SDK not found."
  echo "Please set ANDROID_SDK_ROOT (or ANDROID_HOME) to your Android SDK directory."
  exit 1
fi
echo "[OK] Android SDK: $ANDROID_SDK_ROOT"

# 3. Restore debug.keystore ONLY if missing (never modify existing keystore files)
if [ ! -f "$PROJECT_ROOT/debug.keystore" ]; then
  if [ -f "$PROJECT_ROOT/debug.keystore.base64" ]; then
    echo "[INFO] debug.keystore not found locally; restoring from debug.keystore.base64..."
    if base64 --decode "$PROJECT_ROOT/debug.keystore.base64" > "$PROJECT_ROOT/debug.keystore" 2>/dev/null; then
      echo "[OK] Restored debug.keystore"
    elif base64 -D -i "$PROJECT_ROOT/debug.keystore.base64" -o "$PROJECT_ROOT/debug.keystore" 2>/dev/null; then
      echo "[OK] Restored debug.keystore"
    else
      rm -f "$PROJECT_ROOT/debug.keystore"
      echo "[ERROR] Failed to decode debug.keystore.base64."
      exit 1
    fi
  else
    echo "[WARN] Neither debug.keystore nor debug.keystore.base64 was found."
  fi
else
  echo "[OK] Debug keystore present"
fi

# 4. Check .env (optional for offline mode)
if [ -f "$PROJECT_ROOT/.env" ]; then
  echo "[OK] Using .env configuration"
else
  echo "[INFO] .env not found; using .env.example defaults (100% offline mode enabled)"
fi

# 5. Locate Gradle executable
GRADLE_CMD=""
if command -v gradle >/dev/null 2>&1; then
  GRADLE_CMD="gradle"
elif [ -x "$PROJECT_ROOT/gradlew" ]; then
  GRADLE_CMD="$PROJECT_ROOT/gradlew"
else
  echo "[ERROR] Neither 'gradle' nor './gradlew' was found."
  echo "Please install Gradle 9.x or run from Android Studio."
  exit 1
fi
echo "[OK] Using build tool: $GRADLE_CMD"

# 6. Validate release signing parameters if building release/bundle
if [ "$MODE" = "release" ] || [ "$MODE" = "bundle" ]; then
  TARGET_KEYSTORE="${KEYSTORE_PATH:-$PROJECT_ROOT/my-upload-key.jks}"
  if [ ! -f "$TARGET_KEYSTORE" ]; then
    echo "[ERROR] Release keystore not found at: $TARGET_KEYSTORE"
    echo "Set KEYSTORE_PATH or place my-upload-key.jks in the project root."
    exit 1
  fi
  if [ -z "${STORE_PASSWORD:-}" ] || [ -z "${KEY_PASSWORD:-}" ]; then
    echo "[ERROR] STORE_PASSWORD and KEY_PASSWORD environment variables are required for $MODE builds."
    exit 1
  fi
fi

# 7. Execute Gradle tasks
cd "$PROJECT_ROOT"
case "$MODE" in
  debug)
    "$GRADLE_CMD" :app:assembleDebug "${EXTRA_ARGS[@]}"
    APK_PATH="$PROJECT_ROOT/app/build/outputs/apk/debug/app-debug.apk"
    echo "------------------------------------------------------------"
    echo "[SUCCESS] Debug APK ready: $APK_PATH"
    ;;
  test)
    "$GRADLE_CMD" :app:testDebugUnitTest "${EXTRA_ARGS[@]}"
    echo "------------------------------------------------------------"
    echo "[SUCCESS] All Unit & Robolectric tests passed."
    ;;
  verify)
    "$GRADLE_CMD" :app:testDebugUnitTest :app:assembleDebug "${EXTRA_ARGS[@]}"
    APK_PATH="$PROJECT_ROOT/app/build/outputs/apk/debug/app-debug.apk"
    echo "------------------------------------------------------------"
    echo "[SUCCESS] Tests passed and Debug APK ready: $APK_PATH"
    ;;
  release)
    "$GRADLE_CMD" :app:assembleRelease "${EXTRA_ARGS[@]}"
    APK_PATH="$PROJECT_ROOT/app/build/outputs/apk/release/app-release.apk"
    echo "------------------------------------------------------------"
    echo "[SUCCESS] Release APK ready: $APK_PATH"
    ;;
  bundle)
    "$GRADLE_CMD" :app:bundleRelease "${EXTRA_ARGS[@]}"
    AAB_PATH="$PROJECT_ROOT/app/build/outputs/bundle/release/app-release.aab"
    echo "------------------------------------------------------------"
    echo "[SUCCESS] Release AAB ready: $AAB_PATH"
    ;;
esac
