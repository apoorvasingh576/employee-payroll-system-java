@echo off
@rem Apache Maven Wrapper (only-script) for Windows
setlocal EnableExtensions EnableDelayedExpansion

set "SCRIPT_DIR=%~dp0"
set "PROPS_FILE=%SCRIPT_DIR%.mvn\wrapper\maven-wrapper.properties"

if not exist "%PROPS_FILE%" (
    echo ERROR: Cannot find %PROPS_FILE% >&2
    exit /b 1
)

set "DIST_URL="
for /f "usebackq tokens=1,* delims==" %%A in ("%PROPS_FILE%") do (
    if "%%A"=="distributionUrl" set "DIST_URL=%%B"
)

if "%DIST_URL%"=="" (
    echo ERROR: distributionUrl not set in %PROPS_FILE% >&2
    exit /b 1
)

for %%F in ("%DIST_URL%") do set "DIST_ZIP=%%~nxF"
set "DIST_NAME=%DIST_ZIP:-bin.zip=%"

if "%MAVEN_USER_HOME%"=="" (
    set "MAVEN_HOME_BASE=%USERPROFILE%\.m2\wrapper\dists"
) else (
    set "MAVEN_HOME_BASE=%MAVEN_USER_HOME%\wrapper\dists"
)

set "MAVEN_DIST_DIR=%MAVEN_HOME_BASE%\%DIST_NAME%"
set "MVN_EXE=%MAVEN_DIST_DIR%\%DIST_NAME%\bin\mvn.cmd"

if not exist "%MVN_EXE%" (
    echo Downloading %DIST_URL%...
    powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; New-Item -ItemType Directory -Force -Path '%MAVEN_DIST_DIR%' | Out-Null; $zip='%MAVEN_DIST_DIR%\%DIST_ZIP%'; Invoke-WebRequest -Uri '%DIST_URL%' -OutFile $zip; Expand-Archive -Path $zip -DestinationPath '%MAVEN_DIST_DIR%' -Force; Remove-Item -Path $zip -Force"
    if errorlevel 1 (
        echo ERROR: Failed to download or extract Maven from %DIST_URL% >&2
        exit /b 1
    )
)

call "%MVN_EXE%" %*
exit /b %ERRORLEVEL%
