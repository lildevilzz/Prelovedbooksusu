package prelovedbooks;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Class Wishlist — permintaan buku terbuka (want-to-buy) milik Pemohon (Mahasiswa).
 *
 * Sesuai kesepakatan desain terbaru, permintaan Wishlist tidak terikat
 * pada satu id_buku katalog; Penawar dapat mengirimkan Tawaran harga dan buku.
 */
public class Wishlist {

    public static final Set<String> STATUS_VALID = new HashSet<>(
            Arrays.asList("aktif", "menunggu_konfirmasi", "terpenuhi", "dihapus"));

    private int idWishlist;
    private Mahasiswa pemohon;
    private String judul;
    private String mataKuliah;
    private String namaDosen;
    private int semester;
    private String tanggalDitambahkan;
    private String status;

    /** Constructor untuk permintaan wishlist baru. */
    public Wishlist(Mahasiswa pemohon, String judul, String mataKuliah,
                    String namaDosen, int semester, String tanggalDitambahkan) {
        this(0, pemohon, judul, mataKuliah, namaDosen, semester, tanggalDitambahkan, "aktif");
    }

    /** Constructor lengkap (dipakai saat membaca data dari database). */
    public Wishlist(int idWishlist, Mahasiswa pemohon, String judul, String mataKuliah,
                    String namaDosen, int semester, String tanggalDitambahkan, String status) {
        if (pemohon == null) {
            throw new IllegalArgumentException(
                    "Wishlist wajib punya pemohon (Mahasiswa) saat object dibuat.");
        }
        if (judul == null || judul.trim().isEmpty()) {
            throw new IllegalArgumentException("Judul buku yang diinginkan wajib diisi.");
        }
        if (mataKuliah == null || mataKuliah.trim().isEmpty()) {
            throw new IllegalArgumentException("Mata kuliah wishlist wajib diisi.");
        }
        if (semester < 0 || semester > 8) {
            throw new IllegalArgumentException("Semester wishlist harus antara 0 sampai 8.");
        }

        String normStatus = (status == null || status.trim().isEmpty())
                ? "aktif" : status.trim().toLowerCase();
        if (!STATUS_VALID.contains(normStatus)) {
            throw new IllegalArgumentException("Status wishlist tidak valid: " + status);
        }

        this.idWishlist = idWishlist;
        this.pemohon = pemohon;
        this.judul = judul.trim();
        this.mataKuliah = mataKuliah.trim();
        this.namaDosen = namaDosen == null ? "" : namaDosen.trim();
        this.semester = semester;
        this.tanggalDitambahkan = (tanggalDitambahkan == null || tanggalDitambahkan.trim().isEmpty())
                ? LocalDate.now().toString() : tanggalDitambahkan.trim();
        this.status = normStatus;
    }

    // ---------- operasi JDBC wishlist ----------

    /** Menyimpan permintaan wishlist baru ke database. */
    public static boolean buatWishlist(Wishlist wl) {
        if (wl == null) return false;
        String sql = "INSERT INTO wishlist (pemohon, judul, mata_kuliah, nama_dosen, semester, tanggal, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, 'aktif')";
        try (Connection c = Koneksi.newConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, wl.getPemohon().getUsername());
            ps.setString(2, wl.getJudul());
            ps.setString(3, wl.getMataKuliah());
            ps.setString(4, wl.getNamaDosen().isEmpty() ? null : wl.getNamaDosen());
            ps.setInt(5, wl.getSemester());
            ps.setDate(6, Date.valueOf(wl.getTanggalDitambahkan()));
            if (ps.executeUpdate() > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        wl.idWishlist = keys.getInt(1);
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[Wishlist.buatWishlist] " + e.getMessage());
        }
        return false;
    }

    /**
     * Menerima tawaran pada wishlist: membuat Transaksi COD menunggu_konfirmasi,
     * menandai tawaran diterima, dan menahan wishlist hingga COD dikonfirmasi Penawar.
     */
    public static String terimaTawaran(int idTawaran, Mahasiswa pemohon) {
        return Transaksi.buatDariTawaran(pemohon, idTawaran);
    }

    /** Menolak satu tawaran yang masih berstatus 'menunggu'. */
    public static String tolakTawaran(int idTawaran, Mahasiswa pemohon) {
        if (pemohon == null) return "Pemohon tidak valid.";
        String cekSql = "SELECT w.pemohon, t.status FROM tawaran t "
                + "JOIN wishlist w ON t.id_wishlist = w.id_wishlist "
                + "WHERE t.id_tawaran = ?";
        try (Connection c = Koneksi.newConnection()) {
            try (PreparedStatement ps = c.prepareStatement(cekSql)) {
                ps.setInt(1, idTawaran);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return "Tawaran tidak ditemukan.";
                    }
                    if (!pemohon.getUsername().equals(rs.getString("pemohon"))) {
                        return "Hanya pemohon wishlist yang dapat menolak tawaran ini.";
                    }
                    if (!"menunggu".equals(rs.getString("status"))) {
                        return "Tawaran sudah diproses sebelumnya.";
                    }
                }
            }
            try (PreparedStatement upd = c.prepareStatement(
                    "UPDATE tawaran SET status = 'ditolak' WHERE id_tawaran = ?")) {
                upd.setInt(1, idTawaran);
                upd.executeUpdate();
            }
            return "OK";
        } catch (SQLException e) {
            return "Gagal menolak tawaran: " + e.getMessage();
        }
    }

    /**
     * Soft-delete wishlist ('dihapus') oleh Pemohon.
     * Ditolak apabila masih ada tawaran berstatus 'menunggu' atau 'diterima'.
     */
    public static String hapusWishlist(int idWishlist, Mahasiswa pemohon) {
        if (pemohon == null) return "Pemohon tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                Transaksi.kadaluwarsaOtomatis(c);

                String cekWl = "SELECT pemohon, status FROM wishlist WHERE id_wishlist = ? FOR UPDATE";
                try (PreparedStatement ps = c.prepareStatement(cekWl)) {
                    ps.setInt(1, idWishlist);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            return "Wishlist tidak ditemukan.";
                        }
                        if (!pemohon.getUsername().equals(rs.getString("pemohon"))) {
                            c.rollback();
                            return "Bukan wishlist milik Anda.";
                        }
                        if (!"aktif".equals(rs.getString("status"))) {
                            c.rollback();
                            return "Wishlist berstatus '" + rs.getString("status") + "' tidak dapat dihapus.";
                        }
                    }
                }

                String cekTawaran = "SELECT COUNT(*) FROM tawaran "
                        + "WHERE id_wishlist = ? AND status IN ('menunggu', 'diterima')";
                try (PreparedStatement ps = c.prepareStatement(cekTawaran)) {
                    ps.setInt(1, idWishlist);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            c.rollback();
                            return "Wishlist tidak bisa dihapus selama masih ada tawaran menunggu atau diterima.";
                        }
                    }
                }

                try (PreparedStatement upd = c.prepareStatement(
                        "UPDATE wishlist SET status = 'dihapus' WHERE id_wishlist = ?")) {
                    upd.setInt(1, idWishlist);
                    upd.executeUpdate();
                }

                c.commit();
                return "OK";
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            return "Gagal menghapus wishlist: " + e.getMessage();
        }
    }

    /** Mengambil seluruh wishlist aktif milik pemohon tertentu. */
    public static List<Wishlist> daftarMilikPemohon(String usernamePemohon) {
        String sql = "SELECT w.* FROM wishlist w WHERE w.pemohon = ? AND w.status <> 'dihapus' "
                + "ORDER BY w.id_wishlist DESC";
        return jalankanQueryDaftar(sql, usernamePemohon);
    }

    /** Mengambil wishlist aktif dari mahasiswa lain agar bisa dikirimkan tawaran. */
    public static List<Wishlist> daftarTerbukaUntukPenawar(String usernamePenawar) {
        String sql = "SELECT w.* FROM wishlist w "
                + "JOIN user u ON w.pemohon = u.username "
                + "WHERE w.status = 'aktif' AND u.status_akun = 'aktif' AND w.pemohon <> ? "
                + "ORDER BY w.id_wishlist DESC";
        return jalankanQueryDaftar(sql, usernamePenawar);
    }

    private static List<Wishlist> jalankanQueryDaftar(String sql, String param) {
        List<Wishlist> daftar = new ArrayList<>();
        try (Connection c = Koneksi.newConnection()) {
            Transaksi.kadaluwarsaOtomatis(c);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, param);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        daftar.add(petakan(c, rs));
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[Wishlist.daftar] " + e.getMessage());
        }
        return daftar;
    }

    public static Wishlist cariDariId(Connection c, int idWishlist) throws SQLException {
        String sql = "SELECT * FROM wishlist WHERE id_wishlist = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idWishlist);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return petakan(c, rs);
                }
            }
        }
        return null;
    }

    public static Wishlist petakan(Connection c, ResultSet rs) throws SQLException {
        String usernamePemohon = rs.getString("pemohon");
        Mahasiswa pemohon = Mahasiswa.muatDariDb(c, usernamePemohon);
        if (pemohon == null) {
            pemohon = new Mahasiswa(usernamePemohon, usernamePemohon, "-", "-", "-");
        }
        Date tgl = rs.getDate("tanggal");
        return new Wishlist(
                rs.getInt("id_wishlist"),
                pemohon,
                rs.getString("judul"),
                rs.getString("mata_kuliah"),
                rs.getString("nama_dosen"),
                rs.getInt("semester"),
                tgl == null ? LocalDate.now().toString() : tgl.toString(),
                rs.getString("status")
        );
    }

    // ---------- getter & setter ----------

    public int getIdWishlist() { return idWishlist; }
    public void setIdWishlist(int idWishlist) { this.idWishlist = idWishlist; }
    public Mahasiswa getPemohon() { return pemohon; }
    public String getJudul() { return judul; }
    public String getMataKuliah() { return mataKuliah; }
    public String getNamaDosen() { return namaDosen; }
    public int getSemester() { return semester; }
    public String getTanggalDitambahkan() { return tanggalDitambahkan; }
    public String getStatus() { return status; }
}
