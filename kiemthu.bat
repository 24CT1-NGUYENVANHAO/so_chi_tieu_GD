@echo off
setlocal enabledelayedexpansion
chcp 65001 >nul
cd /d "%~dp0"

rem De 04 la de da luong nen phai chay lap 5 lan (Buoc 6 cua plan).
set "JUNIT=lib\junit-platform-console-standalone-6.1.3.jar"
set "KETQUA=docs\ket-qua-kiem-thu.txt"
set "SO_LAN=5"
set "TMPDANH=%TEMP%\kiemthu-sources.txt"
set "TMPBIEN=%TEMP%\kiemthu-javac.log"
set "TMPLAN=%TEMP%\kiemthu-lan.log"

if not exist "%JUNIT%" (
  echo Khong thay thu vien JUnit: %JUNIT%
  echo HỎNG
  exit /b 1
)
if not exist docs mkdir docs

> "%KETQUA%" echo KIEM THU DE 04 - SO CHI TIEU DUNG CHUNG CUA MOT GIA DINH
>>"%KETQUA%" echo Thoi diem: %DATE% %TIME%
>>"%KETQUA%" echo.

echo [1/3] Bien dich src va test ...
>>"%KETQUA%" echo [1/3] Bien dich src/ va test/ ...
if exist bin rmdir /s /q bin
mkdir bin
dir /s /b src\*.java > "%TMPDANH%"
dir /s /b test\*.java >> "%TMPDANH%"
javac -encoding UTF-8 -cp "%JUNIT%" -d bin @"%TMPDANH%" > "%TMPBIEN%" 2>&1
set "MA_BIEN=%ERRORLEVEL%"
del "%TMPDANH%" >nul 2>&1
if not "%MA_BIEN%"=="0" (
  type "%TMPBIEN%" >> "%KETQUA%"
  >>"%KETQUA%" echo Bien dich THAT BAI.
  echo Bien dich THAT BAI. Chi tiet trong %KETQUA%
  echo HỎNG
  exit /b 1
)
>>"%KETQUA%" echo Bien dich thanh cong.

echo [2/3] Chay toan bo kiem thu %SO_LAN% lan ...
set "HONG=0"
for /l %%i in (1,1,%SO_LAN%) do (
  java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar "%JUNIT%" execute -cp bin --scan-class-path --disable-banner --details=summary > "%TMPLAN%" 2>&1
  set "MA=!ERRORLEVEL!"
  >>"%KETQUA%" echo.
  >>"%KETQUA%" echo --- Lan %%i/%SO_LAN% ---
  rem Bo dong nhieu "stty: /dev/tty" do JUnit in ra khi khong co terminal.
  findstr /V /C:"stty: /dev/tty" "%TMPLAN%" >> "%KETQUA%"
  findstr /C:"tests found" /C:"tests successful" /C:"tests failed" "%TMPLAN%"
  if "!MA!"=="0" (
    >>"%KETQUA%" echo Lan %%i: DAT
    echo   Lan %%i: DAT
  ) else (
    set "HONG=1"
    >>"%KETQUA%" echo Lan %%i: HONG
    echo   Lan %%i: HONG
  )
)
del "%TMPLAN%" >nul 2>&1

echo [3/3] Tong ket ...
if "!HONG!"=="1" (
  >>"%KETQUA%" echo.
  >>"%KETQUA%" echo KET QUA: HONG
  echo Ket qua: HỎNG - chi tiet trong %KETQUA%
  echo HỎNG
  exit /b 1
)
>>"%KETQUA%" echo.
>>"%KETQUA%" echo KET QUA: DAT
echo Ket qua: ĐẠT - chi tiet trong %KETQUA%
echo ĐẠT
exit /b 0
