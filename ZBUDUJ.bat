@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo BLAD - skopiuj tekst z tego okna i wyslij go na czat.
) else (
  copy /y build\libs\tracers-1.1.0.jar . >nul
  echo.
  echo GOTOWE: tracers-1.1.0.jar lezy w tym folderze.
)
pause
