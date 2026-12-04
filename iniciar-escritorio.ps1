# Inicia la aplicación de escritorio nativa de Librería Mariale conectada a MySQL 8
param(
    [string]$DbUser = "root",
    [string]$DbPassword = "1234",
    [string]$DbHost = "localhost",
    [string]$DbPort = "3306",
    [string]$DbName = "libreria_mariale"
)

$env:DB_USERNAME = $DbUser
$env:DB_PASSWORD = $DbPassword
$env:DB_HOST = $DbHost
$env:DB_PORT = $DbPort
$env:DB_NAME = $DbName

$javaExe = $null
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\javaw.exe")) {
    $javaExe = "$env:JAVA_HOME\bin\javaw.exe"
} elseif (Get-Command javaw.exe -ErrorAction SilentlyContinue) {
    $javaExe = (Get-Command javaw.exe).Source
    $env:JAVA_HOME = Split-Path (Split-Path $javaExe -Parent) -Parent
} elseif (Test-Path "$env:USERPROFILE\.jdks\ms-21.0.11\bin\javaw.exe") {
    $env:JAVA_HOME = "$env:USERPROFILE\.jdks\ms-21.0.11"
    $javaExe = "$env:JAVA_HOME\bin\javaw.exe"
}

if (-not $javaExe) {
    Write-Host "Error: No se encontró Java 21 (javaw.exe). Instala JDK 21 y configura JAVA_HOME o PATH." -ForegroundColor Red
    exit 1
}
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

$jarPath = Join-Path $PSScriptRoot "target\libreria-mariale-desktop-1.0.0.jar"
if (-not (Test-Path $jarPath)) {
    Write-Host "Primera ejecución detectada: compilando con Maven Wrapper (mvnw.cmd)..." -ForegroundColor Yellow
    Push-Location $PSScriptRoot
    & ".\mvnw.cmd" clean package -DskipTests
    $exitCode = $LASTEXITCODE
    Pop-Location
    if ($exitCode -ne 0) {
        Write-Host "Error al compilar el proyecto." -ForegroundColor Red
        exit 1
    }
}

Write-Host "Abriendo Librería Mariale (Escritorio Java + Spring Boot + MySQL 8)..." -ForegroundColor Cyan
Start-Process -FilePath $javaExe -ArgumentList "-Dsun.java2d.d3d=false", "-Dsun.java2d.noddraw=true", "-jar", $jarPath
