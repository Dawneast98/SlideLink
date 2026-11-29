@echo off
setlocal EnableExtensions
set "ROOT=%~dp0"
set "OUT=%ROOT%out"
set "ASSETS=%ROOT%assets\example-slides"
set "JDK_BIN="

rem Oracle's Windows javapath shim can expose java/javac but not jar. Prefer a real JDK bin folder.
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" if exist "%JAVA_HOME%\bin\jar.exe" set "JDK_BIN=%JAVA_HOME%\bin\"
if not defined JDK_BIN for /d %%D in ("%ProgramFiles%\Java\jdk-*") do if exist "%%~fD\bin\javac.exe" if exist "%%~fD\bin\jar.exe" set "JDK_BIN=%%~fD\bin\"
if not defined JDK_BIN for /f "delims=" %%I in ('where javac 2^>nul') do if exist "%%~dpIjar.exe" set "JDK_BIN=%%~dpI"
if not defined JDK_BIN (echo ERROR: A full JDK 17 or newer with javac and jar is required. & exit /b 1)

if exist "%OUT%" rmdir /s /q "%OUT%"
mkdir "%OUT%"
if not exist "%ASSETS%" mkdir "%ASSETS%"

dir /s /b "%ROOT%src\*.java" > "%ROOT%sources.txt"
"%JDK_BIN%javac.exe" --release 17 -encoding UTF-8 -d "%OUT%" @"%ROOT%sources.txt"
if errorlevel 1 (echo BUILD FAILED: compilation error. & exit /b 1)

"%JDK_BIN%java.exe" -cp "%OUT%" slidelink.tools.ExampleSlideGenerator "%ASSETS%"
if errorlevel 1 (echo BUILD FAILED: could not generate example slides. & exit /b 1)

"%JDK_BIN%jar.exe" --create --file "%ROOT%SlideLink.jar" --main-class slidelink.SlideLinkApp -C "%OUT%" . -C "%ROOT%assets" example-slides
if errorlevel 1 (echo BUILD FAILED: JAR creation error. & exit /b 1)
del "%ROOT%sources.txt" 2>nul
echo BUILD SUCCESS: SlideLink.jar created.
endlocal
