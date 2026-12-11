@echo off
setlocal
set VERSION=9.6.0
set GRADLE_HOME_DIR=%USERPROFILE%\.gradle\nova-gradle-%VERSION%
if not exist "%GRADLE_HOME_DIR%\gradle-%VERSION%\bin\gradle.bat" (
  if not exist "%GRADLE_HOME_DIR%" mkdir "%GRADLE_HOME_DIR%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%VERSION%-bin.zip' -OutFile '%GRADLE_HOME_DIR%\gradle.zip'; Expand-Archive -Path '%GRADLE_HOME_DIR%\gradle.zip' -DestinationPath '%GRADLE_HOME_DIR%' -Force; Remove-Item '%GRADLE_HOME_DIR%\gradle.zip'"
  if errorlevel 1 exit /b 1
)
call "%GRADLE_HOME_DIR%\gradle-%VERSION%\bin\gradle.bat" %*
