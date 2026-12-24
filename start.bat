@echo off
cd /d "%~dp0"
docker compose up --build -d
if errorlevel 1 goto fail
echo.
echo Waiting for http://localhost:8080/library/ ...
powershell -NoProfile -Command "for($i=0;$i -lt 60;$i++){try{Invoke-WebRequest -UseBasicParsing -TimeoutSec 5 http://localhost:8080/library/ | Out-Null; exit 0}catch{Start-Sleep 3}}; exit 1"
if errorlevel 1 goto slow
start http://localhost:8080/library/
echo Ready.
pause
exit /b 0
:slow
echo The site did not answer. Last log lines:
docker compose logs web --tail 60
pause
exit /b 1
:fail
echo.
echo Failed. Copy the messages above.
docker compose logs db --tail 40
pause
exit /b 1
