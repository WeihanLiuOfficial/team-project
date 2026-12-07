@echo off
rem Double-click to compile and launch AstroPlan from the repository root (so .env is found).
cd /d "%~dp0.."
call mvn -q compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.mainClass=app.AstroPlanApplication"
if errorlevel 1 pause
