$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$pidDir = Join-Path $root '.local\pids'

if (-not (Test-Path $pidDir)) {
    Write-Host "No tracked local PID directory found at $pidDir." -ForegroundColor Yellow
    exit 0
}

$order = @('frontend', 'certificate-service', 'assessment-service', 'content-service', 'enrollment-service', 'course-service', 'auth-service', 'user-service', 'api-gateway', 'discovery-server', 'mailpit', 'minio', 'mysql-learnsphere')
foreach ($name in $order) {
    $pidFile = Join-Path $pidDir "$name.pid"
    if (Test-Path $pidFile) {
        $procId = (Get-Content $pidFile -ErrorAction SilentlyContinue | Select-Object -First 1)
        if ($procId -match '^\d+$') {
            $proc = Get-Process -Id ([int]$procId) -ErrorAction SilentlyContinue
            if ($proc) {
                # Kill child tree (e.g. cmd -> node vite)
                $null = taskkill /PID $procId /T /F 2>$null
                Write-Host "[STOPPED] $name (PID $procId)" -ForegroundColor Green
            } else {
                Write-Host "[NOT RUNNING] $name (stale PID $procId)" -ForegroundColor DarkGray
            }
        }
        Remove-Item -Force $pidFile -ErrorAction SilentlyContinue
    }
}

Write-Host "All LearnSphere local app processes stopped. (Windows MySQL services MySQLLearnSphere and MySQL91 left running.)" -ForegroundColor Cyan
