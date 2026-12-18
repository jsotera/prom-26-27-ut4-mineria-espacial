@echo off
setlocal DisableDelayedExpansion
chcp 65001 >nul
pushd "%~dp0.." || exit /b 1
if not exist "target" mkdir "target"

:nuevo_directorio
set "BUILD=target\pruebas-bat-%RANDOM%-%RANDOM%"
if exist "%BUILD%" goto nuevo_directorio
mkdir "%BUILD%" || goto fallo
for /r "src\main\java" %%F in (*.java) do call :fuente "%%F" >> "%BUILD%\fuentes.txt"
for /r "src\test\java" %%F in (*.java) do call :fuente "%%F" >> "%BUILD%\fuentes.txt"
javac --release 25 -encoding UTF-8 -d "%BUILD%" @"%BUILD%\fuentes.txt"
if errorlevel 1 goto fallo
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "%CD%\%BUILD%;%CD%\src\main\resources" edu.masanz.da.ut4.mineria.profesorado.PruebasDashboard
if errorlevel 1 goto fallo

set "FIXTURE=%CD%\%BUILD%\fallo-compilacion"
mkdir "%FIXTURE%\profesorado" "%FIXTURE%\src\main\java" "%FIXTURE%\datos-dashboard"
copy /y "%~dp0dashboard.bat" "%FIXTURE%\profesorado\dashboard.bat" >nul
echo ULTIMO PANEL CONSERVADO> "%FIXTURE%\datos-dashboard\ultimo-panel.txt"
echo HISTORIAL CONSERVADO> "%FIXTURE%\datos-dashboard\historial.csv"
echo class Fallo { ESTO NO COMPILA }> "%FIXTURE%\src\main\java\Fallo.java"
call "%FIXTURE%\profesorado\dashboard.bat" > "%FIXTURE%\salida.txt" 2>&1
if not errorlevel 1 goto fallo
findstr /c:"ERROR DE COMPILACION" "%FIXTURE%\salida.txt" >nul
if errorlevel 1 goto fallo
findstr /c:"ULTIMO PANEL CONSERVADO" "%FIXTURE%\salida.txt" >nul
if errorlevel 1 goto fallo
findstr /x /c:"HISTORIAL CONSERVADO" "%FIXTURE%\datos-dashboard\historial.csv" >nul
if errorlevel 1 goto fallo
echo Correcta la prueba BAT de fallo global y conservacion del panel e historial.
popd
exit /b 0

:fuente
set "FUENTE=%~1"
echo "%FUENTE:\=/%"
exit /b 0

:fallo
echo Han fallado las pruebas. Revisa los mensajes anteriores.
popd
exit /b 1
