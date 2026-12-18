@echo off
setlocal DisableDelayedExpansion
chcp 65001 >nul
pushd "%~dp0.." || exit /b 1
if not exist "target" mkdir "target"
if not exist "datos-dashboard" mkdir "datos-dashboard"

:nuevo_directorio
set "BUILD=target\dashboard-bat-%RANDOM%-%RANDOM%"
if exist "%BUILD%" goto nuevo_directorio
mkdir "%BUILD%" || goto fallo
set "LOG=%CD%\datos-dashboard\compilacion-bat-%RANDOM%-%RANDOM%.log"
for /r "src\main\java" %%F in (*.java) do call :fuente "%%F" >> "%BUILD%\fuentes.txt"
javac --release 25 -encoding UTF-8 -d "%BUILD%" @"%BUILD%\fuentes.txt" > "%LOG%" 2>&1
if errorlevel 1 goto error_compilacion
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "%CD%\%BUILD%;%CD%\src\main\resources" edu.masanz.da.ut4.mineria.profesorado.DashboardMain
set "SALIDA=%ERRORLEVEL%"
popd
exit /b %SALIDA%

:fuente
set "FUENTE=%~1"
echo "%FUENTE:\=/%"
exit /b 0

:error_compilacion
cls
if exist "datos-dashboard\ultimo-panel.txt" type "datos-dashboard\ultimo-panel.txt"
echo.
echo ERROR DE COMPILACION: clasificacion SIN ACTUALIZAR.
type "%LOG%"
echo.
echo Registro completo: %LOG%
:fallo
popd
exit /b 1
