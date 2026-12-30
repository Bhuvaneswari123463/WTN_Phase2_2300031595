#Requires -RunAsAdministrator
<#
.SYNOPSIS
    Configures a completely independent second MySQL 9.1 Windows instance named MySQLLearnSphere
    on TCP port 3307, reusing existing MySQL Server 9.1 binaries WITHOUT touching MySQL91 (port 3306).
#>
[CmdletBinding()]
param(
    [string]$ServiceName = 'MySQLLearnSphere',
    [string]$MySqlBinDir = 'C:\Program Files\MySQL\MySQL Server 9.1\bin',
    [string]$InstanceRoot = 'C:\ProgramData\MySQL\MySQLLearnSphere',
    [int]$Port = 3307,
    [int]$XPort = 33061,
    [switch]$SkipProvision
)

$ErrorActionPreference = 'Stop'
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$mysqldExe = Join-Path $MySqlBinDir 'mysqld.exe'
$mysqlExe = Join-Path $MySqlBinDir 'mysql.exe'
$baseDir = (Split-Path -Parent $MySqlBinDir)
$dataDir = Join-Path $InstanceRoot 'Data'
$logDir = Join-Path $InstanceRoot 'Logs'
$iniPath = Join-Path $InstanceRoot 'my.ini'
$errLog = Join-Path $logDir 'mysql-error.log'
$pidFile = Join-Path $logDir 'mysqld.pid'

if (-not (Test-Path $mysqldExe)) { throw "mysqld.exe not found at $mysqldExe" }
if (-not (Test-Path $mysqlExe))  { throw "mysql.exe not found at $mysqlExe" }

# Safety guard: never allow targeting MySQL91 or its data directory or port 3306.
if ($ServiceName -ieq 'MySQL91') { throw "Refusing to target existing MySQL91 service." }
if ($Port -eq 3306) { throw "Refusing to use port 3306 (reserved by existing MySQL91)." }
if ($InstanceRoot -match 'MySQL Server 9\.1') { throw "Refusing to target existing MySQL91 directory." }

function ConvertFrom-SecurePlain([Security.SecureString]$sec) {
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
}

function Escape-MySqlLiteral([string]$val) {
    return $val.Replace('\', '\\').Replace("'", "''")
}

function Test-PortOpen([int]$targetPort) {
    foreach ($h in @('127.0.0.1', '::1')) {
        $fam = if ($h -eq '::1') { [System.Net.Sockets.AddressFamily]::InterNetworkV6 } else { [System.Net.Sockets.AddressFamily]::InterNetwork }
        $c = New-Object System.Net.Sockets.TcpClient($fam)
        try {
            $iar = $c.BeginConnect($h, $targetPort, $null, $null)
            if ($iar.AsyncWaitHandle.WaitOne(500, $false)) {
                $c.EndConnect($iar)
                return $true
            }
        } catch {} finally { $c.Close() }
    }
    return $false
}

function Wait-PortOpen([int]$targetPort, [int]$timeoutSec = 45) {
    $deadline = (Get-Date).AddSeconds($timeoutSec)
    while ((Get-Date) -lt $deadline) {
        if (Test-PortOpen $targetPort) { return $true }
        Start-Sleep -Seconds 1
    }
    return $false
}

function Test-MySqlRoot([string]$targetHost, [int]$targetPort, [string]$pwd) {
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    if ($null -ne $pwd -and $pwd -ne '') { $env:MYSQL_PWD = $pwd } else { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
    try {
        $null = & $mysqlExe "-h$targetHost" "-P$targetPort" -u root -N -e "SELECT 1;" 2>$null
        return ($LASTEXITCODE -eq 0)
    } catch {
        return $false
    } finally {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        $ErrorActionPreference = $prevEap
    }
}

Write-Host "=== LearnSphere Independent MySQL 9.1 Setup ===" -ForegroundColor Cyan
Write-Host "Service:   $ServiceName"
Write-Host "Port:      $Port (X Protocol: $XPort, localhost-only 127.0.0.1)"
Write-Host "Directory: $InstanceRoot"
Write-Host "MySQL91 (port 3306) will NOT be stopped, modified, or accessed." -ForegroundColor Green
Write-Host ""

$existingSvc = Get-Service -Name $ServiceName -ErrorAction SilentlyContinue
if (-not $existingSvc) {
    if (Test-PortOpen $Port) {
        throw "Port $Port is already in use by another process. Re-run with -Port <unusedPort>."
    }
    if (Test-PortOpen $XPort) {
        throw "X Protocol port $XPort is already in use. Re-run with -XPort <unusedPort>."
    }

    Write-Host "Choose a NEW root password for $ServiceName (port $Port)." -ForegroundColor Yellow
    $sec1 = Read-Host "Enter NEW root password (hidden, min 8 chars)" -AsSecureString
    $sec2 = Read-Host "Confirm NEW root password (hidden)" -AsSecureString
    $newPwd = ConvertFrom-SecurePlain $sec1
    $confirmPwd = ConvertFrom-SecurePlain $sec2
    if ([string]::IsNullOrEmpty($newPwd) -or $newPwd.Length -lt 8) {
        throw "Password must be at least 8 characters long."
    }
    if ($newPwd -cne $confirmPwd) {
        throw "Passwords do not match. Setup cancelled."
    }
    $confirmPwd = $null

    New-Item -ItemType Directory -Force -Path $InstanceRoot, $dataDir, $logDir | Out-Null
    $existingData = Get-ChildItem -Path $dataDir -Force -ErrorAction SilentlyContinue
    if ($existingData) {
        throw "Refusing to initialize non-empty data directory: $dataDir"
    }

    $baseDirFwd = $baseDir.Replace('\', '/')
    $dataDirFwd = $dataDir.Replace('\', '/')
    $errLogFwd = $errLog.Replace('\', '/')
    $pidFileFwd = $pidFile.Replace('\', '/')

    $iniContent = @"
[mysqld]
port=$Port
bind-address=127.0.0.1
mysqlx_port=$XPort
mysqlx_bind_address=127.0.0.1
basedir="$baseDirFwd"
datadir="$dataDirFwd"
log-error="$errLogFwd"
pid-file="$pidFileFwd"
character-set-server=utf8mb4
collation-server=utf8mb4_unicode_ci
default-storage-engine=INNODB
sql_mode="STRICT_TRANS_TABLES,NO_ENGINE_SUBSTITUTION"
max_connections=151
innodb_buffer_pool_size=256M
local_infile=0
skip-name-resolve=OFF

[client]
port=$Port
host=127.0.0.1
"@
    [System.IO.File]::WriteAllText($iniPath, $iniContent, [System.Text.UTF8Encoding]::new($false))
    Write-Host "[1/5] Created config: $iniPath" -ForegroundColor Green

    # Lock down ACLs so NetworkService, SYSTEM, and Administrators have full access to the new instance directory.
    $null = & icacls.exe $InstanceRoot /inheritance:r /grant:r 'SYSTEM:(OI)(CI)F' 'Administrators:(OI)(CI)F' 'NT AUTHORITY\NetworkService:(OI)(CI)F' 2>$null

    Write-Host "[2/5] Initializing NEW empty data directory ($dataDir)..." -ForegroundColor Cyan
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    & $mysqldExe "--defaults-file=$iniPath" --initialize-insecure --console
    $initExit = $LASTEXITCODE
    $ErrorActionPreference = $prevEap
    if ($initExit -ne 0) {
        if (Test-Path $errLog) { Get-Content $errLog -Tail 25 }
        throw "mysqld --initialize-insecure failed (exit $initExit)."
    }

    # Ensure newly initialized files inherit full permissions for NetworkService.
    $null = & icacls.exe $dataDir /grant 'NT AUTHORITY\NetworkService:(OI)(CI)F' /T /C 2>$null

    Write-Host "[3/5] Registering Windows service '$ServiceName' (Automatic, NetworkService)..." -ForegroundColor Cyan
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    & $mysqldExe --install $ServiceName "--defaults-file=$iniPath"
    $installExit = $LASTEXITCODE
    $ErrorActionPreference = $prevEap
    if ($installExit -ne 0) { throw "Failed to register Windows service $ServiceName (exit $installExit)." }

    $null = & sc.exe config $ServiceName start= auto obj= "NT AUTHORITY\NetworkService"
    if ($LASTEXITCODE -ne 0) {
        Write-Warning "sc.exe config returned $LASTEXITCODE; verifying service configuration."
    }

    Write-Host "[4/5] Starting $ServiceName and setting root password..." -ForegroundColor Cyan
    Start-Service -Name $ServiceName
    (Get-Service -Name $ServiceName).WaitForStatus('Running', [TimeSpan]::FromSeconds(45))
    if (-not (Wait-PortOpen $Port 45)) {
        if (Test-Path $errLog) { Get-Content $errLog -Tail 25 }
        throw "$ServiceName started but port $Port is not listening."
    }

    Start-Sleep -Seconds 2
    $escaped = Escape-MySqlLiteral $newPwd
    $secureSql = @"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$escaped';
CREATE USER IF NOT EXISTS 'root'@'127.0.0.1' IDENTIFIED BY '$escaped';
ALTER USER 'root'@'127.0.0.1' IDENTIFIED BY '$escaped';
GRANT ALL PRIVILEGES ON *.* TO 'root'@'127.0.0.1' WITH GRANT OPTION;
FLUSH PRIVILEGES;
"@
    $secureSql | & $mysqlExe "-h127.0.0.1" "-P$Port" -u root --connect-expired-password 2>$null
    $secExit = $LASTEXITCODE
    $secureSql = $null
    if ($secExit -ne 0) {
        # Fallback if --initialize-insecure restricted initial login to 'localhost'
        $secureSql = @"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$escaped';
CREATE USER IF NOT EXISTS 'root'@'127.0.0.1' IDENTIFIED BY '$escaped';
ALTER USER 'root'@'127.0.0.1' IDENTIFIED BY '$escaped';
GRANT ALL PRIVILEGES ON *.* TO 'root'@'127.0.0.1' WITH GRANT OPTION;
FLUSH PRIVILEGES;
"@
        $secureSql | & $mysqlExe "-hlocalhost" "-P$Port" -u root --connect-expired-password
        if ($LASTEXITCODE -ne 0) { throw "Failed to set root password on $ServiceName." }
        $secureSql = $null
    }

    if (-not (Test-MySqlRoot '127.0.0.1' $Port $newPwd)) {
        throw "Root password verification failed on 127.0.0.1:$Port."
    }
    Write-Host "[OK] $ServiceName is Running on 127.0.0.1:$Port with new root password verified!" -ForegroundColor Green
} else {
    Write-Host "[INFO] Windows service '$ServiceName' already exists (status: $($existingSvc.Status))." -ForegroundColor Yellow
    if ($existingSvc.Status -ne 'Running') {
        Start-Service -Name $ServiceName
        (Get-Service -Name $ServiceName).WaitForStatus('Running', [TimeSpan]::FromSeconds(45))
    }
    if (-not (Wait-PortOpen $Port 45)) {
        throw "$ServiceName is Running but port $Port is not listening."
    }
    $sec1 = Read-Host "Enter root password for $ServiceName (port $Port, hidden)" -AsSecureString
    $newPwd = ConvertFrom-SecurePlain $sec1
    if (-not (Test-MySqlRoot '127.0.0.1' $Port $newPwd)) {
        throw "Unable to authenticate as root on 127.0.0.1:$Port."
    }
    Write-Host "[OK] Verified existing $ServiceName on 127.0.0.1:$Port." -ForegroundColor Green
}

# Verify original MySQL91 was untouched.
$orig = Get-Service -Name 'MySQL91' -ErrorAction SilentlyContinue
if ($orig) {
    Write-Host "[CHECK] Original MySQL91 status: $($orig.Status) (untouched on port 3306)" -ForegroundColor Green
}

if (-not $SkipProvision) {
    Write-Host "[5/5] Provisioning all 7 isolated LearnSphere databases on 127.0.0.1:$Port..." -ForegroundColor Cyan
    $env:LS_MYSQL_ROOT_PWD_TEMP = $newPwd
    try {
        & (Join-Path $scriptDir 'init-local-mysql.ps1') -MySqlHost '127.0.0.1' -MySqlPort $Port
    } finally {
        Remove-Item Env:LS_MYSQL_ROOT_PWD_TEMP -ErrorAction SilentlyContinue
    }
}

$newPwd = $null
Write-Host ""
Write-Host "Setup complete! Both MySQL instances coexist independently." -ForegroundColor Cyan
Write-Host "  - Existing MySQL91:      port 3306 (untouched)"
Write-Host "  - New MySQLLearnSphere:  port $Port (127.0.0.1, Automatic)"
Write-Host "Next, in normal PowerShell run: .\start-local.ps1"
