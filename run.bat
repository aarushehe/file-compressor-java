@echo off
echo ========================================
echo    FILE COMPRESSOR - FOOLPROOF VERSION
echo ========================================
echo.

echo Step 1: Compiling...
javac FileCompressorFinal.java

if %errorlevel% equ 0 (
    echo ✅ Compilation successful!
    echo.
    echo Step 2: Running...
    echo ========================================
    echo.
    java FileCompressorFinal
) else (
    echo ❌ Compilation failed!
    echo.
    echo Troubleshooting:
    echo 1. Make sure Java JDK is installed
    echo 2. Try: java -version
    echo 3. Check file is saved as FileCompressorFinal.java
)

pause