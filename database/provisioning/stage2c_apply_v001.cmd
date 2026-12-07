@echo off
REM Stage 2C — apply approved V001 using encrypted login-path (no plaintext password file).
REM Preconditions:
REM   1) smartslot_db exists and is empty
REM   2) login-path smartslot_stage2c_admin was created via:
REM        mysql_config_editor set --login-path=smartslot_stage2c_admin --host=127.0.0.1 --port=3306 --user=local_mysql_admin --password
REM   3) Canonical V001 hash is D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8
REM   4) Do NOT use this helper against a partial schema — use an approved recovery script.
REM Do NOT add --force.

setlocal
REM Resolve migration relative to this script: database\provisioning -> repo\database\migrations
set "MIGRATION=%~dp0..\migrations\V001__initial_schema.sql"

echo Applying V001 with login-path smartslot_stage2c_admin (batch, no --force)...
mysql --login-path=smartslot_stage2c_admin --database=smartslot_db --batch --raw --default-character-set=utf8mb4 < "%MIGRATION%"
set "MYSQL_EXIT_CODE=%ERRORLEVEL%"
echo MYSQL_EXIT_CODE=%MYSQL_EXIT_CODE%

if not "%MYSQL_EXIT_CODE%"=="0" (
  echo ERROR: Migration failed. STOP. Do not re-run blindly. DDL may be partially committed.
  exit /b %MYSQL_EXIT_CODE%
)

echo Migration finished with exit code 0.
echo Reminder: mysql_config_editor remove --login-path=smartslot_stage2c_admin
exit /b 0
