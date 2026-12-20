@echo off
title STITCH NEXUS ERP - Garment Manufacturing & AI-Ready Production System
echo ============================================================================
echo   STITCH NEXUS ERP - Starting Local Factory Server (http://localhost:8080)
echo ============================================================================
echo.

java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Java 17+ is not installed or not in PATH.
    echo Please install Eclipse Temurin JDK 17+ and try again.
    pause
    exit /b 1
)

if exist "target\stitch-nexus-erp-1.0.0.jar" (
    echo [INFO] Launching pre-built STITCH NEXUS JAR...
    start "" http://localhost:8080
    java -jar target\stitch-nexus-erp-1.0.0.jar
    goto :end
)

where mvn >nul 2>&1
if %errorlevel% equ 0 (
    echo [INFO] Building and launching STITCH NEXUS with Maven...
    start "" http://localhost:8080
    mvn spring-boot:run
) else (
    echo [ERROR] Neither target\stitch-nexus-erp-1.0.0.jar nor Maven (mvn) was found.
    echo Please install Apache Maven 3.9+ and run: mvn clean package
    pause
    exit /b 1
)

:end
pause
