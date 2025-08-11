@echo off
REM Script para restaurar un .bak en SQL Server usando el contenedor sqlserver_converter (puerto 1434)
REM El archivo .bak debe estar en C:\proyectos

setlocal
set BAK_FILE=%1
set DB_NAME=%2
set SA_PASSWORD=Tecs2024*
set SQLSERVER_HOST=localhost,1434

if "%BAK_FILE%"=="" (
    echo Uso: restore_sqlserver_docker.bat archivo.bak NombreBaseDatos
    exit /b 1
)

REM Obtener nombres lógicos de archivos (MDF y LDF)
sqlcmd -S %SQLSERVER_HOST% -U SA -P %SA_PASSWORD% -Q "RESTORE FILELISTONLY FROM DISK = '/var/opt/mssql/backup/%BAK_FILE%'" -s "," -W > filelist.txt

setlocal enabledelayedexpansion
set /a idx=0
for /f "skip=2 tokens=1 delims=, " %%a in (filelist.txt) do (
    set /a idx=!idx!+1
    if !idx! equ 1 set MDF_LOGICAL=%%a
    if !idx! equ 2 set LDF_LOGICAL=%%a
)
endlocal & set MDF_LOGICAL=%MDF_LOGICAL% & set LDF_LOGICAL=%LDF_LOGICAL%

REM Forzar SINGLE_USER y cerrar conexiones activas
sqlcmd -S %SQLSERVER_HOST% -U SA -P %SA_PASSWORD% -Q "ALTER DATABASE [%DB_NAME%] SET SINGLE_USER WITH ROLLBACK IMMEDIATE;"

REM Restaurar la base de datos con WITH MOVE
sqlcmd -S %SQLSERVER_HOST% -U SA -P %SA_PASSWORD% -Q "RESTORE DATABASE [%DB_NAME%] FROM DISK = '/var/opt/mssql/backup/%BAK_FILE%' WITH MOVE '%MDF_LOGICAL%' TO '/var/opt/mssql/data/%DB_NAME%.mdf', MOVE '%LDF_LOGICAL%' TO '/var/opt/mssql/data/%DB_NAME%_log.ldf', REPLACE"

REM Devolver a MULTI_USER
sqlcmd -S %SQLSERVER_HOST% -U SA -P %SA_PASSWORD% -Q "ALTER DATABASE [%DB_NAME%] SET MULTI_USER;"

endlocal
