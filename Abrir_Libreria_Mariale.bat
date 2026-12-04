@echo off
setlocal EnableExtensions
title Libreria Mariale - Aplicacion de Escritorio
cd /d "%~dp0"

set "JAR_PATH=%~dp0target\libreria-mariale-desktop-1.0.0.jar"
set "JAVAW_BIN="

:: 1. Detectar Java 21 (JAVA_HOME, PATH o carpeta .jdks del usuario)
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" (
    set "JAVAW_BIN=%JAVA_HOME%\bin\javaw.exe"
)

if not defined JAVAW_BIN (
    for %%I in (javaw.exe) do if not "%%~$PATH:I"=="" (
        set "JAVAW_BIN=%%~$PATH:I"
        for %%J in ("%%~dpI..") do set "JAVA_HOME=%%~fJ"
    )
)

if not defined JAVAW_BIN if exist "%USERPROFILE%\.jdks\ms-21.0.11\bin\javaw.exe" (
    set "JAVA_HOME=%USERPROFILE%\.jdks\ms-21.0.11"
    set "JAVAW_BIN=%USERPROFILE%\.jdks\ms-21.0.11\bin\javaw.exe"
)

if not defined JAVAW_BIN if exist "%USERPROFILE%\.jdks" (
    for /d %%D in ("%USERPROFILE%\.jdks\*") do (
        if not defined JAVAW_BIN if exist "%%~fD\bin\javaw.exe" (
            set "JAVA_HOME=%%~fD"
            set "JAVAW_BIN=%%~fD\bin\javaw.exe"
        )
    )
)

if not defined JAVAW_BIN (
    echo [Error] No se encontro Java 21 ^(javaw.exe^).
    echo Instala JDK 21 ^(https://adoptium.net^) y asegurate de agregarlo al PATH o definir JAVA_HOME.
    pause
    exit /b 1
)

if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"

:: 2. Si es la primera vez y aun no existe el JAR, compilar automaticamente con Maven Wrapper
if not exist "%JAR_PATH%" (
    echo ====================================================================
    echo   Primera ejecucion detectada - Libreria Mariale ^(Escritorio^)
    echo   Compilando el proyecto automaticamente ^(solo ocurre una vez^)...
    echo   Asegurate de tener conexion a internet para descargar dependencias.
    echo ====================================================================
    echo.
    call "%~dp0mvnw.cmd" clean package -DskipTests
    if errorlevel 1 (
        echo.
        echo [Error] No se pudo compilar el proyecto. Revisa el mensaje anterior.
        pause
        exit /b 1
    )
)

:: 3. Abrir la ventana grafica sin consola negra
start "" "%JAVAW_BIN%" -Dsun.java2d.d3d=false -Dsun.java2d.noddraw=true -jar "%JAR_PATH%"
endlocal
