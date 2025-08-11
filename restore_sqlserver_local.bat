@echo off
REM Script para restaurar un .bak en SQL Server remoto
REM USO: restore_sqlserver_local.bat C:\ruta\al\archivo.bak NombreBaseDatos

setlocal
set BAK_PATH=%1
set DB_NAME=%2
set SA_PASSWORD=Tecs2024*
set SQL_INSTANCE=192.168.2.62

if "%BAK_PATH%"=="" (
    echo Uso: restore_sqlserver_local.bat C:\ruta\al\archivo.bak NombreBaseDatos
    exit /b 1
)

REM Obtener nombres lógicos de archivos
sqlcmd -S %SQL_INSTANCE% -U sa -P %SA_PASSWORD% -Q "RESTORE FILELISTONLY FROM DISK = '%BAK_PATH%'" > filelist.txt

REM Leer nombres lógicos del archivo
set MDF_LOGICAL=
set LDF_LOGICAL=
for /f "skip=2 tokens=1,* delims= " %%a in (filelist.txt) do (
    if not defined MDF_LOGICAL set MDF_LOGICAL=%%a
    if not defined LDF_LOGICAL set LDF_LOGICAL=%%b
)

REM Restaurar la base de datos
sqlcmd -S %SQL_INSTANCE% -U sa -P %SA_PASSWORD% -Q "RESTORE DATABASE [%DB_NAME%] FROM DISK = '%BAK_PATH%' WITH FILE = 1, MOVE '%MDF_LOGICAL%' TO 'C:\Program Files\Microsoft SQL Server\MSSQL16.MSSQLSERVER\MSSQL\DATA\%DB_NAME%.mdf', MOVE '%LDF_LOGICAL%' TO 'C:\Program Files\Microsoft SQL Server\MSSQL16.MSSQLSERVER\MSSQL\DATA\%DB_NAME%_log.ldf', REPLACE"

echo Listo. Base de datos restaurada en tu SQL Server remoto.
endlocal
