@echo off
REM Build (skipping tests for speed) and start SkillBridge on http://localhost:8080
call mvn -q clean package -DskipTests
if errorlevel 1 exit /b 1
java -jar target\skillbridge.jar %*
