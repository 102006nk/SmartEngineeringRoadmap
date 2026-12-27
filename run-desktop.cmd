@echo off
setlocal

pushd "%~dp0desktop-frontend"
if errorlevel 1 (
    echo Could not find the desktop-frontend project folder.
    exit /b 1
)

call mvn javafx:run
set "maven_exit_code=%ERRORLEVEL%"
popd
exit /b %maven_exit_code%
