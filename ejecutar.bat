@echo off
setlocal
cd /d "%~dp0"
set "FX=%JAVAFX_PATH%"
if not defined FX for /f "tokens=1,* delims==" %%A in ('findstr /B /C:"javafx.path=" nbproject\project.properties') do set "FX=%%B"
if not exist "%FX%/javafx.fxml.jar" (
 echo Configure javafx.path en nbproject/project.properties o JAVAFX_PATH.
 exit /b 1
)
if not exist dist\SistemaBarberia.jar (
 echo Primero ejecute Clean and Build en NetBeans.
 exit /b 1
)
set "JAVA=java"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java.exe"
"%JAVA%" --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "dist/SistemaBarberia.jar;lib/*" app.Launcher
exit /b %errorlevel%
