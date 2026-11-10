package prelovedbooks;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Class Buku — listing buku mata kuliah USU yang ditawarkan oleh Pemilik (Mahasiswa).
 *
 * Mendukung semua mata kuliah USU (dengan tag opsional umum/mkwk/mkwu),
 * semester bertipe int (1-8, atau 0 = umum), mode penawaran (jual/pinjam/keduanya),
 * serta status siklus hidup multi-tahap + soft-delete ('dihapus').
 */
public class Buku {

    public static final Set<String> KATEGORI_VALID =
            new HashSet<>(Arrays.asList("umum", "mkwk", "mkwu"));
    public static final Set<String> MODE_VALID =
            new HashSet<>(Arrays.asList("jual", "pinjam", "keduanya"));
    public static final Set<String> STATUS_VALID =
            new HashSet<>(Arrays.asList("tersedia", "dipesan", "dipinjam", "terjual", "dihapus"));

    private int idBuku;
    private String judul;
    private String namaDosen;
    private String mataKuliah;
    private int semester;
    private String kategoriMk;
    private String modePenawaran;
    private double harga;
    private String tipe;
    private String status;
    private Mahasiswa pemilik;

    /** Constructor ringkas untuk listing jual baru. */
    public Buku(String judul, String namaDosen, String mataKuliah,
                int semester, double harga, String tipe, Mahasiswa pemilik) {
        this(0, judul, namaDosen, mataKuliah, semester, "umum", "jual",
                harga, tipe, "tersedia", pemilik);
    }

    /** Constructor listing baru lengkap dengan kategori MK dan mode penawaran. */
    public Buku(String judul, String namaDosen, String mataKuliah, int semester,
                String kategoriMk, String modePenawaran, double harga,
                String tipe, Mahasiswa pemilik) {
        this(0, judul, namaDosen, mataKuliah, semester, kategoriMk, modePenawaran,
                harga, tipe, "tersedia", pemilik);
    }

    /** Constructor lengkap untuk data dari database. */
    public Buku(int idBuku, String judul, String namaDosen, String mataKuliah,
                int semester, String kategoriMk, String modePenawaran,
                double harga, String tipe, String status, Mahasiswa pemilik) {
        if (pemilik == null) {
            throw new IllegalArgumentException(
                    "Buku wajib punya pemilik (Mahasiswa) saat object dibuat.");
        }
        if (judul == null || judul.trim().isEmpty()) {
            throw new IllegalArgumentException("Judul buku wajib diisi.");
        }
        if (semester < 0 || semester > 8) {
            throw new IllegalArgumentException("Semester harus antara 0 (umum) sampai 8.");
        }
        if (harga < 0) {
            throw new IllegalArgumentException("Harga tidak boleh negatif.");
        }

        String normKategori = normalisasiEnum(kategoriMk, "umum", KATEGORI_VALID, "Kategori MK");
        String normMode = normalisasiEnum(modePenawaran, "jual", MODE_VALID, "Mode penawaran");
        String normStatus = normalisasiEnum(status, "tersedia", STATUS_VALID, "Status buku");

        this.idBuku = idBuku;
        this.judul = judul.trim();
        this.namaDosen = namaDosen == null || namaDosen.trim().isEmpty() ? "-" : namaDosen.trim();
        this.mataKuliah = mataKuliah == null || mataKuliah.trim().isEmpty() ? "-" : mataKuliah.trim();
        this.semester = semester;
        this.kategoriMk = normKategori;
        this.modePenawaran = normMode;
        this.harga = "pinjam".equals(normMode) ? 0 : harga;
        this.tipe = tipe == null ? "" : tipe.trim();
        this.status = normStatus;
        this.pemilik = pemilik;
    }

    private static String normalisasiEnum(String nilai, String defaultNilai,
                                          Set<String> validSet, String label) {
        String hasil = (nilai == null || nilai.trim().isEmpty())
                ? defaultNilai : nilai.trim().toLowerCase();
        if (!validSet.contains(hasil)) {
            throw new IllegalArgumentException(label + " tidak valid: " + nilai);
        }
        return hasil;
    }

    /** Menampilkan detail buku ke console. */
    public void getDetailBuku() {
        System.out.println(getRingkasanDetail());
    }

    /** Ringkasan detail buku untuk ditampilkan pada GUI Detail Buku. */
    public String getRingkasanDetail() {
        String semTeks = semester == 0 ? "Umum" : String.valueOf(semester);
        String hargaTeks = "pinjam".equals(modePenawaran)
                ? "- (Khusus Peminjaman Gratis)"
                : String.format("Rp%,.0f", harga);
        return "ID Buku      : " + (idBuku == 0 ? "-" : idBuku) + "\n"
                + "Judul        : " + judul + "\n"
                + "Mata Kuliah  : " + mataKuliah + " [" + kategoriMk.toUpperCase() + "]\n"
                + "Dosen        : " + namaDosen + "\n"
                + "Semester     : " + semTeks + "\n"
                + "Mode         : " + modePenawaran + "\n"
                + "Harga        : " + hargaTeks + "\n"
                + "Tipe         : " + (tipe.isEmpty() ? "-" : tipe) + "\n"
                + "Status       : " + status + "\n"
                + "Pemilik      : " + pemilik.getName() + " (" + pemilik.getNim() + " / @" + pemilik.getUsername() + ")";
    }

    public boolean isBisaDibeli() {
        return "tersedia".equals(status)
                && ("jual".equals(modePenawaran) || "keduanya".equals(modePenawaran));
    }

    public boolean isBisaDipinjam() {
        return "tersedia".equals(status)
                && ("pinjam".equals(modePenawaran) || "keduanya".equals(modePenawaran));
    }

    public boolean bisaDiubahPemilik() {
        return "tersedia".equals(status);
    }

    // ---------- helper pemetaan JDBC ----------

    public static Buku cariDariId(Connection c, int idBuku) throws SQLException {
        String sql = "SELECT * FROM buku WHERE id_buku = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idBuku);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return petakan(c, rs);
                }
            }
        }
        return null;
    }

    public static Buku petakan(Connection c, ResultSet rs) throws SQLException {
        String usernamePemilik = rs.getString("pemilik");
        Mahasiswa pemilik = Mahasiswa.muatDariDb(c, usernamePemilik);
        if (pemilik == null) {
            pemilik = new Mahasiswa(usernamePemilik, usernamePemilik, "-", "-", "-");
        }
        return new Buku(
                rs.getInt("id_buku"),
                rs.getString("judul"),
                rs.getString("nama_dosen"),
                rs.getString("mata_kuliah"),
                rs.getInt("semester"),
                rs.getString("kategori_mk"),
                rs.getString("mode_penawaran"),
                rs.getDouble("harga"),
                rs.getString("tipe"),
                rs.getString("status"),
                pemilik
        );
    }

    // ---------- getter & setter ----------

    public int getIdBuku() { return idBuku; }
    public void setIdBuku(int idBuku) { this.idBuku = idBuku; }
    public String getJudul() { return judul; }
    public String getNamaDosen() { return namaDosen; }
    public String getMataKuliah() { return mataKuliah; }
    public int getSemester() { return semester; }
    public String getKategoriMk() { return kategoriMk; }
    public String getModePenawaran() { return modePenawaran; }
    public double getHarga() { return harga; }

    public void setHarga(double harga) {
        if (harga >= 0) {
            this.harga = harga;
        }
    }

    public String getTipe() { return tipe; }
    public String getStatus() { return status; }

    public void setStatus(String status) {
        this.status = normalisasiEnum(status, "tersedia", STATUS_VALID, "Status buku");
    }

    public boolean isStatusTerjual() { return "terjual".equals(status); }
    public Mahasiswa getPemilik() { return pemilik; }
}
