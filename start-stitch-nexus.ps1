Write-Host "============================================================================" -ForegroundColor Cyan
Write-Host "  STITCH NEXUS ERP - Garment Manufacturing & AI-Ready Production System" -ForegroundColor Cyan
Write-Host "============================================================================" -ForegroundColor Cyan

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Error "Java 17+ is required. Please install JDK 17+ and add it to PATH."
    exit 1
}

$jar = "target\stitch-nexus-erp-1.0.0.jar"
if (Test-Path $jar) {
    Write-Host "Starting STITCH NEXUS from $jar on http://localhost:8080 ..." -ForegroundColor Green
    Start-Process "http://localhost:8080"
    java -jar $jar
} elseif (Get-Command mvn -ErrorAction SilentlyContinue) {
    Write-Host "Building & running STITCH NEXUS via Maven on http://localhost:8080 ..." -ForegroundColor Green
    Start-Process "http://localhost:8080"
    mvn spring-boot:run
} else {
    Write-Error "Maven (mvn) not found and pre-built JAR missing. Install Maven 3.9+ and run 'mvn clean package'."
    exit 1
}
