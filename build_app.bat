@echo off
setlocal enabledelayedexpansion

REM ==============================================================================
REM VOCABLOOM Build Script (Windows)
REM Usage:
REM   build_app.bat [debug^|test^|verify^|release^|bundle] [--offline] [--help]
REM ==============================================================================

set "PROJECT_ROOT=%~dp0"
if "%PROJECT_ROOT:~-1%"=="\" set "PROJECT_ROOT=%PROJECT_ROOT:~0,-1%"
set "MODE=debug"
set "EXTRA_ARGS="

:parse_args
if "%~1"=="" goto args_done
if /I "%~1"=="debug" (set "MODE=debug" & shift & goto parse_args)
if /I "%~1"=="test" (set "MODE=test" & shift & goto parse_args)
if /I "%~1"=="verify" (set "MODE=verify" & shift & goto parse_args)
if /I "%~1"=="release" (set "MODE=release" & shift & goto parse_args)
if /I "%~1"=="bundle" (set "MODE=bundle" & shift & goto parse_args)
if /I "%~1"=="--offline" (set "EXTRA_ARGS=!EXTRA_ARGS! --offline" & shift & goto parse_args)
if /I "%~1"=="--info" (set "EXTRA_ARGS=!EXTRA_ARGS! --info" & shift & goto parse_args)
if /I "%~1"=="--stacktrace" (set "EXTRA_ARGS=!EXTRA_ARGS! --stacktrace" & shift & goto parse_args)
if /I "%~1"=="-h" goto show_help
if /I "%~1"=="--help" goto show_help

echo [ERROR] Unknown argument: %~1
echo Run "build_app.bat --help" for usage.
exit /b 1

:show_help
echo VOCABLOOM Android Build Helper (Windows)
echo.
echo Usage:
echo   build_app.bat [mode] [options]
echo.
echo Modes:
echo   debug     Build Debug APK (:app:assembleDebug) [default]
echo   test      Run Unit ^& Robolectric tests (:app:testDebugUnitTest)
echo   verify    Run all tests AND build Debug APK
echo   release   Build signed Release APK (:app:assembleRelease)
echo   bundle    Build signed Release AAB (:app:bundleRelease)
echo.
echo Options:
echo   --offline     Pass --offline to Gradle
echo   --info        Pass --info to Gradle
echo   --stacktrace  Pass --stacktrace to Gradle
exit /b 0

:args_done
echo ============================================================
echo  VOCABLOOM Build Script (mode: %MODE%)
echo ============================================================

REM 1. Verify Java
where java >nul 2>&1
if errorlevel 1 (
  if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
    set "PATH=%JAVA_HOME%\bin;%PATH%"
  ) else (
    echo [ERROR] Java ^(JDK 11+^) not found in PATH or JAVA_HOME.
    exit /b 1
  )
)
echo [OK] Java detected

REM 2. Verify Android SDK
if not defined ANDROID_SDK_ROOT (
  if defined ANDROID_HOME (
    set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
  ) else if exist "%LOCALAPPDATA%\Android\Sdk" (
    set "ANDROID_SDK_ROOT=%LOCALAPPDATA%\Android\Sdk"
    set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
  )
)
if not defined ANDROID_SDK_ROOT (
  echo [ERROR] Android SDK not found. Please set ANDROID_SDK_ROOT or ANDROID_HOME.
  exit /b 1
)
echo [OK] Android SDK: %ANDROID_SDK_ROOT%

REM 3. Restore debug.keystore ONLY if missing on fresh clone
if not exist "%PROJECT_ROOT%\debug.keystore" (
  if exist "%PROJECT_ROOT%\debug.keystore.base64" (
    echo [INFO] Restoring debug.keystore from debug.keystore.base64...
    certutil -decode "%PROJECT_ROOT%\debug.keystore.base64" "%PROJECT_ROOT%\debug.keystore" >nul
    if errorlevel 1 (
      echo [ERROR] Failed to decode debug.keystore.base64.
      exit /b 1
    )
    echo [OK] Restored debug.keystore
  )
) else (
  echo [OK] Debug keystore present
)

REM 4. Check .env
if exist "%PROJECT_ROOT%\.env" (
  echo [OK] Using .env configuration
) else (
  echo [INFO] .env not found; using .env.example defaults ^(100%% offline mode^)
)

REM 5. Locate Gradle
set "GRADLE_CMD="
where gradle >nul 2>&1
if not errorlevel 1 (
  set "GRADLE_CMD=gradle"
) else if exist "%PROJECT_ROOT%\gradlew.bat" (
  set "GRADLE_CMD=%PROJECT_ROOT%\gradlew.bat"
) else (
  echo [ERROR] Neither gradle nor gradlew.bat was found.
  exit /b 1
)
echo [OK] Using build tool: %GRADLE_CMD%

REM 6. Validate release signing
if /I "%MODE%"=="release" goto check_signing
if /I "%MODE%"=="bundle" goto check_signing
goto run_build

:check_signing
if not defined KEYSTORE_PATH set "KEYSTORE_PATH=%PROJECT_ROOT%\my-upload-key.jks"
if not exist "%KEYSTORE_PATH%" (
  echo [ERROR] Release keystore not found: %KEYSTORE_PATH%
  exit /b 1
)
if not defined STORE_PASSWORD (
  echo [ERROR] STORE_PASSWORD and KEY_PASSWORD are required for %MODE%.
  exit /b 1
)
if not defined KEY_PASSWORD (
  echo [ERROR] STORE_PASSWORD and KEY_PASSWORD are required for %MODE%.
  exit /b 1
)

:run_build
pushd "%PROJECT_ROOT%"
if /I "%MODE%"=="debug" (
  call %GRADLE_CMD% :app:assembleDebug %EXTRA_ARGS%
  if errorlevel 1 (popd & exit /b 1)
  echo [SUCCESS] Debug APK ready: %PROJECT_ROOT%\app\build\outputs\apk\debug\app-debug.apk
) else if /I "%MODE%"=="test" (
  call %GRADLE_CMD% :app:testDebugUnitTest %EXTRA_ARGS%
  if errorlevel 1 (popd & exit /b 1)
  echo [SUCCESS] All Unit ^& Robolectric tests passed.
) else if /I "%MODE%"=="verify" (
  call %GRADLE_CMD% :app:testDebugUnitTest :app:assembleDebug %EXTRA_ARGS%
  if errorlevel 1 (popd & exit /b 1)
  echo [SUCCESS] Tests passed and Debug APK ready: %PROJECT_ROOT%\app\build\outputs\apk\debug\app-debug.apk
) else if /I "%MODE%"=="release" (
  call %GRADLE_CMD% :app:assembleRelease %EXTRA_ARGS%
  if errorlevel 1 (popd & exit /b 1)
  echo [SUCCESS] Release APK ready: %PROJECT_ROOT%\app\build\outputs\apk\release\app-release.apk
) else if /I "%MODE%"=="bundle" (
  call %GRADLE_CMD% :app:bundleRelease %EXTRA_ARGS%
  if errorlevel 1 (popd & exit /b 1)
  echo [SUCCESS] Release AAB ready: %PROJECT_ROOT%\app\build\outputs\bundle\release\app-release.aab
)
popd
exit /b 0
