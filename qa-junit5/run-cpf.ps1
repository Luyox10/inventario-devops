# ============================================================
# run-cpf.ps1 - Levanta el stack (MariaDB + backend + frontend)
# si no esta corriendo y ejecuta el caso de prueba CPF indicado.
#
# Uso (desde la raiz del repo):
#   powershell -ExecutionPolicy Bypass -File qa-junit5\run-cpf.ps1 -Caso 01
#   powershell -ExecutionPolicy Bypass -File qa-junit5\run-cpf.ps1 -Caso all
#   powershell -ExecutionPolicy Bypass -File qa-junit5\run-cpf.ps1 -Caso flujo
# ============================================================
param(
    [Parameter(Mandatory=$true)]
    [ValidateSet('01','02','03','04','05','06','07','08','all','flujo')]
    [string]$Caso
)

$ErrorActionPreference = 'Continue'
$root  = Split-Path -Parent $PSScriptRoot          # raiz del repo
$qaDir = $PSScriptRoot                              # qa-junit5

$mariadbBin  = "$env:USERPROFILE\tools\mariadb-11.4.9-winx64\bin"
$mariadbData = "$env:USERPROFILE\tools\mariadb-data"
$mvn         = "$env:USERPROFILE\tools\apache-maven-3.9.16\bin\mvn.cmd"

$casos = @{
    '01' = 'Cpf01InicioSesionTest'
    '02' = 'Cpf02SeleccionProductoActivoTest'
    '03' = 'Cpf03CalculoTotalUnProductoTest'
    '04' = 'Cpf04DescuentoTrasConfirmarTest'
    '05' = 'Cpf05PersistenciaCarritoTest'
    '06' = 'Cpf06ConfirmarPagoVentaTest'
    '07' = 'Cpf07CarritoVacioTest'
    '08' = 'Cpf08CantidadSuperiorStockTest'
    'flujo' = 'CpfFlujoCompletoTest'
}

function Test-Puerto($puerto) {
    return [bool](Get-NetTCPConnection -LocalPort $puerto -State Listen -ErrorAction SilentlyContinue)
}

function Esperar-Puerto($puerto, $nombre, $segundos = 90) {
    $limite = (Get-Date).AddSeconds($segundos)
    while ((Get-Date) -lt $limite) {
        if (Test-Puerto $puerto) { Write-Host ">> $nombre OK en puerto $puerto"; return $true }
        Start-Sleep -Seconds 2
    }
    Write-Host ">> ERROR: $nombre no respondio en el puerto $puerto" -ForegroundColor Red
    return $false
}

function Iniciar-Proceso($nombre, $directorio, $comando) {
    Write-Host ">> Iniciando $nombre ..."
    Start-Process -FilePath "powershell.exe" -WindowStyle Hidden `
        -ArgumentList '-NoProfile','-Command', "Set-Location '$directorio'; $comando"
}

# ---------- 1. MariaDB ----------
if (Test-Puerto 3306) {
    Write-Host ">> MariaDB ya esta corriendo (3306)"
} else {
    Write-Host ">> Iniciando MariaDB ..."
    Start-Process -FilePath "$mariadbBin\mysqld.exe" -WindowStyle Hidden `
        -ArgumentList "--datadir=$mariadbData", "--port=3306"
    if (-not (Esperar-Puerto 3306 "MariaDB" 60)) { exit 1 }
}

# ---------- 2. Backend ----------
if (Test-Puerto 3001) {
    Write-Host ">> Backend ya esta corriendo (3001)"
} else {
    if (-not (Test-Path "$root\backend\.env")) {
        Write-Host ">> ERROR: falta backend\.env" -ForegroundColor Red; exit 1
    }
    Iniciar-Proceso "backend" "$root\backend" "npm run dev"
    if (-not (Esperar-Puerto 3001 "Backend" 90)) { exit 1 }
}

# ---------- 3. Frontend ----------
if (Test-Puerto 5173) {
    Write-Host ">> Frontend ya esta corriendo (5173)"
} else {
    Iniciar-Proceso "frontend" "$root\frontend" "npm run dev"
    if (-not (Esperar-Puerto 5173 "Frontend" 90)) { exit 1 }
}

# ---------- 4. Test(s) ----------
Set-Location $qaDir
if ($Caso -eq 'all') {
    Write-Host ""
    Write-Host ">> Ejecutando TODA la suite CPF-01..CPF-08 (navegador visible) ..." -ForegroundColor Cyan
    & $mvn test "-Dui.slow.ms=1200"
} else {
    $clase = $casos[$Caso]
    Write-Host ""
    Write-Host ">> Ejecutando CPF-$Caso -> $clase (navegador visible, ui.slow.ms=1200) ..." -ForegroundColor Cyan
    & $mvn test "-Dtest=$clase" "-Dui.slow.ms=1200"
}
exit $LASTEXITCODE
