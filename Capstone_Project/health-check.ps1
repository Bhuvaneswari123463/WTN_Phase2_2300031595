$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$envPath = Join-Path $root '.env'

if (Test-Path $envPath) {
    foreach ($line in Get-Content $envPath) {
        $trimmed = $line.Trim()
        if (-not $trimmed -or $trimmed.StartsWith('#')) { continue }
        if ($trimmed -match '^([A-Z0-9_]+)=(.*)$') {
            [System.Environment]::SetEnvironmentVariable($matches[1], $matches[2], 'Process')
        }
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
$mailUiPort = if ($env:MAILPIT_UI_PORT) { [int]$env:MAILPIT_UI_PORT } else { 8025 }
$frontendPort = if ($env:FRONTEND_PORT) { [int]$env:FRONTEND_PORT } else { 5173 }

function Check-Tcp([string]$name, [int]$port) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $iar = $client.BeginConnect('127.0.0.1', $port, $null, $null)
        $ok = $iar.AsyncWaitHandle.WaitOne(1000, $false)
        if ($ok) { $client.EndConnect($iar) }
        return [pscustomobject]@{ Service = $name; Port = $port; Status = if ($ok) { 'UP' } else { 'DOWN' }; Detail = if ($ok) { 'TCP open' } else { 'Unreachable' } }
    } catch {
        return [pscustomobject]@{ Service = $name; Port = $port; Status = 'DOWN'; Detail = 'Unreachable' }
    } finally {
        $client.Close()
    }
}

function Check-Http([string]$name, [int]$port, [string]$url) {
    try {
        $r = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 5
        $status = if ($r.StatusCode -eq 200) { 'UP' } else { "HTTP $($r.StatusCode)" }
        return [pscustomobject]@{ Service = $name; Port = $port; Status = $status; Detail = $url }
    } catch {
        return [pscustomobject]@{ Service = $name; Port = $port; Status = 'DOWN'; Detail = $url }
    }
}

$results = @(
    (Check-Tcp  $mysqlServiceName  $mysqlPort),
    (Check-Http 'MinIO'            $minioPort    "http://127.0.0.1:$minioPort/minio/health/live"),
    (Check-Http 'Mailpit'          $mailUiPort   "http://127.0.0.1:$mailUiPort/api/v1/info"),
    (Check-Http 'discovery-server' $eurekaPort   "http://localhost:$eurekaPort/actuator/health"),
    (Check-Http 'api-gateway'      $gwPort       "http://localhost:$gwPort/actuator/health"),
    (Check-Http 'user-service'     $userPort     "http://localhost:$userPort/actuator/health"),
    (Check-Http 'auth-service'     $authPort     "http://localhost:$authPort/actuator/health"),
    (Check-Http 'course-service'     $coursePort     "http://localhost:$coursePort/actuator/health"),
    (Check-Http 'enrollment-service' $enrollmentPort "http://localhost:$enrollmentPort/actuator/health"),
    (Check-Http 'content-service'    $contentPort    "http://localhost:$contentPort/actuator/health"),
    (Check-Http 'assessment-service'  $assessmentPort  "http://localhost:$assessmentPort/actuator/health"),
    (Check-Http 'certificate-service' $certificatePort "http://localhost:$certificatePort/actuator/health"),
    (Check-Http 'frontend'         $frontendPort "http://localhost:$frontendPort")
)

$results | Format-Table -AutoSize

try {
    $apps = (Invoke-WebRequest -Uri "http://localhost:$eurekaPort/eureka/apps" -Headers @{ Accept = 'application/json' } -UseBasicParsing -TimeoutSec 3).Content | ConvertFrom-Json
    Write-Host "Eureka Registered Applications:" -ForegroundColor Cyan
    foreach ($app in $apps.applications.application) {
        $up = @($app.instance | Where-Object { $_.status -eq 'UP' }).Count
        Write-Host "  - $($app.name): $up UP"
    }
} catch {
    Write-Host "Eureka registry unavailable." -ForegroundColor Yellow
}

$down = @($results | Where-Object { $_.Status -ne 'UP' }).Count
if ($down -gt 0) { exit 1 }
exit 0
