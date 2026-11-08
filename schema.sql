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

-- ------------------------------------------------------------
-- Tabel buku — listing buku mata kuliah milik Mahasiswa (pemilik).
-- Mendukung semua mata kuliah USU (tag opsional: umum/mkwk/mkwu),
-- semester INT (1-8, atau 0 = umum), mode (jual/pinjam/keduanya),
-- serta siklus status multi-tahap + soft-delete ('dihapus').
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS buku (
    id_buku         INT AUTO_INCREMENT PRIMARY KEY,
    judul           VARCHAR(150) NOT NULL,
    nama_dosen      VARCHAR(100) NOT NULL,
    mata_kuliah     VARCHAR(100) NOT NULL,
    semester        INT NOT NULL DEFAULT 0,
    kategori_mk     ENUM('umum', 'mkwk', 'mkwu') NOT NULL DEFAULT 'umum',
    mode_penawaran  ENUM('jual', 'pinjam', 'keduanya') NOT NULL DEFAULT 'jual',
    harga           DOUBLE NOT NULL DEFAULT 0,
    tipe            VARCHAR(50),
    status          ENUM('tersedia', 'dipesan', 'dipinjam', 'terjual', 'dihapus') NOT NULL DEFAULT 'tersedia',
    pemilik         VARCHAR(30) NOT NULL,
    FOREIGN KEY (pemilik) REFERENCES user(username)
);

