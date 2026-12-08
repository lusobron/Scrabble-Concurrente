@echo off
setlocal
title Scrabble - Cliente

REM Ejecutar siempre desde la carpeta donde se encuentra este archivo.
cd /d "%~dp0"

REM Comprobar que Java está instalado y disponible en el PATH.
where java >nul 2>nul
if errorlevel 1 (
    echo ERROR: No se encuentra Java.
    echo Instala un JDK o JRE compatible y anade java al PATH.
    echo.
    pause
    exit /b 1
)

REM Comprobar que el proyecto esta compilado.
if not exist "bin\network\Cliente.class" (
    echo ERROR: No se encuentra bin\network\Cliente.class
    echo.
    echo Primero compila el proyecto en Eclipse:
    echo   Project ^> Build Project
    echo.
    echo Despues coloca este archivo en la carpeta raiz del proyecto,
    echo junto a las carpetas bin y resources.
    echo.
    pause
    exit /b 1
)

REM bin contiene las clases compiladas y resources los recursos.
set "CLASSPATH=bin;resources"

echo ========================================
echo        SCRABBLE - CLIENTE
echo ========================================
echo.
echo Conectando con el servidor...
echo.

java -cp "%CLASSPATH%" network.Cliente

echo.
echo El cliente se ha cerrado.
pause
endlocal
