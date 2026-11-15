package prelovedbooks;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Class Peminjaman — peminjaman buku gratis jangka pendek (maksimal 14 hari)
 * yang memerlukan persetujuan Pemilik (menunggu -> disetujui/ditolak -> selesai).
 */
public class Peminjaman {

    public static final int MAKS_DURASI_HARI = 14;
    public static final Set<String> STATUS_VALID =
            new HashSet<>(Arrays.asList("menunggu", "disetujui", "ditolak", "selesai"));

    private int idPeminjaman;
    private Buku buku;
    private Mahasiswa peminjam;
    private Mahasiswa pemilik;
    private LocalDate tglPinjam;
    private LocalDate tglKembali;
    private String catatan;
    private String status;
    private String tanggalPengajuan;

    public Peminjaman(Buku buku, Mahasiswa peminjam, LocalDate tglPinjam,
                      LocalDate tglKembali, String catatan) {
        this(0, buku, peminjam, buku == null ? null : buku.getPemilik(),
                tglPinjam, tglKembali, catatan, "menunggu", "-");
    }

    public Peminjaman(int idPeminjaman, Buku buku, Mahasiswa peminjam, Mahasiswa pemilik,
                      LocalDate tglPinjam, LocalDate tglKembali, String catatan,
                      String status, String tanggalPengajuan) {
        if (buku == null || peminjam == null || pemilik == null) {
            throw new IllegalArgumentException("Buku, peminjam, dan pemilik wajib ada.");
        }
        if (peminjam.getUsername().equalsIgnoreCase(pemilik.getUsername())) {
            throw new IllegalArgumentException("Tidak bisa meminjam buku milik sendiri.");
        }
        if (tglPinjam == null || tglKembali == null) {
            throw new IllegalArgumentException("Tanggal pinjam dan tanggal kembali wajib diisi.");
        }
        long durasi = ChronoUnit.DAYS.between(tglPinjam, tglKembali);
        if (durasi < 1) {
            throw new IllegalArgumentException("Tanggal kembali harus setelah tanggal pinjam.");
        }
        if (durasi > MAKS_DURASI_HARI) {
            throw new IllegalArgumentException("Durasi peminjaman melebihi batas maksimal 14 hari.");
        }
        String normStatus = (status == null || status.trim().isEmpty())
                ? "menunggu" : status.trim().toLowerCase();
        if (!STATUS_VALID.contains(normStatus)) {
            throw new IllegalArgumentException("Status peminjaman tidak valid: " + status);
        }

        this.idPeminjaman = idPeminjaman;
        this.buku = buku;
        this.peminjam = peminjam;
        this.pemilik = pemilik;
        this.tglPinjam = tglPinjam;
        this.tglKembali = tglKembali;
        this.catatan = catatan == null ? "" : catatan.trim();
        this.status = normStatus;
        this.tanggalPengajuan = (tanggalPengajuan == null || tanggalPengajuan.trim().isEmpty())
                ? "-" : tanggalPengajuan;
    }

    /** Mengajukan peminjaman baru (status awal: 'menunggu'). */
    public static String ajukan(Peminjaman p) {
        if (p == null) return "Data peminjaman tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            Transaksi.kadaluwarsaOtomatis(c);

            Buku dbBuku = Buku.cariDariId(c, p.getBuku().getIdBuku());
            if (dbBuku == null || !dbBuku.isBisaDipinjam()) {
                return "Buku tidak tersedia untuk dipinjam (cek status & mode penawaran).";
            }

            String cekDup = "SELECT 1 FROM peminjaman WHERE id_buku = ? AND peminjam = ? AND status = 'menunggu'";
            try (PreparedStatement ps = c.prepareStatement(cekDup)) {
                ps.setInt(1, dbBuku.getIdBuku());
                ps.setString(2, p.getPeminjam().getUsername());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return "Pengajuan peminjaman Anda untuk buku ini masih menunggu persetujuan.";
                    }
                }
            }

            String sql = "INSERT INTO peminjaman (id_buku, peminjam, pemilik, tgl_pinjam, tgl_kembali, catatan, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, 'menunggu')";
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, dbBuku.getIdBuku());
                ps.setString(2, p.getPeminjam().getUsername());
                ps.setString(3, dbBuku.getPemilik().getUsername());
                ps.setDate(4, Date.valueOf(p.getTglPinjam()));
                ps.setDate(5, Date.valueOf(p.getTglKembali()));
                ps.setString(6, p.getCatatan());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        p.idPeminjaman = keys.getInt(1);
                    }
                }
            }
            return "OK";
        } catch (SQLException e) {
            return "Gagal mengajukan peminjaman: " + e.getMessage();
        }
    }

    /** Pemilik menyetujui pinjaman: mengunci buku menjadi 'dipinjam' dan menolak antrean lain. */
    public static String setujui(int idPeminjaman, Mahasiswa pemilik) {
        if (pemilik == null) return "Pemilik tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                Transaksi.kadaluwarsaOtomatis(c);

                int idBuku;
                String sqlCek = "SELECT p.id_buku, p.pemilik, p.status AS status_pinjam, b.status AS status_buku, "
                        + "b.mode_penawaran FROM peminjaman p JOIN buku b ON p.id_buku = b.id_buku "
                        + "WHERE p.id_peminjaman = ? FOR UPDATE";
                try (PreparedStatement ps = c.prepareStatement(sqlCek)) {
                    ps.setInt(1, idPeminjaman);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            return "Data peminjaman tidak ditemukan.";
                        }
                        if (!pemilik.getUsername().equals(rs.getString("pemilik"))) {
                            c.rollback();
                            return "Hanya pemilik buku yang bisa menyetujui peminjaman.";
                        }
                        if (!"menunggu".equals(rs.getString("status_pinjam"))) {
                            c.rollback();
                            return "Pengajuan peminjaman tidak lagi berstatus menunggu.";
                        }
                        String statusBuku = rs.getString("status_buku");
                        String mode = rs.getString("mode_penawaran");
                        if (!"tersedia".equals(statusBuku)
                                || (!"pinjam".equals(mode) && !"keduanya".equals(mode))) {
                            c.rollback();
                            return "Buku sudah tidak tersedia untuk dipinjam.";
                        }
                        idBuku = rs.getInt("id_buku");
                    }
                }

                try (PreparedStatement updPinjam = c.prepareStatement(
                        "UPDATE peminjaman SET status = 'disetujui' WHERE id_peminjaman = ?")) {
                    updPinjam.setInt(1, idPeminjaman);
                    updPinjam.executeUpdate();
                }

                try (PreparedStatement updBuku = c.prepareStatement(
                        "UPDATE buku SET status = 'dipinjam' WHERE id_buku = ?")) {
                    updBuku.setInt(1, idBuku);
                    updBuku.executeUpdate();
                }

                tolakPermintaanMenungguUntukBuku(c, idBuku);
                c.commit();
                return "OK";
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            return "Gagal menyetujui peminjaman: " + e.getMessage();
        }
    }

    /** Pemilik menolak pengajuan peminjaman yang berstatus 'menunggu'. */
    public static String tolak(int idPeminjaman, Mahasiswa pemilik) {
        if (pemilik == null) return "Pemilik tidak valid.";
        String sql = "UPDATE peminjaman SET status = 'ditolak' "
                + "WHERE id_peminjaman = ? AND pemilik = ? AND status = 'menunggu'";
        try (Connection c = Koneksi.newConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idPeminjaman);
            ps.setString(2, pemilik.getUsername());
            return ps.executeUpdate() > 0 ? "OK" : "Pengajuan tidak ditemukan atau sudah diproses.";
        } catch (SQLException e) {
            return "Gagal menolak peminjaman: " + e.getMessage();
        }
    }

    /** Pemilik mengonfirmasi buku telah dikembalikan: status pinjaman 'selesai' dan buku kembali 'tersedia'. */
    public static String selesaikan(int idPeminjaman, Mahasiswa pemilik) {
        if (pemilik == null) return "Pemilik tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                int idBuku;
                String statusBuku;
                String sql = "SELECT p.id_buku, p.pemilik, p.status AS status_pinjam, b.status AS status_buku "
                        + "FROM peminjaman p JOIN buku b ON p.id_buku = b.id_buku "
                        + "WHERE p.id_peminjaman = ? FOR UPDATE";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, idPeminjaman);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            return "Data peminjaman tidak ditemukan.";
                        }
                        if (!pemilik.getUsername().equals(rs.getString("pemilik"))) {
                            c.rollback();
                            return "Hanya pemilik buku yang bisa menandai pengembalian.";
                        }
                        if (!"disetujui".equals(rs.getString("status_pinjam"))) {
                            c.rollback();
                            return "Hanya peminjaman berstatus 'disetujui' yang dapat diselesaikan.";
                        }
                        idBuku = rs.getInt("id_buku");
                        statusBuku = rs.getString("status_buku");
                    }
                }

                try (PreparedStatement updPinjam = c.prepareStatement(
                        "UPDATE peminjaman SET status = 'selesai' WHERE id_peminjaman = ?")) {
                    updPinjam.setInt(1, idPeminjaman);
                    updPinjam.executeUpdate();
                }

                if ("dipinjam".equals(statusBuku)) {
                    try (PreparedStatement updBuku = c.prepareStatement(
                            "UPDATE buku SET status = 'tersedia' WHERE id_buku = ?")) {
                        updBuku.setInt(1, idBuku);
                        updBuku.executeUpdate();
                    }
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
            return "Gagal menyelesaikan peminjaman: " + e.getMessage();
        }
    }

    /** Menolak semua pengajuan peminjaman 'menunggu' untuk suatu buku ketika status buku berubah dari tersedia. */
    public static void tolakPermintaanMenungguUntukBuku(Connection c, int idBuku) throws SQLException {
        String sql = "UPDATE peminjaman SET status = 'ditolak' WHERE id_buku = ? AND status = 'menunggu'";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idBuku);
            ps.executeUpdate();
        }
    }

    public static List<Peminjaman> daftarMasukUntukPemilik(String usernamePemilik) {
        return jalankanQuery("SELECT * FROM peminjaman WHERE pemilik = ? ORDER BY id_peminjaman DESC",
                usernamePemilik);
    }

    public static List<Peminjaman> daftarOlehPeminjam(String usernamePeminjam) {
        return jalankanQuery("SELECT * FROM peminjaman WHERE peminjam = ? ORDER BY id_peminjaman DESC",
                usernamePeminjam);
    }

    private static List<Peminjaman> jalankanQuery(String sql, String username) {
        List<Peminjaman> daftar = new ArrayList<>();
        try (Connection c = Koneksi.newConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(petakan(c, rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[Peminjaman.daftar] " + e.getMessage());
        }
        return daftar;
    }

    private static Peminjaman petakan(Connection c, ResultSet rs) throws SQLException {
        Buku buku = Buku.cariDariId(c, rs.getInt("id_buku"));
        Mahasiswa peminjam = Mahasiswa.muatDariDb(c, rs.getString("peminjam"));
        Mahasiswa pemilik = Mahasiswa.muatDariDb(c, rs.getString("pemilik"));
        Timestamp ts = rs.getTimestamp("tanggal_pengajuan");
        return new Peminjaman(
                rs.getInt("id_peminjaman"),
                buku,
                peminjam,
                pemilik,
                rs.getDate("tgl_pinjam").toLocalDate(),
                rs.getDate("tgl_kembali").toLocalDate(),
                rs.getString("catatan"),
                rs.getString("status"),
                ts == null ? "-" : ts.toString()
        );
    }

    public int getIdPeminjaman() { return idPeminjaman; }
    public Buku getBuku() { return buku; }
    public Mahasiswa getPeminjam() { return peminjam; }
    public Mahasiswa getPemilik() { return pemilik; }
    public LocalDate getTglPinjam() { return tglPinjam; }
    public LocalDate getTglKembali() { return tglKembali; }
    public String getCatatan() { return catatan; }
    public String getStatus() { return status; }
    public String getTanggalPengajuan() { return tanggalPengajuan; }
}
