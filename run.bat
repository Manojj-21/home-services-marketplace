@echo off
echo ========================================
echo Home Services Marketplace
echo ========================================
echo.
echo Building and starting the application...
echo.

call mvn clean install -DskipTests
if %ERRORLEVEL% NEQ 0 (
    echo Build failed!
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo Starting application on http://localhost:8080
echo.
echo Press Ctrl+C to stop the server
echo.

call mvn spring-boot:run
