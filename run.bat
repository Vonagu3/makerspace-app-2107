@echo off
setlocal
cd /d "%~dp0"
set "JAVA=java"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java.exe"
"%JAVA%" -XshowSettings:properties -version 2>&1 | findstr /C:"java.specification.version = 17" >nul
if errorlevel 1 (
  echo Install JDK 17. Check JAVA_HOME and java -version.
  if "%~1"=="" pause
  exit /b 1
)
if "%~1"=="--check" set MS2107_CHECK=1
call gradlew.bat :composeApp:run
if errorlevel 1 (
  if "%~1"=="" pause
  exit /b 1
)
