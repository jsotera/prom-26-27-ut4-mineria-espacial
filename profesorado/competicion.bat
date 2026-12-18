@echo off
setlocal DisableDelayedExpansion
chcp 65001 >nul
pushd "%~dp0.." || exit /b 1

:actualizar
set "RAMA="
for /f "delims=" %%R in ('git branch --show-current') do set "RAMA=%%R"
if not "%RAMA%"=="competicion" goto rama_incorrecta
git fetch origin
if errorlevel 1 goto fallo
git merge --no-edit origin/pareja1 origin/pareja2 origin/pareja3 origin/pareja4 origin/pareja5 origin/pareja6 origin/pareja7 origin/pareja8 origin/pareja9 origin/pareja10
if errorlevel 1 goto fallo
call "%~dp0dashboard.bat"
if errorlevel 1 goto fallo

set "INTERVALO=300"
call :leer_intervalo "profesorado\dashboard.properties"
if exist "profesorado\dashboard.local.properties" call :leer_intervalo "profesorado\dashboard.local.properties"
timeout /t %INTERVALO% /nobreak >nul
if errorlevel 1 goto fallo
goto actualizar

:leer_intervalo
for /f "usebackq tokens=1,* delims==" %%A in ("%~1") do for /f "tokens=1" %%K in ("%%A") do if "%%K"=="intervalo.segundos" set "INTERVALO=%%B"
exit /b 0

:rama_incorrecta
echo Ejecuta este script en la rama competicion. Ahora estas en %RAMA%.
:fallo
popd
exit /b 1
