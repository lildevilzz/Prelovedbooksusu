-- ============================================================
-- schema.sql — database prelovedbooks (MySQL)
--
-- Import untuk database baru:
--   mysql -u root -p < schema.sql
--
-- Catatan migrasi: jika database prelovedbooks lama sudah ada
-- dengan struktur versi awal, jalankan DROP DATABASE prelovedbooks;
-- terlebih dahulu sebelum import ulang file ini.
-- ============================================================

CREATE DATABASE IF NOT EXISTS prelovedbooks;
USE prelovedbooks;

-- ------------------------------------------------------------
-- Tabel user — Mahasiswa & Admin (dibedakan kolom role).
-- Akun admin hanya dibuat lewat seed SQL (tidak lewat form Register).
-- Soft-delete menggunakan status_akun = 'nonaktif'.
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user (
    username     VARCHAR(30)  PRIMARY KEY,
    name         VARCHAR(100) NOT NULL,
    phone_number VARCHAR(15)  NOT NULL,
    email        VARCHAR(100) NOT NULL,
    password     VARCHAR(100) NOT NULL,
    nim          VARCHAR(15)  UNIQUE,
    role         ENUM('mahasiswa', 'admin') NOT NULL,
    status_akun  ENUM('aktif', 'nonaktif') NOT NULL DEFAULT 'aktif'
);

-- Akun admin awal (admin tidak daftar lewat form)
INSERT IGNORE INTO user (username, name, phone_number, email, password, nim, role, status_akun)
VALUES ('admin01', 'Admin Utama', '081200000000', 'admin@usu.ac.id', 'admin123', NULL, 'admin', 'aktif');

