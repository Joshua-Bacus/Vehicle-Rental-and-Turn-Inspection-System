@echo off
set "TARGET=M:\VeloRent\VeloRent"

echo Taking ownership of %TARGET% ...
takeown /F "%TARGET%" /R /D Y >nul

echo Granting Everyone full control...
icacls "%TARGET%" /grant Everyone:(OI)(CI)F /T /C

echo.
echo Done.
pause