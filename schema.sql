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

-- ------------------------------------------------------------
-- Tabel wishlist — permintaan terbuka (want-to-buy) oleh Pemohon.
-- Tidak terikat id_buku katalog; dapat menerima banyak Tawaran.
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS wishlist (
    id_wishlist INT AUTO_INCREMENT PRIMARY KEY,
    pemohon     VARCHAR(30)  NOT NULL,
    judul       VARCHAR(150) NOT NULL,
    mata_kuliah VARCHAR(100) NOT NULL,
    nama_dosen  VARCHAR(100),
    semester    INT NOT NULL DEFAULT 0,
    tanggal     DATE NOT NULL,
    status      ENUM('aktif', 'menunggu_konfirmasi', 'terpenuhi', 'dihapus') NOT NULL DEFAULT 'aktif',
    FOREIGN KEY (pemohon) REFERENCES user(username)
);

-- ------------------------------------------------------------
-- Tabel tawaran — penawaran harga dari Penawar ke Wishlist Pemohon.
-- id_buku opsional (boleh menawarkan buku yang sudah tayang atau langsung).
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tawaran (
    id_tawaran      INT AUTO_INCREMENT PRIMARY KEY,
    id_wishlist     INT NOT NULL,
    penawar         VARCHAR(30) NOT NULL,
    id_buku         INT NULL,
    harga_tawaran   DOUBLE NOT NULL,
    catatan         VARCHAR(255),
    tanggal_tawaran DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status          ENUM('menunggu', 'diterima', 'ditolak') NOT NULL DEFAULT 'menunggu',
    FOREIGN KEY (id_wishlist) REFERENCES wishlist(id_wishlist),
    FOREIGN KEY (penawar)     REFERENCES user(username),
    FOREIGN KEY (id_buku)     REFERENCES buku(id_buku)
);

-- ------------------------------------------------------------
-- Tabel peminjaman — peminjaman gratis jangka pendek (maksimal 14 hari).
-- Memerlukan persetujuan Pemilik (menunggu -> disetujui/ditolak -> selesai).
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS peminjaman (
    id_peminjaman     INT AUTO_INCREMENT PRIMARY KEY,
    id_buku           INT NOT NULL,
    peminjam          VARCHAR(30) NOT NULL,
    pemilik           VARCHAR(30) NOT NULL,
    tgl_pinjam        DATE NOT NULL,
    tgl_kembali       DATE NOT NULL,
    catatan           VARCHAR(255),
    status            ENUM('menunggu', 'disetujui', 'ditolak', 'selesai') NOT NULL DEFAULT 'menunggu',
    tanggal_pengajuan DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_buku)  REFERENCES buku(id_buku),
    FOREIGN KEY (peminjam) REFERENCES user(username),
    FOREIGN KEY (pemilik)  REFERENCES user(username)
);

-- ------------------------------------------------------------
-- Tabel transaksi — konfirmasi COD dua tahap (menunggu_konfirmasi ->
-- selesai / dibatalkan) dengan batas konfirmasi 48 jam.
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS transaksi (
    id_transaksi      INT AUTO_INCREMENT PRIMARY KEY,
    id_buku           INT NULL,
    id_tawaran        INT NULL,
    pembeli           VARCHAR(30) NOT NULL,
    pemilik           VARCHAR(30) NOT NULL,
    harga             DOUBLE NOT NULL,
    status            ENUM('menunggu_konfirmasi', 'selesai', 'dibatalkan') NOT NULL DEFAULT 'menunggu_konfirmasi',
    tanggal_transaksi DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    batas_konfirmasi  DATETIME NOT NULL,
    tanggal_selesai   DATETIME NULL,
    FOREIGN KEY (id_buku)    REFERENCES buku(id_buku),
    FOREIGN KEY (id_tawaran) REFERENCES tawaran(id_tawaran),
    FOREIGN KEY (pembeli)    REFERENCES user(username),
    FOREIGN KEY (pemilik)    REFERENCES user(username)
);

-- ------------------------------------------------------------
-- Tabel laporan — pelaporan buku / user bermasalah oleh Mahasiswa
-- untuk ditindaklanjuti Admin (menunggu -> diproses -> selesai).
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS laporan (
    id_laporan        INT AUTO_INCREMENT PRIMARY KEY,
    username_pelapor  VARCHAR(30) NOT NULL,
    jenis_terlapor    ENUM('buku', 'user') NOT NULL,
    id_buku           INT NULL,
    username_terlapor VARCHAR(30) NULL,
    alasan            VARCHAR(255) NOT NULL,
    status            ENUM('menunggu', 'diproses', 'selesai') NOT NULL DEFAULT 'menunggu',
    tindakan          VARCHAR(255),
    tanggal_lapor     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (username_pelapor)  REFERENCES user(username),
    FOREIGN KEY (id_buku)           REFERENCES buku(id_buku),
    FOREIGN KEY (username_terlapor) REFERENCES user(username)
);
