# Preloved Books USU

Aplikasi desktop Java Swing + MySQL/MariaDB untuk jual-beli, peminjaman jangka pendek, permintaan buku (*wishlist*), dan moderasi buku bekas mata kuliah di lingkungan Universitas Sumatera Utara (USU), dibangun untuk **Tugas Besar Pemrograman Berorientasi Objek Lanjutan (PBOL) — Kelompok 7**.

## Aturan Domain Utama

- **Cakupan Mata Kuliah USU**: Mendukung seluruh mata kuliah USU (`mata_kuliah`), dengan tag opsional `kategori_mk` (`umum`, `mkwk`, `mkwu`) dan `int semester` (`1–8`, atau `0` untuk umum).
- **Mode Penawaran & Siklus Status Buku**: Setiap `Buku` dimiliki oleh `Pemilik` (`Mahasiswa`), dapat ditawarkan dalam mode `jual`, `pinjam`, atau `keduanya`, dan bergerak melalui status `tersedia`, `dipesan`, `dipinjam`, `terjual`, dan `dihapus`. `Pemilik` dapat mengubah atau menarik listing (`tarikBuku`) selama berstatus `tersedia`.
- **Peminjaman (`Peminjaman`)**: Peminjaman gratis jangka pendek (`1–14` hari) yang memerlukan persetujuan `Pemilik` (`menunggu` → `disetujui` / `ditolak` → `selesai`). Menyetujui pinjaman mengunci status buku menjadi `dipinjam` dan otomatis menolak antrean pengajuan lain; pengembalian mengembalikan status buku ke `tersedia`.
- **Wishlist & Penawaran (`Tawaran`)**: `Pemohon` membuat permintaan `Wishlist` terbuka; `Mahasiswa` lain (`Penawar`) dapat mengirim `Tawaran` harga (opsional disertai `Buku` dari katalog). `Wishlist` tidak dapat dihapus selama masih ada tawaran berstatus `menunggu` atau `diterima`.
- **Pembelian (`Transaksi`)**: Membeli buku atau menerima `Tawaran` membuat transaksi berstatus `menunggu_konfirmasi` dengan batas waktu 48 jam (`batas_konfirmasi`, dicek otomatis secara *lazy* saat memuat katalog/transaksi) dan mengunci `Buku` terkait sebagai `dipesan`. Pembeli maupun penjual dapat membatalkan selama masih menunggu; hanya penjual (`Pemilik` / `Penawar`) yang mengonfirmasi COD selesai (`selesai` / `terjual`).
- **Moderasi (`Laporan`)**: Mahasiswa dapat melaporkan buku atau akun bermasalah (`menunggu` → `diproses` → `selesai` dengan `tindakan` wajib, tanpa duplikat laporan aktif dari pelapor dan target yang sama). Tindakan Admin memakai *soft-delete* (`nonaktif` / `dihapus`).
- **Autentikasi & Batasan Akademik**: Pendaftaran publik pada `Register` hanya untuk `Mahasiswa` (validasi `nim` numerik unik dan format email memuat `@`). Akun `Admin` hanya dibuat lewat *seed* SQL pada `schema.sql`. Password disimpan dalam bentuk *plaintext* demi kesederhanaan prototype lokal tugas besar.

## Struktur Proyek

```text
.
├── README.md
├── .gitignore
├── schema.sql
├── setup-local-user.sql
├── db.local.properties.example
├── Java_PrelovedBooks_USU.iml
├── lib/
│   ├── mariadb-java-client-3.5.2.jar
│   └── mysql-connector-j-8.2.0.jar
└── prelovedbooks/                  # Package Java: prelovedbooks
    ├── User.java                   # Class abstract induk (abstraksi & status akun)
    ├── Mahasiswa.java              # Aktor mahasiswa (overloading cariBuku, jual/edit/tarik, beli, pinjam, wishlist)
    ├── Admin.java                  # Aktor moderator (proses/selesaikan laporan, soft-delete user & buku)
    ├── Buku.java                   # Model listing buku & pemetaan JDBC
    ├── Wishlist.java               # Model permintaan wishlist terbuka & tanggapan tawaran
    ├── Tawaran.java                # Model penawaran harga/buku dari Penawar ke Wishlist
    ├── Peminjaman.java             # Alur peminjaman gratis maksimal 14 hari
    ├── Transaksi.java              # Transaksi COD dua tahap & kadaluwarsa otomatis 48 jam
    ├── Laporan.java                # Model pelaporan moderasi & kueri JDBC
    ├── Koneksi.java                # Konfigurasi koneksi JDBC (env var / db.local.properties / default)
    ├── UiTheme.java                # Token desain, palet warna, tipografi, dan ikon vektor Swing
    ├── UiComponents.java           # Pustaka komponen UI Swing (tabel, tombol, kartu, banner, dialog)
    ├── Login.java                  # GUI Login (titik masuk aplikasi GUI)
    ├── Register.java               # GUI Pendaftaran khusus Mahasiswa
    ├── HomeMahasiswa.java          # Dashboard GUI Swing Mahasiswa
    ├── HomeAdmin.java              # Dashboard GUI Swing Admin
    └── Main.java                   # Demo konsol model domain (tanpa database)
```

## Panduan Instalasi & Menjalankan

### Prasyarat

- **Java Development Kit (JDK)** versi 8 atau lebih baru (`javac` dan `java` tersedia di `PATH`)
- **MySQL** atau **MariaDB** aktif di `localhost:3306` *(wajib untuk aplikasi GUI; tidak diperlukan untuk demo konsol `Main`)*
- Driver JDBC sudah tersedia di folder `lib/`:
  - `lib/mariadb-java-client-3.5.2.jar` (untuk MariaDB)
  - `lib/mysql-connector-j-8.2.0.jar` (untuk MySQL / XAMPP)

### 1. Pengaturan Database

1. Jalankan layanan MySQL atau MariaDB lokal Anda.
2. Import [schema.sql](schema.sql) untuk membuat database `prelovedbooks`, seluruh tabel, serta akun awal Admin:
   ```bash
   mysql -u root -p < schema.sql
   ```
   > **Catatan:** Jika Anda sudah memiliki database `prelovedbooks` versi lama, jalankan `DROP DATABASE IF EXISTS prelovedbooks;` di MySQL/MariaDB terlebih dahulu sebelum mengimport ulang `schema.sql`.
3. **(Opsional — disarankan untuk MariaDB lokal)** Jika ingin memakai akun database lokal selain `root`, jalankan [setup-local-user.sql](setup-local-user.sql) untuk membuat user `preloved_dev` (`preloved123`), lalu salin [db.local.properties.example](db.local.properties.example) menjadi `db.local.properties` (sudah masuk `.gitignore` agar kredensial lokal tidak ikut ter-commit).

   Urutan prioritas konfigurasi pada [Koneksi.java](prelovedbooks/Koneksi.java):
   1. *Environment variables*: `PRELOVED_DB_URL` / `DB_URL`, `PRELOVED_DB_USER` / `DB_USER`, `PRELOVED_DB_PASSWORD` / `DB_PASSWORD`
   2. File lokal `db.local.properties` (di direktori proyek atau parent directory)
   3. Nilai bawaan: `jdbc:mysql://localhost:3306/prelovedbooks`, user `root`, password kosong (`""`)

### 2. Pengaturan IDE

- **IntelliJ IDEA**: Buka folder proyek yang memuat [Java_PrelovedBooks_USU.iml](Java_PrelovedBooks_USU.iml). Kedua driver JDBC di folder `lib/` sudah terdaftar otomatis sebagai *module library*.
- **NetBeans**: Jika membuka sebagai proyek baru, klik kanan **Libraries → Add JAR/Folder**, lalu pilih JAR yang sesuai di folder `lib/`.

### 3. Kompilasi dan Menjalankan Aplikasi

#### Opsi A: Demo Konsol Model Domain (Tanpa Database)

Mengompilasi seluruh class dan menjalankan `prelovedbooks.Main` untuk menguji polimorfisme OOP, validasi batas pinjam 14 hari, perubahan status `Laporan`, dan penjagaan constructor tanpa database:

- **Windows (PowerShell)**:
  ```powershell
  mkdir out -Force | Out-Null
  javac -encoding UTF-8 -d out prelovedbooks\*.java
  java -cp out prelovedbooks.Main
  ```
- **Linux / macOS / Git Bash**:
  ```bash
  mkdir -p out
  javac -encoding UTF-8 -d out prelovedbooks/*.java
  java -cp out prelovedbooks.Main
  ```

#### Opsi B: Aplikasi GUI Swing Lengkap (Dengan MySQL / MariaDB)

Pastikan database aktif, [schema.sql](schema.sql) sudah diimport, dan `db.local.properties` sudah disesuaikan bila perlu, lalu sertakan driver JDBC dari `lib/` pada *classpath*:

- **Windows (PowerShell)**:
  ```powershell
  mkdir out -Force | Out-Null
  javac -encoding UTF-8 -d out prelovedbooks\*.java
  java -cp "out;lib\*" prelovedbooks.Login
  ```
- **Linux / macOS / Git Bash**:
  ```bash
  mkdir -p out
  javac -encoding UTF-8 -d out prelovedbooks/*.java
  java -cp "out:lib/*" prelovedbooks.Login
  ```

### Akun Bawaan (Seed)

- **Admin (otomatis dibuat oleh `schema.sql`)**: username `admin01`, password `admin123`
- **Mahasiswa**: klik tombol **Daftar Mahasiswa** pada halaman Login untuk mendaftarkan akun baru.
