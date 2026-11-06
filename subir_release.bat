@echo off
setlocal

set VERSION=3.3.63

echo ========================================
echo       SUBINDO RELEASE v%VERSION%
echo ========================================
echo.

echo [1/7] Verificando status...
git status
if errorlevel 1 goto erro

echo.
echo [2/7] Adicionando arquivos...
git add .
if errorlevel 1 goto erro

echo.
echo [3/7] Criando commit...
git commit -m "release: v%VERSION%"
if errorlevel 1 goto erro

echo.
echo [4/7] Enviando main...
git push origin main
if errorlevel 1 goto erro

echo.
echo [5/7] Criando tag...
git tag -a v%VERSION% -m "Release v%VERSION%"
if errorlevel 1 goto erro

echo.
echo [6/7] Enviando tag...
git push origin v%VERSION%
if errorlevel 1 goto erro

echo.
echo [7/7] Verificando status final...
git status
if errorlevel 1 goto erro

echo.
echo ========================================
echo       RELEASE v%VERSION% CONCLUIDA
echo ========================================
pause
exit /b 0

:erro
echo.
echo ========================================
echo          ERRO NA EXECUCAO
echo ========================================
echo.
echo O processo foi interrompido.
pause
exit /b 1