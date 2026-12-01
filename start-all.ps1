# OA Detective — Local Startup Script (PowerShell)
# Usage: .\start-all.ps1 [-UseH2]
param(
    [switch]$UseH2
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path

Write-Host "1. Starting Python Code Analyzer & LLM Service (port 5001)..." -ForegroundColor Cyan
Start-Process -FilePath "python" -ArgumentList "app.py" -WorkingDirectory (Join-Path $Root "analyzer-python")

$mvnCmd = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists" -Recurse -Filter "mvn.cmd" -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty FullName
if (-not $mvnCmd) {
    $mvnCmd = "mvn"
}

$springArgs = "spring-boot:run"
if ($UseH2) {
    $springArgs = "spring-boot:run -Dspring-boot.run.profiles=h2"
    Write-Host "2. Starting Java Spring Boot Backend with H2 (MySQL compatibility mode) on port 8080..." -ForegroundColor Cyan
} else {
    Write-Host "2. Starting Java Spring Boot Backend with MySQL on port 8080..." -ForegroundColor Cyan
}
Start-Process -FilePath $mvnCmd -ArgumentList "-o $springArgs" -WorkingDirectory (Join-Path $Root "backend-java")

Write-Host "3. Starting React Frontend (port 5173)..." -ForegroundColor Cyan
Start-Process -FilePath "npm" -ArgumentList "run dev" -WorkingDirectory (Join-Path $Root "frontend")

Write-Host "`nAll services launched!" -ForegroundColor Green
Write-Host "  Frontend:        http://localhost:5173"
Write-Host "  Java Backend:    http://localhost:8080/api/health"
Write-Host "  Python Analyzer: http://localhost:5001/health"
