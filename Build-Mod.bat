@echo off
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
  echo JDK 25 is missing or not on PATH. Install a JDK, not just a JRE.
  pause
  exit /b 1
)
set "GRADLE_CMD="
where gradle >nul 2>nul
if not errorlevel 1 set "GRADLE_CMD=gradle"
if not defined GRADLE_CMD if exist "C:\gradle-9.9.3\bin\gradle.bat" set "GRADLE_CMD=C:\gradle-9.9.3\bin\gradle.bat"
if not defined GRADLE_CMD (
  echo Gradle is missing. Add Gradle to PATH or install Gradle 9.6.1 or newer.
  pause
  exit /b 1
)
"%GRADLE_CMD%" build
if errorlevel 1 (
  echo.
  echo Build failed. Copy the error text so it can be fixed.
  pause
  exit /b 1
)
echo.
echo Mod JAR created in build\libs
pause
