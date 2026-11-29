@echo off
setlocal EnableExtensions
set "ROOT=%~dp0"
if not exist "%ROOT%SlideLink.jar" (
  echo SlideLink.jar was not found. Building it now...
  call "%ROOT%build.bat" || exit /b 1
)
java -jar "%ROOT%SlideLink.jar"
endlocal
