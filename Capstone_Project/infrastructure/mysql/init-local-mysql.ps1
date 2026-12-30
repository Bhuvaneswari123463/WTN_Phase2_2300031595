# Provisions the 7 isolated LearnSphere MySQL databases and restricted users
# against the independent MySQLLearnSphere instance (default port 3307, NO Docker required).
# Credentials for each service come from ..\.env; root password is prompted securely if needed.
[CmdletBinding()]
param(
    [string]$MySqlExe = 'C:\Program Files\MySQL\MySQL Server 9.1\bin\mysql.exe',
    [string]$MySqlHost = '127.0.0.1',
    [int]$MySqlPort = 3307
)

$ErrorActionPreference = 'Stop'
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$root = (Resolve-Path (Join-Path $scriptDir '..\..')).Path
$envPath = Join-Path $root '.env'

if (-not (Test-Path $MySqlExe)) {
    $cmd = Get-Command mysql -ErrorAction SilentlyContinue
    if ($cmd) { $MySqlExe = $cmd.Source } else { throw "mysql.exe not found at $MySqlExe" }
}
if (-not (Test-Path $envPath)) {
    throw "Missing $envPath. Copy .env.example to .env and fill in strong secrets first."
}

$envMap = @{}
foreach ($line in Get-Content $envPath) {
    $trimmed = $line.Trim()
    if (-not $trimmed -or $trimmed.StartsWith('#')) { continue }
    if ($trimmed -match '^([A-Z0-9_]+)=(.*)$') { $envMap[$matches[1]] = $matches[2] }
}

if (-not $PSBoundParameters.ContainsKey('MySqlHost') -and $envMap['MYSQL_HOST']) {
    $MySqlHost = $envMap['MYSQL_HOST']
}
if (-not $PSBoundParameters.ContainsKey('MySqlPort') -and $envMap['MYSQL_PORT']) {
    $MySqlPort = [int]$envMap['MYSQL_PORT']
}

function Escape-MySqlLiteral([string]$val) {
    return $val.Replace('\', '\\').Replace("'", "''")
}

function Test-RootLogin([string]$pwd) {
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $env:MYSQL_PWD = $pwd
    try {
        $null = & $MySqlExe "-h$MySqlHost" "-P$MySqlPort" -u root -N -e "SELECT 1;" 2>$null
        return ($LASTEXITCODE -eq 0)
    } catch {
        return $false
    } finally {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        $ErrorActionPreference = $prevEap
    }
}

$rootPwd = if ($env:LS_MYSQL_ROOT_PWD_TEMP) { $env:LS_MYSQL_ROOT_PWD_TEMP } else { $envMap['MYSQL_ROOT_PASSWORD'] }
if (-not (Test-RootLogin $rootPwd)) {
    Write-Host "Enter local MySQL root password for ${MySqlHost}:${MySqlPort} (input hidden):" -ForegroundColor Yellow
    $sec = Read-Host -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
    try {
        $rootPwd = [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
    if (-not (Test-RootLogin $rootPwd)) {
        throw "Unable to authenticate as root on ${MySqlHost}:${MySqlPort}."
    }
}

$services = @(
    @{ Db = $envMap['AUTH_DB_NAME'];        User = $envMap['AUTH_DB_USER'];        Pass = $envMap['AUTH_DB_PASSWORD'] },
    @{ Db = $envMap['USER_DB_NAME'];        User = $envMap['USER_DB_USER'];        Pass = $envMap['USER_DB_PASSWORD'] },
    @{ Db = $envMap['COURSE_DB_NAME'];      User = $envMap['COURSE_DB_USER'];      Pass = $envMap['COURSE_DB_PASSWORD'] },
    @{ Db = $envMap['ENROLLMENT_DB_NAME'];  User = $envMap['ENROLLMENT_DB_USER'];  Pass = $envMap['ENROLLMENT_DB_PASSWORD'] },
    @{ Db = $envMap['CONTENT_DB_NAME'];     User = $envMap['CONTENT_DB_USER'];     Pass = $envMap['CONTENT_DB_PASSWORD'] },
    @{ Db = $envMap['ASSESSMENT_DB_NAME'];  User = $envMap['ASSESSMENT_DB_USER'];  Pass = $envMap['ASSESSMENT_DB_PASSWORD'] },
    @{ Db = $envMap['CERTIFICATE_DB_NAME']; User = $envMap['CERTIFICATE_DB_USER']; Pass = $envMap['CERTIFICATE_DB_PASSWORD'] }
)

$env:MYSQL_PWD = $rootPwd
try {
    foreach ($s in $services) {
        if (-not $s.Db -or -not $s.User -or -not $s.Pass) {
            throw "Missing DB name, user, or password in .env for one of the services."
        }
        $escapedPass = Escape-MySqlLiteral $s.Pass
        $sql = @"
CREATE DATABASE IF NOT EXISTS ``$($s.Db)`` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS '$($s.User)'@'%' IDENTIFIED BY '$escapedPass';
ALTER USER '$($s.User)'@'%' IDENTIFIED BY '$escapedPass';
CREATE USER IF NOT EXISTS '$($s.User)'@'localhost' IDENTIFIED BY '$escapedPass';
ALTER USER '$($s.User)'@'localhost' IDENTIFIED BY '$escapedPass';
REVOKE ALL PRIVILEGES, GRANT OPTION FROM '$($s.User)'@'%';
REVOKE ALL PRIVILEGES, GRANT OPTION FROM '$($s.User)'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES ON ``$($s.Db)``.* TO '$($s.User)'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES ON ``$($s.Db)``.* TO '$($s.User)'@'localhost';
"@
        $sql | & $MySqlExe "-h$MySqlHost" "-P$MySqlPort" -u root
        if ($LASTEXITCODE -ne 0) { throw "Failed provisioning database $($s.Db)" }
        Write-Host "Provisioned $($s.Db) -> $($s.User)" -ForegroundColor Green
    }
    & $MySqlExe "-h$MySqlHost" "-P$MySqlPort" -u root -e "FLUSH PRIVILEGES;"
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}

# Verify each restricted service user can authenticate to its own schema
# AND cannot access an unrelated LearnSphere database.
for ($i = 0; $i -lt $services.Count; $i++) {
    $s = $services[$i]
    $other = $services[($i + 1) % $services.Count]
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $env:MYSQL_PWD = $s.Pass
    try {
        $null = & $MySqlExe "-h$MySqlHost" "-P$MySqlPort" "-u$($s.User)" "-D$($s.Db)" -N -e "SELECT 1;" 2>$null
        if ($LASTEXITCODE -ne 0) { throw "Verification login failed for $($s.User) on $($s.Db)" }
        $null = & $MySqlExe "-h$MySqlHost" "-P$MySqlPort" "-u$($s.User)" "-D$($other.Db)" -N -e "SELECT 1;" 2>$null
        if ($LASTEXITCODE -eq 0) { throw "Isolation violation: $($s.User) was able to access unrelated database $($other.Db)!" }
        Write-Host "Verified isolated access: $($s.User) -> $($s.Db) (denied $($other.Db))" -ForegroundColor Cyan
    } finally {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        $ErrorActionPreference = $prevEap
    }
}

Write-Host "All 7 isolated LearnSphere MySQL databases are ready on ${MySqlHost}:${MySqlPort}." -ForegroundColor Cyan
