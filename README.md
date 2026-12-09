# Preloved Books USU

Aplikasi desktop berbasis **Java Swing + MySQL/MariaDB** untuk jual-beli, peminjaman jangka pendek, permintaan buku (*wishlist*), dan moderasi buku bekas mata kuliah di lingkungan **Universitas Sumatera Utara (USU)**.

Proyek ini dikembangkan untuk **Tugas Besar Pemrograman Berorientasi Objek Lanjutan (PBOL) — Kelompok 7**.

---

## Fitur Aplikasi

### 1. Autentikasi & Manajemen Akun
- **Registrasi Mahasiswa (`Register.java`)**: Pendaftaran akun khusus `Mahasiswa` melalui GUI dengan validasi `NIM` dan format email (`@`).
- **Login Multi-Peran (`Login.java`)**: Titik masuk aplikasi GUI yang mengarahkan pengguna ke dashboard sesuai peran (`Mahasiswa` atau `Admin`). Akun `Admin` disiapkan melalui *seed* SQL. *(Catatan: password masih disimpan dalam bentuk plaintext untuk kebutuhan prototipe lokal).*
- **Profil Mahasiswa (`Mahasiswa.java`)**: Pengelolaan data profil termasuk pembaruan `NIM` (`updateNim`) dan pengecekan status keaktifan akun (`aktif` / `nonaktif`).

### 2. Katalog, Penawaran & Pencarian Buku (`Buku.java`, `Mahasiswa.java`, `HomeMahasiswa.java`)
- **Cakupan Mata Kuliah USU**: Setiap buku wajib mencantumkan `mata_kuliah`, `kategori_mk` (`umum`, `mkwk`, `mkwu`), dan `semester` (`1–8`, atau `0` untuk umum/lintas semester).
- **Mode Penawaran Fleksibel**: Pemilik buku dapat memilih mode `jual`, `pinjam`, atau `keduanya`.
- **Manajemen Listing Buku**: Mahasiswa dapat menambah buku (`jualBuku`), mengubah detail (`editBuku`), melihat daftar buku milik sendiri (`daftarBukuMilikSendiri`), dan menarik buku dari katalog (`tarikBuku` menggunakan *soft delete* ke status `dihapus`).
- **Pencarian Buku**: Mendukung pencarian berdasarkan kata kunci saja maupun kombinasi kata kunci dan semester.
- **Siklus Status Buku**: `tersedia` → `dipesan` → `dipinjam` / `terjual` → `dihapus`.

### 3. Peminjaman Jangka Pendek (`Peminjaman.java`)
- **Gratis Maksimal 14 Hari**: Mahasiswa dapat meminjam buku berstatus `pinjam` atau `keduanya` secara gratis dengan batas durasi `1–14 hari` (`MAKS_DURASI_HARI = 14`).
- **Persetujuan Pemilik**: Pengajuan peminjaman mengikuti alur status `menunggu` → `disetujui` / `ditolak` → `selesai`.

### 4. Wishlist & Penawaran Harga/Buku (`Wishlist.java`, `Tawaran.java`)
- **Permintaan Terbuka (*Wishlist*)**: `Pemohon` dapat membuat permintaan buku yang sedang dicari.
- **Pengajuan Penawaran (`Tawaran`)**: `Penawar` dapat mengajukan buku atau penawaran terhadap *wishlist* yang tersedia, yang kemudian dapat diterima untuk diproses menjadi transaksi.

### 5. Transaksi Pembelian COD Dua Tahap (`Transaksi.java`)
- **Pembelian Langsung & via Tawaran**: Mendukung transaksi langsung dari katalog `Buku` maupun dari penerimaan `Tawaran`.
- **Batas Konfirmasi 48 Jam**: Transaksi masuk ke status `menunggu_konfirmasi` dengan batas waktu `48 jam` (`BATAS_KONFIRMASI_JAM = 48`), dan status buku otomatis berubah menjadi `dipesan`.
- **Konfirmasi Dua Pihak**: Jika pembeli dan pemilik sama-sama mengonfirmasi COD selesai, status transaksi menjadi `selesai` dan buku berubah menjadi `terjual` (atau `dibatalkan` jika batal).

### 6. Moderasi & Dashboard Admin (`Admin.java`, `Laporan.java`, `HomeAdmin.java`)
- **Pelaporan Masalah (`Laporan`)**: Pengguna dapat melaporkan buku atau pengguna lain dengan alur status `menunggu` → `diproses` → `selesai`.
- **Tindakan Moderasi**: Admin dapat meninjau laporan, menonaktifkan akun bermasalah (`nonaktif`), serta melakukan *soft delete* pada listing buku (`dihapus`).

### 7. Demo Konsol Model Domain (`Main.java`)
- Menyediakan titik masuk berbasis konsol untuk menguji model domain (`User`, `Mahasiswa`, `Admin`, `Buku`, `Peminjaman`, `Transaksi`) dan demonstrasi polimorfisme tanpa memerlukan koneksi database.

---

## Penerapan Konsep OOP & Pemetaan Fitur

Seluruh arsitektur inti berada di dalam package `prelovedbooks/` dengan pemetaan penerapan konsep OOP sebagai berikut:

| Konsep OOP | Implementasi di Kode | Diterapkan pada Fitur / File |
| :--- | :--- | :--- |
| **Abstraction** | Kelas abstrak `public abstract class User` dengan dua *abstract method*: `getDetailProfile()` dan `getRingkasanProfile()`. | **Manajemen Pengguna & Profil** (`User.java`) — memaksa setiap turunan peran memiliki representasi profilnya sendiri. |
| **Inheritance** | `Mahasiswa extends User` (menambah atribut `nim` dan konstanta `ROLE = "mahasiswa"`) dan `Admin extends User` (menambah kapabilitas moderasi). Komponen GUI juga mewarisi kelas Swing (`JFrame`, `JPanel`). | **Sistem Multi-Peran & GUI** (`Mahasiswa.java`, `Admin.java`, `Login.java`, `Register.java`, `HomeMahasiswa.java`, `HomeAdmin.java`, `UiComponents.java`). |
| **Encapsulation** | Atribut `protected` pada `User` dan atribut terenkapsulasi pada model domain dengan akses *getter/setter* serta validasi konstanta (`KATEGORI_VALID`, `MODE_VALID`, `STATUS_VALID`, `MAKS_DURASI_HARI = 14`, `BATAS_KONFIRMASI_JAM = 48`). | **Profil, Katalog Buku, Peminjaman & Transaksi** (`User.java`, `Buku.java`, `Peminjaman.java`, `Transaksi.java`) — menjaga integritas aturan bisnis (misalnya batas pinjam 14 hari & COD 48 jam). |
| **Polymorphism (Overriding)** | `Mahasiswa` dan `Admin` meng-*override* `getDetailProfile()` dan `getRingkasanProfile()`. Pada `Main.java`, objek `Mahasiswa` dan `Admin` disimpan ke dalam referensi bertipe `User` (`List<User>`) dan dipanggil secara polimorfik. | **Tampilan Profil & Demo Konsol** (`Mahasiswa.java`, `Admin.java`, `Main.java`). |
| **Overloading (Constructor & Method)** | **Constructor Overloading** di `User.java` (konstruktor 4 parameter dengan `statusAkun = "aktif"` default, dan konstruktor 5 parameter dengan normalisasi status). **Method Overloading** di `Mahasiswa.java`: `cariBuku(String keyword)` dan `cariBuku(String keyword, int semester)`. | **Inisialisasi Akun & Fitur Pencarian Buku** (`User.java`, `Mahasiswa.java`). |
| **Composition / Aggregation** | Objek domain saling terhubung sebagai referensi objek: `Buku` memiliki `Mahasiswa pemilik`; `Peminjaman` menghubungkan `Buku`, `Mahasiswa peminjam`, dan `Mahasiswa pemilik`; `Transaksi` menghubungkan `Buku`/`Tawaran`, `Mahasiswa pembeli`, dan `Mahasiswa pemilik`. | **Listing Buku, Peminjaman & Transaksi COD** (`Buku.java`, `Peminjaman.java`, `Transaksi.java`, `Tawaran.java`, `Wishlist.java`, `Laporan.java`). |

---

## Struktur Proyek

```text
Prelovedbooksusu/
├── lib/
│   ├── mariadb-java-client-3.5.2.jar
│   └── mysql-connector-j-8.2.0.jar
├── prelovedbooks/
│   ├── Admin.java            # Subclass User untuk moderator
│   ├── Buku.java             # Model listing buku & validasi status/kategori
│   ├── HomeAdmin.java        # Dashboard GUI Swing Admin
│   ├── HomeMahasiswa.java    # Dashboard GUI Swing Mahasiswa
│   ├── Koneksi.java          # Konfigurasi koneksi JDBC MySQL/MariaDB
│   ├── Laporan.java          # Model laporan moderasi & kueri JDBC
│   ├── Login.java            # GUI Login (entry point aplikasi GUI)
│   ├── Mahasiswa.java        # Subclass User untuk mahasiswa
│   ├── Main.java             # Demo konsol model domain & polimorfisme
│   ├── Peminjaman.java       # Model peminjaman gratis (maks. 14 hari)
│   ├── Register.java         # GUI Pendaftaran khusus Mahasiswa
│   ├── Tawaran.java          # Model penawaran terhadap Wishlist
│   ├── Transaksi.java        # Model transaksi COD (batas konfirmasi 48 jam)
│   ├── UiComponents.java     # Komponen UI Swing kustom
│   ├── UiTheme.java          # Palet warna, tipografi, dan ikon vektor
│   ├── User.java             # Abstract superclass pengguna
│   └── Wishlist.java         # Model permintaan wishlist terbuka
├── db.local.properties.example
├── Java_PrelovedBooks_USU.iml
├── README.md
├── schema.sql
└── setup-local-user.sql
```

---

## Prasyarat & Instalasi Database

### Prasyarat
- **Java Development Kit (JDK)** (disarankan JDK 17 atau lebih baru)
- **MySQL** atau **MariaDB**
- Driver JDBC yang sudah tersedia di folder `lib/` (`mariadb-java-client-3.5.2.jar` / `mysql-connector-j-8.2.0.jar`)

### Langkah Setup Database
1. Jalankan layanan MySQL/MariaDB lokal Anda.
2. Impor skema database menggunakan `schema.sql` dan konfigurasi pengguna lokal dari `setup-local-user.sql`.
3. Salin file `db.local.properties.example` menjadi `db.local.properties`, lalu sesuaikan kredensial koneksi database (`url`, `user`, `password`), atau atur melalui *environment variables* sesuai konfigurasi di `Koneksi.java`.

---

## Cara Menjalankan Aplikasi

### 1. Kompilasi Proyek
Jalankan perintah berikut dari direktori root proyek:

**Linux / macOS:**
```bash
mkdir -p out
javac -cp "lib/*:." -d out prelovedbooks/*.java
```

**Windows (PowerShell / CMD):**
```cmd
mkdir out
javac -cp "lib/*;." -d out prelovedbooks\*.java
```

### 2. Menjalankan Aplikasi GUI (Utama)
**Linux / macOS:**
```bash
java -cp "out:lib/*" prelovedbooks.Login
```

**Windows:**
```cmd
java -cp "out;lib/*" prelovedbooks.Login
```

### 3. Menjalankan Demo Konsol OOP (Tanpa Database)
Untuk melihat demonstrasi polimorfisme dan pengujian objek domain tanpa koneksi database:

**Linux / macOS:**
```bash
java -cp "out:lib/*" prelovedbooks.Main
```

**Windows:**
```cmd
java -cp "out;lib/*" prelovedbooks.Main
```
