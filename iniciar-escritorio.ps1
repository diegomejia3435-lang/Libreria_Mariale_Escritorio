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
} elseif (Test-Path "$env:USERPROFILE\.jdks\ms-21.0.11\bin\javaw.exe") {
    $javaExe = "$env:USERPROFILE\.jdks\ms-21.0.11\bin\javaw.exe"
}

if (-not $javaExe) {
    Write-Host "Error: No se encontró Java 21 (javaw.exe). Instala JDK 21 y configura JAVA_HOME o PATH." -ForegroundColor Red
    exit 1
}

$jarPath = Join-Path $PSScriptRoot "target\libreria-mariale-desktop-1.0.0.jar"
if (-not (Test-Path $jarPath)) {
    Write-Host "No se encontró el JAR compilado. Ejecuta primero: mvn clean package -DskipTests" -ForegroundColor Yellow
    exit 1
}

Write-Host "Abriendo Librería Mariale (Escritorio Java + Spring Boot + MySQL 8)..." -ForegroundColor Cyan
Start-Process -FilePath $javaExe -ArgumentList "-Dsun.java2d.d3d=false", "-Dsun.java2d.noddraw=true", "-jar", $jarPath
