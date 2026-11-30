-- Stage 2C — existence checks (admin). No password material.
SELECT VERSION() AS mysql_version, USER() AS session_user, CURRENT_USER() AS current_user, @@port AS port;

SELECT SCHEMA_NAME
FROM INFORMATION_SCHEMA.SCHEMATA
WHERE SCHEMA_NAME = 'smartslot_db';

SELECT User, Host
FROM mysql.user
WHERE User = 'smartslot_app';
