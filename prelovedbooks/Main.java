package prelovedbooks;

import java.time.LocalDate;

/**
 * Main — demo konsol model domain (TANPA database).
 *
 * Menunjukkan keselarasan model terbaru:
 * - Polimorfisme User (Mahasiswa & Admin)
 * - Buku dengan Pemilik wajib, int semester, kategori MK, dan mode penawaran
 * - Open Wishlist (Pemohon) + Tawaran (Penawar)
 * - Peminjaman gratis maksimal 14 hari
 * - Laporan moderasi (menunggu -> diproses -> selesai + tindakan)
 */
public class Main {

    public static void main(String[] args) {
        // 1. Mahasiswa (Pemilik, Pemohon, Penawar) & Admin
        Mahasiswa pemilik = new Mahasiswa("jake_it", "Jake",
                "081200001111", "jake@usu.ac.id", "231402115");
        Mahasiswa pemohon = new Mahasiswa("siti_ti", "Siti",
                "081200002222", "siti@usu.ac.id", "251402001");
        Admin admin = new Admin("admin01", "Admin Utama",
                "081200000000", "admin@usu.ac.id");

        pemilik.getDetailProfile();
        System.out.println();
        admin.getDetailProfile();
        System.out.println();

        // 2. Objek Buku — pemilik wajib, semester int, mode penawaran
        Buku buku = new Buku("Java How to Program", "Budi Santoyo, M.Kom.",
                "Pemrograman Berorientasi Objek", 2, "umum", "keduanya",
                60000, "Buku Teks", pemilik);
        buku.getDetailBuku();
        System.out.println();

        // 3. Wishlist terbuka oleh Pemohon + Tawaran oleh Pemilik/Penawar
        Wishlist wl = new Wishlist(pemohon, "Pendidikan Kewarganegaraan",
                "Kewarganegaraan", "Dr. Andi", 1, LocalDate.now().toString());
        Tawaran tawaran = new Tawaran(wl, pemilik, null, 45000, "Kondisi mulus 90%");
        System.out.println("Wishlist oleh " + wl.getPemohon().getName()
                + " -> Tawaran dari " + tawaran.getPenawar().getName()
                + " seharga Rp" + tawaran.getHargaTawaran());

        // 4. Peminjaman gratis (valid <= 14 hari vs ditolak > 14 hari)
        Peminjaman pinjam = new Peminjaman(buku, pemohon, LocalDate.now(),
                LocalDate.now().plusDays(7), "Untuk UTS");
        System.out.println("Pengajuan pinjam status: " + pinjam.getStatus());

        try {
            new Peminjaman(buku, pemohon, LocalDate.now(),
                    LocalDate.now().plusDays(20), "Terlalu lama");
        } catch (IllegalArgumentException e) {
            System.out.println("Validasi 14 hari terjaga: " + e.getMessage());
        }

        // 5. Laporan & alur status Admin
        Laporan lap = new Laporan(pemohon, "buku", buku, null,
                "Deskripsi tidak sesuai", LocalDate.now().toString());
        lap.tandaiDiproses();
        lap.tandaiSelesai("Buku diperiksa admin");
        System.out.println(lap.getRingkasan() + " | Tindakan: " + lap.getTindakan());

        // 6. Penjagaan constructor null pemilik / pemohon / self-report
        try {
            new Buku("Buku Tanpa Pemilik", "-", "-", 1, 10000, null, null);
        } catch (IllegalArgumentException e) {
            System.out.println("Terjaga oleh Buku: " + e.getMessage());
        }
        try {
            new Wishlist(null, "Algoritma", "SDA", "-", 3, "2026-11-16");
        } catch (IllegalArgumentException e) {
            System.out.println("Terjaga oleh Wishlist: " + e.getMessage());
        }
        try {
            new Laporan(pemilik, "buku", buku, null, "Tes", "2026-11-16");
        } catch (IllegalArgumentException e) {
            System.out.println("Terjaga oleh Laporan: " + e.getMessage());
        }
    }
}
