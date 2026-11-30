-- Stage 2C — create runtime user with server-generated password.
-- Run ONLY in YOUR private mysql client session (not via Cursor Agent).
-- The result set contains the generated password ONCE — copy it to a private store.
-- Do not paste that password into Cursor chat.

CREATE USER 'smartslot_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;

GRANT SELECT, INSERT, UPDATE, DELETE
ON smartslot_db.*
TO 'smartslot_app'@'localhost';

SHOW GRANTS FOR 'smartslot_app'@'localhost';
