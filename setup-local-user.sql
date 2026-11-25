-- Optional: run this in DBeaver (on your MariaDB root connection) after running schema.sql.
-- Creates a dedicated local dev user matching db.local.properties so your root password
-- stays out of project files.

CREATE USER IF NOT EXISTS 'preloved_dev'@'localhost' IDENTIFIED BY 'preloved123';
CREATE USER IF NOT EXISTS 'preloved_dev'@'127.0.0.1' IDENTIFIED BY 'preloved123';
CREATE USER IF NOT EXISTS 'preloved_dev'@'::1' IDENTIFIED BY 'preloved123';

GRANT ALL PRIVILEGES ON prelovedbooks.* TO 'preloved_dev'@'localhost';
GRANT ALL PRIVILEGES ON prelovedbooks.* TO 'preloved_dev'@'127.0.0.1';
GRANT ALL PRIVILEGES ON prelovedbooks.* TO 'preloved_dev'@'::1';

FLUSH PRIVILEGES;
