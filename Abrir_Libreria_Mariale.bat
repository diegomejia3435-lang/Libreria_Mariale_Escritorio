@echo off
setlocal
set "JAR_PATH=%~dp0target\libreria-mariale-desktop-1.0.0.jar"

if not exist "%JAR_PATH%" (
    echo [Aviso] No se encontro %JAR_PATH%.
    echo Ejecuta primero en esta carpeta: mvn clean package -DskipTests
    pause
    exit /b 1
)

set "JAVAW_BIN="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" set "JAVAW_BIN=%JAVA_HOME%\bin\javaw.exe"
if not defined JAVAW_BIN (
    for %%I in (javaw.exe) do if not "%%~$PATH:I"=="" set "JAVAW_BIN=%%~$PATH:I"
)
if not defined JAVAW_BIN if exist "%USERPROFILE%\.jdks\ms-21.0.11\bin\javaw.exe" set "JAVAW_BIN=%USERPROFILE%\.jdks\ms-21.0.11\bin\javaw.exe"

if not defined JAVAW_BIN (
    echo [Error] No se encontro Java 21 ^(javaw.exe^).
    echo Instala JDK 21 y asegurate de agregarlo al PATH o definir JAVA_HOME.
    pause
    exit /b 1
)

start "" "%JAVAW_BIN%" -Dsun.java2d.d3d=false -Dsun.java2d.noddraw=true -jar "%JAR_PATH%"
endlocal
