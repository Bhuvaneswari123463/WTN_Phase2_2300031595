[CmdletBinding()]
param(
    [switch]$Build
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$backend = Join-Path $root 'backend'
$frontend = Join-Path $root 'frontend'
$envPath = Join-Path $root '.env'
$localBin = Join-Path $root '.local\bin'
$minioData = Join-Path $root '.local\minio-data'
$logDir = Join-Path $root '.local\logs'
$pidDir = Join-Path $root '.local\pids'

New-Item -ItemType Directory -Force -Path $minioData, $logDir, $pidDir | Out-Null

if (-not (Test-Path $envPath)) {
    throw "Missing $envPath. Copy .env.example to .env and configure strong secrets before starting."
}

# Load .env into current process environment without printing secret values.
foreach ($line in Get-Content $envPath) {
    $trimmed = $line.Trim()
    if (-not $trimmed -or $trimmed.StartsWith('#')) { continue }
    if ($trimmed -match '^([A-Z0-9_]+)=(.*)$') {
        [System.Environment]::SetEnvironmentVariable($matches[1], $matches[2], 'Process')
    }
}

$mysqlServiceName = if ($env:MYSQL_SERVICE_NAME) { $env:MYSQL_SERVICE_NAME } else { 'MySQLLearnSphere' }
$mysqlPort = if ($env:MYSQL_PORT) { [int]$env:MYSQL_PORT } else { 3307 }
$authPort = if ($env:AUTH_SERVICE_PORT) { [int]$env:AUTH_SERVICE_PORT } else { 8081 }
$userPort = if ($env:USER_SERVICE_PORT) { [int]$env:USER_SERVICE_PORT } else { 8082 }
$coursePort = if ($env:COURSE_SERVICE_PORT) { [int]$env:COURSE_SERVICE_PORT } else { 8083 }
$enrollmentPort = if ($env:ENROLLMENT_SERVICE_PORT) { [int]$env:ENROLLMENT_SERVICE_PORT } else { 8084 }
$contentPort = if ($env:CONTENT_SERVICE_PORT) { [int]$env:CONTENT_SERVICE_PORT } else { 8085 }
$assessmentPort = if ($env:ASSESSMENT_SERVICE_PORT) { [int]$env:ASSESSMENT_SERVICE_PORT } else { 8086 }
$certificatePort = if ($env:CERTIFICATE_SERVICE_PORT) { [int]$env:CERTIFICATE_SERVICE_PORT } else { 8087 }
$gwPort = if ($env:API_GATEWAY_PORT) { [int]$env:API_GATEWAY_PORT } else { 8080 }
$eurekaPort = if ($env:EUREKA_SERVER_PORT) { [int]$env:EUREKA_SERVER_PORT } else { 8761 }
$minioPort = if ($env:MINIO_API_PORT) { [int]$env:MINIO_API_PORT } else { 9000 }
$minioConsolePort = if ($env:MINIO_CONSOLE_PORT) { [int]$env:MINIO_CONSOLE_PORT } else { 9001 }
$mailPort = if ($env:MAIL_PORT) { [int]$env:MAIL_PORT } else { 1025 }
$mailUiPort = if ($env:MAILPIT_UI_PORT) { [int]$env:MAILPIT_UI_PORT } else { 8025 }
$frontendPort = if ($env:FRONTEND_PORT) { [int]$env:FRONTEND_PORT } else { 5173 }

function Test-TcpPort([string]$targetHost, [int]$port) {
    $hosts = if ($targetHost -eq '127.0.0.1') { @('127.0.0.1', '::1') } else { @($targetHost) }
    foreach ($h in $hosts) {
        $family = if ($h -eq '::1') { [System.Net.Sockets.AddressFamily]::InterNetworkV6 } else { [System.Net.Sockets.AddressFamily]::InterNetwork }
        $client = New-Object System.Net.Sockets.TcpClient($family)
        try {
            $iar = $client.BeginConnect($h, $port, $null, $null)
            if ($iar.AsyncWaitHandle.WaitOne(1000, $false)) {
                $client.EndConnect($iar)
                return $true
            }
        } catch {
        } finally {
            $client.Close()
        }
    }
    return $false
}

function Get-LogFailureHint([string]$name, [string]$outLog, [string]$errLog) {
    $combined = ''
    foreach ($logFile in @($errLog, $outLog)) {
        if ($logFile -and (Test-Path $logFile)) {
            $tail = Get-Content -Path $logFile -Tail 40 -ErrorAction SilentlyContinue
            if ($tail) { $combined += "`n" + ($tail -join "`n") }
        }
    }
    if ($combined -match 'Access denied for user') {
        return "MySQL authentication failed for $name. Run .\learnsphere-lms\infrastructure\mysql\init-local-mysql.ps1 -MySqlPort $mysqlPort to provision isolated DB users matching .env."
    }
    if ($combined -match 'Unknown database') {
        return "Required MySQL database does not exist for $name. Run .\learnsphere-lms\infrastructure\mysql\init-local-mysql.ps1 -MySqlPort $mysqlPort."
    }
    if ($combined -match 'Communications link failure|Connection refused') {
        return "$name could not connect to a dependency (MySQL/MinIO/Eureka). Verify dependent services are UP with .\health-check.ps1."
    }
    if ($combined -match 'Port \d+ was already in use|Address already in use|Web server failed to start') {
        return "Port conflict detected for $name. Update its port in learnsphere-lms\.env (do not kill unrelated system processes)."
    }
    if ($combined -match 'Flyway|Validate failed|Schema-validation') {
        return "Flyway migration or Hibernate schema validation failed for $name. Inspect $outLog and $errLog."
    }
    if ($combined -match 'Could not resolve placeholder|required a bean|IllegalArgumentException') {
        return "Configuration error detected in $name. Verify required environment variables in learnsphere-lms\.env."
    }
    return "Inspect $outLog and $errLog for the full stack trace."
}

function Show-LogTail([string]$label, [string]$path) {
    if ($path -and (Test-Path $path)) {
        $lines = Get-Content -Path $path -Tail 15 -ErrorAction SilentlyContinue
        if ($lines) {
            Write-Host "--- Tail of $label ($path) ---" -ForegroundColor Yellow
            $lines | ForEach-Object { Write-Host "  $_" }
        }
    }
}

function Wait-Http200(
    [string]$name,
    [string]$url,
    [int]$timeoutSec = 90,
    [System.Diagnostics.Process]$Process = $null,
    [string]$OutLog = $null,
    [string]$ErrLog = $null
) {
    $deadline = (Get-Date).AddSeconds($timeoutSec)
    while ((Get-Date) -lt $deadline) {
        if ($Process -and $Process.HasExited) {
            $hint = Get-LogFailureHint $name $OutLog $ErrLog
            Write-Host "[FAIL] $name exited prematurely (exit code $($Process.ExitCode))" -ForegroundColor Red
            Show-LogTail "$name stdout" $OutLog
            Show-LogTail "$name stderr" $ErrLog
            throw "$name failed to start (exit code $($Process.ExitCode)). $hint"
        }
        try {
            $r = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3
            if ($r.StatusCode -eq 200) {
                Write-Host "[UP] $name -> $url" -ForegroundColor Green
                return
            }
        } catch {}
        Start-Sleep -Seconds 2
    }
    $hint = Get-LogFailureHint $name $OutLog $ErrLog
    Show-LogTail "$name stdout" $OutLog
    Show-LogTail "$name stderr" $ErrLog
    throw "Timed out waiting for $name at $url after ${timeoutSec}s. $hint"
}

function Resolve-MySqlExe() {
    $defaultPath = 'C:\Program Files\MySQL\MySQL Server 9.1\bin\mysql.exe'
    if (Test-Path $defaultPath) { return $defaultPath }
    $cmd = Get-Command mysql -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    return $null
}

function Test-ServiceDbReady([string]$mysqlExe, [string]$dbHost, [int]$dbPort, [string]$dbName, [string]$dbUser, [string]$dbPass) {
    if (-not $dbName -or -not $dbUser -or -not $dbPass) { return $false }
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $env:MYSQL_PWD = $dbPass
    try {
        $null = & $mysqlExe "-h$dbHost" "-P$dbPort" "-u$dbUser" "-D$dbName" -N -e "SELECT 1;" 2>$null
        return ($LASTEXITCODE -eq 0)
    } catch {
        return $false
    } finally {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        $ErrorActionPreference = $prevEap
    }
}

function Resolve-Tool([string]$exeName) {
    $local = Join-Path $localBin $exeName
    if (Test-Path $local) { return $local }
    $cmd = Get-Command $exeName -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    return $null
}

function Save-Pid([string]$name, [int]$procId) {
    Set-Content -Path (Join-Path $pidDir "$name.pid") -Value $procId
}

# 1. Verify dedicated MySQL 9.1 instance on 127.0.0.1:3307 is reachable (never touch MySQL91 on 3306)
$mysqlSvc = Get-Service -Name $mysqlServiceName -ErrorAction SilentlyContinue
if ($mysqlSvc -and $mysqlSvc.Status -ne 'Running') {
    Write-Host "Starting Windows service $mysqlServiceName..." -ForegroundColor Yellow
    try {
        Start-Service $mysqlSvc.Name
    } catch {
        throw "Could not start $mysqlServiceName (may require Administrator PowerShell): $($_.Exception.Message)"
    }
}
if (-not (Test-TcpPort '127.0.0.1' $mysqlPort)) {
    $userMySqlIni = Join-Path $env:LOCALAPPDATA 'LearnSphere\MySQL\my.ini'
    $mysqldExe = 'C:\Program Files\MySQL\MySQL Server 9.1\bin\mysqld.exe'
    if ((Test-Path $userMySqlIni) -and (Test-Path $mysqldExe)) {
        Write-Host "Starting user-space LearnSphere MySQL 9.1 instance on 127.0.0.1:$mysqlPort..." -ForegroundColor Cyan
        $p = Start-Process -FilePath $mysqldExe `
            -ArgumentList "--defaults-file=`"$userMySqlIni`"" `
            -RedirectStandardOutput (Join-Path $logDir 'mysql-learnsphere.out.log') `
            -RedirectStandardError (Join-Path $logDir 'mysql-learnsphere.err.log') `
            -PassThru -WindowStyle Hidden
        Save-Pid 'mysql-learnsphere' $p.Id
        $dl = (Get-Date).AddSeconds(45)
        while ((Get-Date) -lt $dl -and -not (Test-TcpPort '127.0.0.1' $mysqlPort)) {
            if ($p.HasExited) { throw "LearnSphere mysqld exited early (code $($p.ExitCode)). Check $logDir\mysql-learnsphere.err.log" }
            Start-Sleep -Seconds 1
        }
    }
}
if (-not (Test-TcpPort '127.0.0.1' $mysqlPort)) {
    throw "$mysqlServiceName is not listening on 127.0.0.1:$mysqlPort. Run .\learnsphere-lms\infrastructure\mysql\setup-mysql-learnsphere.ps1 in Administrator PowerShell (leaves MySQL91 on 3306 untouched)."
}
Write-Host "[UP] $mysqlServiceName -> 127.0.0.1:$mysqlPort" -ForegroundColor Green

# 2. Start native MinIO if not already listening
if (-not (Test-TcpPort '127.0.0.1' $minioPort)) {
    if (-not $env:MINIO_ROOT_USER -or -not $env:MINIO_ROOT_PASSWORD -or $env:MINIO_ROOT_USER -eq 'minioadmin' -or $env:MINIO_ROOT_PASSWORD -eq 'minioadmin') {
        throw "MINIO_ROOT_USER and MINIO_ROOT_PASSWORD must be configured with non-default values in .env."
    }
    $minioExe = Resolve-Tool 'minio.exe'
    if (-not $minioExe) { throw "minio.exe not found in $localBin or PATH." }
    $p = Start-Process -FilePath $minioExe `
        -ArgumentList 'server', "`"$minioData`"", '--address', ":$minioPort", '--console-address', ":$minioConsolePort" `
        -RedirectStandardOutput (Join-Path $logDir 'minio.out.log') `
        -RedirectStandardError (Join-Path $logDir 'minio.err.log') `
        -PassThru -WindowStyle Hidden
    Save-Pid 'minio' $p.Id
}
Wait-Http200 'MinIO' "http://127.0.0.1:$minioPort/minio/health/live" 30

# Ensure private buckets exist if mc.exe is available
$mcExe = Resolve-Tool 'mc.exe'
if ($mcExe) {
    $null = & $mcExe alias set learnsphere "http://localhost:$minioPort" $env:MINIO_ROOT_USER $env:MINIO_ROOT_PASSWORD 2>&1
    foreach ($b in @($env:MINIO_MATERIALS_BUCKET, $env:MINIO_ASSESSMENTS_BUCKET, $env:MINIO_CERTIFICATES_BUCKET)) {
        if ($b) {
            $null = & $mcExe mb --ignore-existing "learnsphere/$b" 2>&1
            $null = & $mcExe anonymous set none "learnsphere/$b" 2>&1
        }
    }
    Write-Host "[OK] MinIO private buckets ensured" -ForegroundColor Green
}

# 3. Start native Mailpit if not already listening
if (-not (Test-TcpPort '127.0.0.1' $mailPort)) {
    $mailpitExe = Resolve-Tool 'mailpit.exe'
    if ($mailpitExe) {
        $p = Start-Process -FilePath $mailpitExe `
            -ArgumentList '--smtp', "127.0.0.1:$mailPort", '--listen', "127.0.0.1:$mailUiPort" `
            -RedirectStandardOutput (Join-Path $logDir 'mailpit.out.log') `
            -RedirectStandardError (Join-Path $logDir 'mailpit.err.log') `
            -PassThru -WindowStyle Hidden
        Save-Pid 'mailpit' $p.Id
        Wait-Http200 'Mailpit' "http://127.0.0.1:$mailUiPort/api/v1/info" 20
    } else {
        Write-Warning "mailpit.exe not found; password reset emails require an SMTP server on ${env:MAIL_HOST}:$mailPort."
    }
} else {
    Write-Host "[UP] SMTP/Mailpit -> localhost:$mailPort" -ForegroundColor Green
}

# 4. Build backend JARs if requested or missing
$services = @(
    @{ Name = 'discovery-server';   Port = $eurekaPort },
    @{ Name = 'api-gateway';        Port = $gwPort },
    @{ Name = 'user-service';       Port = $userPort },
    @{ Name = 'auth-service';       Port = $authPort },
    @{ Name = 'course-service';     Port = $coursePort },
    @{ Name = 'enrollment-service'; Port = $enrollmentPort },
    @{ Name = 'content-service';    Port = $contentPort },
    @{ Name = 'assessment-service';  Port = $assessmentPort },
    @{ Name = 'certificate-service'; Port = $certificatePort }
)

$missingJar = $false
foreach ($s in $services) {
    $jar = Join-Path $backend "$($s.Name)\target\$($s.Name)-0.1.0-SNAPSHOT.jar"
    if (-not (Test-Path $jar)) { $missingJar = $true }
}
if ($Build -or $missingJar) {
    Write-Host "Building backend Maven modules..." -ForegroundColor Cyan
    & mvn -B -f (Join-Path $backend 'pom.xml') -pl 'discovery-server,api-gateway,user-service,auth-service,course-service,enrollment-service,content-service,assessment-service,certificate-service' package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw "Maven build failed." }
}

# 5. Start Spring Boot services in dependency order
$mysqlExe = Resolve-MySqlExe
$mysqlHost = if ($env:MYSQL_HOST) { $env:MYSQL_HOST } else { '127.0.0.1' }
$dbChecks = @{
    'user-service'       = @{ Db = $env:USER_DB_NAME;       User = $env:USER_DB_USER;       Pass = $env:USER_DB_PASSWORD }
    'auth-service'       = @{ Db = $env:AUTH_DB_NAME;       User = $env:AUTH_DB_USER;       Pass = $env:AUTH_DB_PASSWORD }
    'course-service'     = @{ Db = $env:COURSE_DB_NAME;     User = $env:COURSE_DB_USER;     Pass = $env:COURSE_DB_PASSWORD }
    'enrollment-service' = @{ Db = $env:ENROLLMENT_DB_NAME; User = $env:ENROLLMENT_DB_USER; Pass = $env:ENROLLMENT_DB_PASSWORD }
    'content-service'    = @{ Db = $env:CONTENT_DB_NAME;    User = $env:CONTENT_DB_USER;    Pass = $env:CONTENT_DB_PASSWORD }
    'assessment-service'  = @{ Db = $env:ASSESSMENT_DB_NAME;  User = $env:ASSESSMENT_DB_USER;  Pass = $env:ASSESSMENT_DB_PASSWORD }
    'certificate-service' = @{ Db = $env:CERTIFICATE_DB_NAME; User = $env:CERTIFICATE_DB_USER; Pass = $env:CERTIFICATE_DB_PASSWORD }
}

$failedDbServices = @()
if ($mysqlExe) {
    foreach ($svcName in @('user-service', 'auth-service', 'course-service', 'enrollment-service', 'content-service', 'assessment-service', 'certificate-service')) {
        $cfg = $dbChecks[$svcName]
        if (-not (Test-ServiceDbReady $mysqlExe $mysqlHost $mysqlPort $cfg.Db $cfg.User $cfg.Pass)) {
            $failedDbServices += "$svcName ($($cfg.User) @ $($cfg.Db))"
        }
    }
}

$failedServices = @()
foreach ($s in $services) {
    if (Test-TcpPort '127.0.0.1' $s.Port) {
        Write-Host "[SKIP] $($s.Name) port $($s.Port) already listening" -ForegroundColor Yellow
        continue
    }
    if ($dbChecks.ContainsKey($s.Name) -and $mysqlExe) {
        $cfg = $dbChecks[$s.Name]
        if (-not (Test-ServiceDbReady $mysqlExe $mysqlHost $mysqlPort $cfg.Db $cfg.User $cfg.Pass)) {
            Write-Host "[BLOCKED] $($s.Name): MySQL login failed for user '$($cfg.User)' on database '$($cfg.Db)' (${mysqlHost}:${mysqlPort})." -ForegroundColor Red
            $failedServices += $s.Name
            continue
        }
    }
    $jar = Join-Path $backend "$($s.Name)\target\$($s.Name)-0.1.0-SNAPSHOT.jar"
    $outLog = Join-Path $logDir "$($s.Name).out.log"
    $errLog = Join-Path $logDir "$($s.Name).err.log"
    Write-Host "Starting $($s.Name) on port $($s.Port)..." -ForegroundColor Cyan
    $p = Start-Process -FilePath 'java' `
        -ArgumentList '-Xms64m', '-Xmx384m', '-jar', $jar `
        -RedirectStandardOutput $outLog `
        -RedirectStandardError $errLog `
        -PassThru -WindowStyle Hidden
    Save-Pid $s.Name $p.Id
    Wait-Http200 $s.Name "http://localhost:$($s.Port)/actuator/health" 120 -Process $p -OutLog $outLog -ErrLog $errLog
}

# 6. Start React Vite frontend
if (-not (Test-TcpPort '127.0.0.1' $frontendPort)) {
    if (-not (Test-Path (Join-Path $frontend 'node_modules'))) {
        Write-Host "Installing frontend dependencies..." -ForegroundColor Cyan
        Push-Location $frontend
        try { & npm install } finally { Pop-Location }
        if ($LASTEXITCODE -ne 0) { throw "npm install failed." }
    }
    Write-Host "Starting frontend dev server on port $frontendPort..." -ForegroundColor Cyan
    $p = Start-Process -FilePath 'cmd.exe' `
        -ArgumentList '/c', "npx vite --port $frontendPort --strictPort" `
        -WorkingDirectory $frontend `
        -RedirectStandardOutput (Join-Path $logDir 'frontend.out.log') `
        -RedirectStandardError (Join-Path $logDir 'frontend.err.log') `
        -PassThru -WindowStyle Hidden
    Save-Pid 'frontend' $p.Id
    Wait-Http200 'Frontend' "http://localhost:$frontendPort" 60
} else {
    Write-Host "[UP] Frontend -> http://localhost:$frontendPort" -ForegroundColor Green
}

Write-Host ""
if ($failedServices.Count -gt 0) {
    Write-Host "LearnSphere LMS started PARTIALLY - some backend services could not start:" -ForegroundColor Red
    $failedServices | ForEach-Object { Write-Host "  - $_" -ForegroundColor Red }
    Write-Host ""
    if ($failedDbServices.Count -gt 0) {
        Write-Host "ACTION REQUIRED: Provision the 7 isolated LearnSphere databases on $mysqlServiceName (port $mysqlPort):" -ForegroundColor Yellow
        Write-Host "  1. First time only (Admin PowerShell): .\learnsphere-lms\infrastructure\mysql\setup-mysql-learnsphere.ps1" -ForegroundColor Yellow
        Write-Host "  2. Existing instance provisioning:     .\learnsphere-lms\infrastructure\mysql\init-local-mysql.ps1 -MySqlPort $mysqlPort" -ForegroundColor Yellow
        Write-Host "  3. Re-run:                             .\start-local.ps1" -ForegroundColor Yellow
    }
    Write-Host "  Frontend:      http://localhost:$frontendPort"
    Write-Host "  API Gateway:   http://localhost:$gwPort"
    Write-Host "  Eureka UI:     http://localhost:$eurekaPort"
    Write-Host "  Logs:          $logDir"
    exit 1
}

Write-Host "LearnSphere LMS is running locally!" -ForegroundColor Cyan
Write-Host "  Frontend:      http://localhost:$frontendPort"
Write-Host "  API Gateway:   http://localhost:$gwPort"
Write-Host "  Eureka UI:     http://localhost:$eurekaPort"
Write-Host "  MinIO Console: http://localhost:$minioConsolePort"
Write-Host "  Mailpit UI:    http://localhost:$mailUiPort"
Write-Host "  Logs:          $logDir"
