@echo off
title Balloon VR - Painel Web (Vite + React)
cd /d "%~dp0"

echo ========================================================
echo    BALLOON VR - PAINEL OPERACIONAL (VITE + REACT JSX)
echo ========================================================
echo.

where npm >nul 2>nul
if %ERRORLEVEL% equ 0 (
    if not exist "node_modules\" (
        echo [1/2] Instalando dependencias (React, Vite, Firebase)...
        call npm install
    )
    echo [2/2] Iniciando servidor Vite com Hot Reload (HMR)...
    call npm run dev
    goto end
)

where npx >nul 2>nul
if %ERRORLEVEL% equ 0 (
    echo Iniciando via npx vite...
    call npx vite --open
    goto end
)

echo [AVISO] Node.js / NPM nao foram encontrados no PATH do sistema.
echo Por favor, instale o Node.js (https://nodejs.org/) para rodar o Vite React.
pause

:end
