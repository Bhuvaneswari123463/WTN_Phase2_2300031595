#Requires -RunAsAdministrator
<#
.SYNOPSIS
    Safely recovers the local MySQL 9.1 root password using the official --init-file method.
    Preserves all existing databases and records, deletes the temporary init file immediately,
    restarts the MySQL91 Windows service, and optionally provisions all 7 LearnSphere databases.
#>
[CmdletBinding()]
param(
    [string]$ServiceName = 'MySQL91',
    [string]$MySqlBinDir = 'C:\Program Files\MySQL\MySQL Server 9.1\bin',
    [string]$DefaultsFile = 'C:\ProgramData\MySQL\MySQL Server 9.1\my.ini',
    [string]$MySqlHost = '127.0.0.1',
    [int]$MySqlPort = 3306,
    [switch]$UpdateEnv,
    [switch]$SkipProvision
)

$ErrorActionPreference = 'Stop'
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$root = (Resolve-Path (Join-Path $scriptDir '..\..')).Path
$envPath = Join-Path $root '.env'
$mysqldExe = Join-Path $MySqlBinDir 'mysqld.exe'
$mysqlExe = Join-Path $MySqlBinDir 'mysql.exe'
$mysqlAdminExe = Join-Path $MySqlBinDir 'mysqladmin.exe'

foreach ($exe in @($mysqldExe, $mysqlExe, $mysqlAdminExe)) {
    if (-not (Test-Path $exe)) { throw "Required MySQL binary not found: $exe" }
}
if (-not (Test-Path $DefaultsFile)) { throw "MySQL config file not found: $DefaultsFile" }

function ConvertFrom-SecurePlain([Security.SecureString]$sec) {
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
}

function Escape-MySqlLiteral([string]$val) {
    return $val.Replace('\', '\\').Replace("'", "''")
}

function Test-RootConnect([string]$pwd) {
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $env:MYSQL_PWD = $pwd
    try {
        $null = & $mysqlExe "-h$MySqlHost" "-P$MySqlPort" -u root -N -e "SELECT 1;" 2>$null
        return ($LASTEXITCODE -eq 0)
    } catch {
        return $false
    } finally {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        $ErrorActionPreference = $prevEap
    }
}

function Wait-Port([int]$port, [bool]$wantOpen, [int]$timeoutSec = 45) {
    $deadline = (Get-Date).AddSeconds($timeoutSec)
    while ((Get-Date) -lt $deadline) {
        $isOpen = $false
        foreach ($h in @('127.0.0.1', '::1')) {
            $fam = if ($h -eq '::1') { [System.Net.Sockets.AddressFamily]::InterNetworkV6 } else { [System.Net.Sockets.AddressFamily]::InterNetwork }
            $c = New-Object System.Net.Sockets.TcpClient($fam)
            try {
                $iar = $c.BeginConnect($h, $port, $null, $null)
                if ($iar.AsyncWaitHandle.WaitOne(500, $false)) {
                    $c.EndConnect($iar)
                    $isOpen = $true
                    break
                }
            } catch {} finally { $c.Close() }
        }
        if ($isOpen -eq $wantOpen) { return $true }
        Start-Sleep -Seconds 1
    }
    return $false
}

Write-Host "=== LearnSphere Safe MySQL 9.1 Root Recovery ===" -ForegroundColor Cyan
Write-Host "Service: $ServiceName | Config: $DefaultsFile | Port: $MySqlPort"
Write-Host "All existing databases and records will be preserved." -ForegroundColor Green
Write-Host ""

$sec1 = Read-Host "Enter a NEW local MySQL root password (hidden)" -AsSecureString
$sec2 = Read-Host "Confirm the NEW local MySQL root password (hidden)" -AsSecureString
$newPwd = ConvertFrom-SecurePlain $sec1
$confirmPwd = ConvertFrom-SecurePlain $sec2
if ([string]::IsNullOrEmpty($newPwd) -or $newPwd.Length -lt 8) {
    throw "Password must be at least 8 characters long."
}
if ($newPwd -cne $confirmPwd) {
    throw "Passwords do not match. Recovery cancelled (nothing was changed)."
}
$confirmPwd = $null

$initFile = Join-Path ([System.IO.Path]::GetDirectoryName($DefaultsFile)) ("mysql-init-" + [Guid]::NewGuid().ToString('N') + ".sql")
$tempErrLog = Join-Path ([System.IO.Path]::GetTempPath()) ("ls-mysqld-init-" + [Guid]::NewGuid().ToString('N') + ".err.log")
$tempProc = $null
$serviceStopped = $false

try {
    $escaped = Escape-MySqlLiteral $newPwd
    $initSql = @"
ALTER USER IF EXISTS 'root'@'localhost' IDENTIFIED BY '$escaped';
ALTER USER IF EXISTS 'root'@'127.0.0.1' IDENTIFIED BY '$escaped';
ALTER USER IF EXISTS 'root'@'%' IDENTIFIED BY '$escaped';
FLUSH PRIVILEGES;
"@
    [System.IO.File]::WriteAllText($initFile, $initSql, [System.Text.UTF8Encoding]::new($false))
    $initSql = $null

    # Ensure MySQL service account (NT AUTHORITY\NetworkService) and Administrators can read the temp file.
    $null = & icacls.exe $initFile /inheritance:r /grant:r 'SYSTEM:(R,W)' 'Administrators:(R,W)' 'NT AUTHORITY\NetworkService:(R)' 2>$null

    Write-Host "[1/5] Stopping Windows service $ServiceName..." -ForegroundColor Cyan
    Stop-Service -Name $ServiceName -Force
    (Get-Service -Name $ServiceName).WaitForStatus('Stopped', [TimeSpan]::FromSeconds(45))
    $serviceStopped = $true
    $null = Wait-Port -port $MySqlPort -wantOpen $false -timeoutSec 30

    Write-Host "[2/5] Starting temporary mysqld with --init-file to apply new root password..." -ForegroundColor Cyan
    $tempProc = Start-Process -FilePath $mysqldExe `
        -ArgumentList "--defaults-file=`"$DefaultsFile`"", "--init-file=`"$initFile`"", "--console" `
        -RedirectStandardError $tempErrLog `
        -PassThru -WindowStyle Hidden

    $deadline = (Get-Date).AddSeconds(45)
    $portUp = $false
    while ((Get-Date) -lt $deadline) {
        if ($tempProc.HasExited) {
            $errTail = if (Test-Path $tempErrLog) { (Get-Content $tempErrLog -Tail 20) -join "`n" } else { '' }
            throw "Temporary mysqld exited early (code $($tempProc.ExitCode)).`n$errTail"
        }
        if (Wait-Port -port $MySqlPort -wantOpen $true -timeoutSec 1) {
            $portUp = $true
            break
        }
    }
    if (-not $portUp) {
        $errTail = if (Test-Path $tempErrLog) { (Get-Content $tempErrLog -Tail 20) -join "`n" } else { '' }
        throw "Temporary mysqld did not start listening on port $MySqlPort.`n$errTail"
    }

    Start-Sleep -Seconds 2
    if (-not (Test-RootConnect $newPwd)) {
        throw "Failed to authenticate with the new root password against temporary mysqld."
    }

    Write-Host "[3/5] Shutting down temporary mysqld cleanly..." -ForegroundColor Cyan
    $env:MYSQL_PWD = $newPwd
    try {
        & $mysqlAdminExe "-h$MySqlHost" "-P$MySqlPort" -u root shutdown
    } finally {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    }
    if (-not $tempProc.WaitForExit(30000)) {
        Stop-Process -Id $tempProc.Id -Force -ErrorAction SilentlyContinue
    }
    $tempProc = $null
    $null = Wait-Port -port $MySqlPort -wantOpen $false -timeoutSec 30

    Write-Host "[4/5] Deleting temporary init file and restarting $ServiceName..." -ForegroundColor Cyan
    if (Test-Path $initFile) { Remove-Item -Path $initFile -Force }
    Start-Service -Name $ServiceName
    (Get-Service -Name $ServiceName).WaitForStatus('Running', [TimeSpan]::FromSeconds(45))
    $serviceStopped = $false
    if (-not (Wait-Port -port $MySqlPort -wantOpen $true -timeoutSec 45)) {
        throw "$ServiceName restarted but port $MySqlPort is not open."
    }

    if (-not (Test-RootConnect $newPwd)) {
        throw "Could not verify root login after restarting $ServiceName."
    }
    Write-Host "[OK] Local MySQL root password recovered and verified!" -ForegroundColor Green

    if ($UpdateEnv -and (Test-Path $envPath)) {
        $lines = Get-Content $envPath
        $updated = $false
        $out = foreach ($line in $lines) {
            if ($line -match '^MYSQL_ROOT_PASSWORD=') {
                $updated = $true
                "MYSQL_ROOT_PASSWORD=$newPwd"
            } else {
                $line
            }
        }
        if (-not $updated) { $out += "MYSQL_ROOT_PASSWORD=$newPwd" }
        [System.IO.File]::WriteAllLines($envPath, $out, [System.Text.UTF8Encoding]::new($false))
        Write-Host "[OK] Updated MYSQL_ROOT_PASSWORD in learnsphere-lms\.env (value not printed)." -ForegroundColor Green
    }

    if (-not $SkipProvision) {
        Write-Host "[5/5] Provisioning all 7 isolated LearnSphere databases and restricted users..." -ForegroundColor Cyan
        $env:LS_MYSQL_ROOT_PWD_TEMP = $newPwd
        try {
            & (Join-Path $scriptDir 'init-local-mysql.ps1')
        } finally {
            Remove-Item Env:LS_MYSQL_ROOT_PWD_TEMP -ErrorAction SilentlyContinue
        }
    }
} finally {
    if ($tempProc -and -not $tempProc.HasExited) {
        try {
            $env:MYSQL_PWD = $newPwd
            & $mysqlAdminExe "-h$MySqlHost" "-P$MySqlPort" -u root shutdown 2>$null
            $null = $tempProc.WaitForExit(15000)
        } catch {} finally {
            Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        }
    }
    if (Test-Path $initFile) {
        Remove-Item -Path $initFile -Force -ErrorAction SilentlyContinue
    }
    if (Test-Path $tempErrLog) {
        Remove-Item -Path $tempErrLog -Force -ErrorAction SilentlyContinue
    }
    if ($serviceStopped) {
        try { Start-Service -Name $ServiceName -ErrorAction SilentlyContinue } catch {}
    }
    $newPwd = $null
}

Write-Host ""
Write-Host "Done! Next run from the repo root (normal non-admin PowerShell):" -ForegroundColor Cyan
Write-Host "  .\start-local.ps1"
Write-Host "  .\health-check.ps1"
