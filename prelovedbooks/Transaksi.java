package prelovedbooks;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Class Transaksi — kesepakatan pembelian buku dengan konfirmasi COD dua tahap
 * (menunggu_konfirmasi -> selesai / dibatalkan) dan batas waktu 48 jam.
 */
public class Transaksi {

    public static final int BATAS_KONFIRMASI_JAM = 48;

    private int idTransaksi;
    private Buku buku;       // opsional bila berasal dari tawaran tanpa buku katalog
    private Tawaran tawaran; // opsional bila berasal dari pembelian katalog langsung
    private Mahasiswa pembeli;
    private Mahasiswa pemilik;
    private double harga;
    private String status;
    private String tanggalTransaksi;
    private String batasKonfirmasi;
    private String tanggalSelesai;

    public Transaksi(int idTransaksi, Buku buku, Tawaran tawaran, Mahasiswa pembeli,
                     Mahasiswa pemilik, double harga, String status,
                     String tanggalTransaksi, String batasKonfirmasi, String tanggalSelesai) {
        this.idTransaksi = idTransaksi;
        this.buku = buku;
        this.tawaran = tawaran;
        this.pembeli = pembeli;
        this.pemilik = pemilik;
        this.harga = harga;
        this.status = status;
        this.tanggalTransaksi = tanggalTransaksi;
        this.batasKonfirmasi = batasKonfirmasi;
        this.tanggalSelesai = tanggalSelesai;
    }

    /**
     * Penegakan lazy expiration 48 jam: membatalkan transaksi
     * menunggu_konfirmasi yang telah melewati batas_konfirmasi dan melepas reservasi.
     */
    public static void kadaluwarsaOtomatis(Connection c) throws SQLException {
        String sql = "SELECT id_transaksi, id_buku, id_tawaran FROM transaksi "
                + "WHERE status = 'menunggu_konfirmasi' AND batas_konfirmasi <= NOW()";
        List<int[]> kadaluwarsa = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int idTx = rs.getInt("id_transaksi");
                int idBuku = rs.getInt("id_buku");
                if (rs.wasNull()) idBuku = 0;
                int idTawaran = rs.getInt("id_tawaran");
                if (rs.wasNull()) idTawaran = 0;
                kadaluwarsa.add(new int[]{idTx, idBuku, idTawaran});
            }
        }
        for (int[] row : kadaluwarsa) {
            batalkanInternal(c, row[0], row[1] == 0 ? null : row[1], row[2] == 0 ? null : row[2]);
        }
    }

    /** Memulai transaksi pembelian langsung dari katalog (mengunci buku sebagai 'dipesan'). */
    public static String buatDariPembelianBuku(Mahasiswa pembeli, Buku buku) {
        if (pembeli == null || buku == null) return "Data pembeli atau buku tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                kadaluwarsaOtomatis(c);

                String pemilikUsername;
                double harga;
                String cekSql = "SELECT b.pemilik, b.harga, b.mode_penawaran, b.status, u.status_akun "
                        + "FROM buku b JOIN user u ON b.pemilik = u.username "
                        + "WHERE b.id_buku = ? FOR UPDATE";
                try (PreparedStatement ps = c.prepareStatement(cekSql)) {
                    ps.setInt(1, buku.getIdBuku());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            return "Buku tidak ditemukan.";
                        }
                        if (!"aktif".equals(rs.getString("status_akun"))) {
                            c.rollback();
                            return "Akun pemilik buku sudah nonaktif.";
                        }
                        if (!"tersedia".equals(rs.getString("status"))) {
                            c.rollback();
                            return "Buku tidak tersedia (status: " + rs.getString("status") + ").";
                        }
                        String mode = rs.getString("mode_penawaran");
                        if (!"jual".equals(mode) && !"keduanya".equals(mode)) {
                            c.rollback();
                            return "Buku ini hanya tersedia untuk peminjaman.";
                        }
                        pemilikUsername = rs.getString("pemilik");
                        if (pembeli.getUsername().equals(pemilikUsername)) {
                            c.rollback();
                            return "Tidak bisa membeli buku milik sendiri.";
                        }
                        harga = rs.getDouble("harga");
                    }
                }

                kunciBukuDipesan(c, buku.getIdBuku());
                simpanTransaksiBaru(c, buku.getIdBuku(), null, pembeli.getUsername(), pemilikUsername, harga);
                c.commit();
                return "OK";
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            return "Gagal memproses pembelian: " + e.getMessage();
        }
    }

    /** Memulai transaksi COD dari penerimaan Tawaran pada Wishlist Pemohon. */
    public static String buatDariTawaran(Mahasiswa pemohon, int idTawaran) {
        if (pemohon == null) return "Pemohon tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                kadaluwarsaOtomatis(c);

                int idWishlist;
                String penawar;
                Integer idBuku = null;
                double hargaTawaran;

                String cekSql = "SELECT t.id_wishlist, t.penawar, t.id_buku, t.harga_tawaran, t.status AS status_tawaran, "
                        + "w.pemohon, w.status AS status_wl "
                        + "FROM tawaran t JOIN wishlist w ON t.id_wishlist = w.id_wishlist "
                        + "WHERE t.id_tawaran = ? FOR UPDATE";
                try (PreparedStatement ps = c.prepareStatement(cekSql)) {
                    ps.setInt(1, idTawaran);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            return "Tawaran tidak ditemukan.";
                        }
                        if (!pemohon.getUsername().equals(rs.getString("pemohon"))) {
                            c.rollback();
                            return "Hanya pemohon wishlist yang bisa menerima tawaran ini.";
                        }
                        if (!"aktif".equals(rs.getString("status_wl"))) {
                            c.rollback();
                            return "Wishlist tidak dalam status aktif.";
                        }
                        if (!"menunggu".equals(rs.getString("status_tawaran"))) {
                            c.rollback();
                            return "Tawaran sudah tidak berstatus menunggu.";
                        }
                        idWishlist = rs.getInt("id_wishlist");
                        penawar = rs.getString("penawar");
                        int rawBuku = rs.getInt("id_buku");
                        if (!rs.wasNull()) {
                            idBuku = rawBuku;
                        }
                        hargaTawaran = rs.getDouble("harga_tawaran");
                    }
                }

                if (idBuku != null) {
                    String cekBuku = "SELECT pemilik, status, mode_penawaran FROM buku WHERE id_buku = ? FOR UPDATE";
                    try (PreparedStatement ps = c.prepareStatement(cekBuku)) {
                        ps.setInt(1, idBuku);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next() || !"tersedia".equals(rs.getString("status"))
                                    || (!"jual".equals(rs.getString("mode_penawaran"))
                                    && !"keduanya".equals(rs.getString("mode_penawaran")))) {
                                c.rollback();
                                return "Buku yang ditautkan pada tawaran sudah tidak tersedia untuk dijual.";
                            }
                            if (!penawar.equals(rs.getString("pemilik"))) {
                                c.rollback();
                                return "Buku yang ditautkan bukan milik penawar.";
                            }
                        }
                    }
                    kunciBukuDipesan(c, idBuku);
                }

                try (PreparedStatement updTaw = c.prepareStatement(
                        "UPDATE tawaran SET status = 'diterima' WHERE id_tawaran = ?")) {
                    updTaw.setInt(1, idTawaran);
                    updTaw.executeUpdate();
                }

                try (PreparedStatement updWl = c.prepareStatement(
                        "UPDATE wishlist SET status = 'menunggu_konfirmasi' WHERE id_wishlist = ?")) {
                    updWl.setInt(1, idWishlist);
                    updWl.executeUpdate();
                }

                simpanTransaksiBaru(c, idBuku, idTawaran, pemohon.getUsername(), penawar, hargaTawaran);
                c.commit();
                return "OK";
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            return "Gagal menerima tawaran: " + e.getMessage();
        }
    }

    /** Penjual (Pemilik / Penawar) mengonfirmasi transaksi COD telah selesai dilakukan. */
    public static String konfirmasiCod(int idTransaksi, Mahasiswa penjual) {
        if (penjual == null) return "Penjual tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                kadaluwarsaOtomatis(c);

                Integer idBuku = null;
                Integer idTawaran = null;
                String cekSql = "SELECT id_buku, id_tawaran, pemilik, status FROM transaksi "
                        + "WHERE id_transaksi = ? FOR UPDATE";
                try (PreparedStatement ps = c.prepareStatement(cekSql)) {
                    ps.setInt(1, idTransaksi);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            return "Transaksi tidak ditemukan.";
                        }
                        if (!penjual.getUsername().equals(rs.getString("pemilik"))) {
                            c.rollback();
                            return "Hanya pemilik/penawar yang dapat mengonfirmasi COD selesai.";
                        }
                        if (!"menunggu_konfirmasi".equals(rs.getString("status"))) {
                            c.rollback();
                            return "Transaksi sudah tidak dalam status menunggu konfirmasi.";
                        }
                        int b = rs.getInt("id_buku");
                        if (!rs.wasNull()) idBuku = b;
                        int t = rs.getInt("id_tawaran");
                        if (!rs.wasNull()) idTawaran = t;
                    }
                }

                try (PreparedStatement updTx = c.prepareStatement(
                        "UPDATE transaksi SET status = 'selesai', tanggal_selesai = NOW() WHERE id_transaksi = ?")) {
                    updTx.setInt(1, idTransaksi);
                    updTx.executeUpdate();
                }

                if (idBuku != null) {
                    try (PreparedStatement updBuku = c.prepareStatement(
                            "UPDATE buku SET status = 'terjual' WHERE id_buku = ?")) {
                        updBuku.setInt(1, idBuku);
                        updBuku.executeUpdate();
                    }
                }

                if (idTawaran != null) {
                    int idWishlist = 0;
                    try (PreparedStatement psWl = c.prepareStatement(
                            "SELECT id_wishlist FROM tawaran WHERE id_tawaran = ?")) {
                        psWl.setInt(1, idTawaran);
                        try (ResultSet rs = psWl.executeQuery()) {
                            if (rs.next()) idWishlist = rs.getInt("id_wishlist");
                        }
                    }
                    if (idWishlist > 0) {
                        try (PreparedStatement updWl = c.prepareStatement(
                                "UPDATE wishlist SET status = 'terpenuhi' WHERE id_wishlist = ?")) {
                            updWl.setInt(1, idWishlist);
                            updWl.executeUpdate();
                        }
                        try (PreparedStatement tolakLain = c.prepareStatement(
                                "UPDATE tawaran SET status = 'ditolak' "
                                        + "WHERE id_wishlist = ? AND id_tawaran <> ? AND status = 'menunggu'")) {
                            tolakLain.setInt(1, idWishlist);
                            tolakLain.setInt(2, idTawaran);
                            tolakLain.executeUpdate();
                        }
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
            return "Gagal mengonfirmasi COD: " + e.getMessage();
        }
    }

    /** Pembeli atau Pemilik/Penawar membatalkan transaksi COD yang masih menunggu_konfirmasi. */
    public static String batalkan(int idTransaksi, Mahasiswa pelaku) {
        if (pelaku == null) return "Pengguna tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                kadaluwarsaOtomatis(c);

                Integer idBuku = null;
                Integer idTawaran = null;
                String cekSql = "SELECT id_buku, id_tawaran, pembeli, pemilik, status "
                        + "FROM transaksi WHERE id_transaksi = ? FOR UPDATE";
                try (PreparedStatement ps = c.prepareStatement(cekSql)) {
                    ps.setInt(1, idTransaksi);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            return "Transaksi tidak ditemukan.";
                        }
                        String u = pelaku.getUsername();
                        if (!u.equals(rs.getString("pembeli")) && !u.equals(rs.getString("pemilik"))) {
                            c.rollback();
                            return "Anda tidak terlibat dalam transaksi ini.";
                        }
                        if (!"menunggu_konfirmasi".equals(rs.getString("status"))) {
                            c.rollback();
                            return "Transaksi sudah selesai atau dibatalkan.";
                        }
                        int b = rs.getInt("id_buku");
                        if (!rs.wasNull()) idBuku = b;
                        int t = rs.getInt("id_tawaran");
                        if (!rs.wasNull()) idTawaran = t;
                    }
                }

                batalkanInternal(c, idTransaksi, idBuku, idTawaran);
                c.commit();
                return "OK";
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            return "Gagal membatalkan transaksi: " + e.getMessage();
        }
    }

    /** Logika rollback bersama untuk pembatalan manual, moderasi admin, maupun kadaluwarsa 48 jam. */
    public static void batalkanInternal(Connection c, int idTransaksi,
                                        Integer idBuku, Integer idTawaran) throws SQLException {
        try (PreparedStatement updTx = c.prepareStatement(
                "UPDATE transaksi SET status = 'dibatalkan', tanggal_selesai = NOW() "
                        + "WHERE id_transaksi = ? AND status = 'menunggu_konfirmasi'")) {
            updTx.setInt(1, idTransaksi);
            updTx.executeUpdate();
        }

        if (idBuku != null) {
            try (PreparedStatement updBuku = c.prepareStatement(
                    "UPDATE buku SET status = 'tersedia' WHERE id_buku = ? AND status = 'dipesan'")) {
                updBuku.setInt(1, idBuku);
                updBuku.executeUpdate();
            }
        }

        if (idTawaran != null) {
            try (PreparedStatement updTaw = c.prepareStatement(
                    "UPDATE tawaran SET status = 'ditolak' WHERE id_tawaran = ? AND status = 'diterima'")) {
                updTaw.setInt(1, idTawaran);
                updTaw.executeUpdate();
            }
            try (PreparedStatement updWl = c.prepareStatement(
                    "UPDATE wishlist w JOIN tawaran t ON w.id_wishlist = t.id_wishlist "
                            + "SET w.status = 'aktif' "
                            + "WHERE t.id_tawaran = ? AND w.status = 'menunggu_konfirmasi'")) {
                updWl.setInt(1, idTawaran);
                updWl.executeUpdate();
            }
        }
    }

    private static void kunciBukuDipesan(Connection c, int idBuku) throws SQLException {
        try (PreparedStatement upd = c.prepareStatement(
                "UPDATE buku SET status = 'dipesan' WHERE id_buku = ?")) {
            upd.setInt(1, idBuku);
            upd.executeUpdate();
        }
        Peminjaman.tolakPermintaanMenungguUntukBuku(c, idBuku);
    }

    private static void simpanTransaksiBaru(Connection c, Integer idBuku, Integer idTawaran,
                                            String pembeli, String pemilik, double harga) throws SQLException {
        String sql = "INSERT INTO transaksi (id_buku, id_tawaran, pembeli, pemilik, harga, status, batas_konfirmasi) "
                + "VALUES (?, ?, ?, ?, ?, 'menunggu_konfirmasi', DATE_ADD(NOW(), INTERVAL ? HOUR))";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (idBuku == null) ps.setNull(1, Types.INTEGER); else ps.setInt(1, idBuku);
            if (idTawaran == null) ps.setNull(2, Types.INTEGER); else ps.setInt(2, idTawaran);
            ps.setString(3, pembeli);
            ps.setString(4, pemilik);
            ps.setDouble(5, harga);
            ps.setInt(6, BATAS_KONFIRMASI_JAM);
            ps.executeUpdate();
        }
    }

    /** Daftar seluruh transaksi milik pengguna (sebagai pembeli atau pemilik/penawar). */
    public static List<Transaksi> daftarUntukPengguna(String username) {
        List<Transaksi> daftar = new ArrayList<>();
        String sql = "SELECT * FROM transaksi WHERE pembeli = ? OR pemilik = ? ORDER BY id_transaksi DESC";
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                kadaluwarsaOtomatis(c);
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
            } finally {
                c.setAutoCommit(true);
            }

            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, username);
                ps.setString(2, username);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        daftar.add(petakan(c, rs));
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[Transaksi.daftar] " + e.getMessage());
        }
        return daftar;
    }

    private static Transaksi petakan(Connection c, ResultSet rs) throws SQLException {
        int rawBuku = rs.getInt("id_buku");
        Buku buku = rs.wasNull() ? null : Buku.cariDariId(c, rawBuku);
        int rawTawaran = rs.getInt("id_tawaran");
        Tawaran tawaran = rs.wasNull() ? null : Tawaran.cariDariId(c, rawTawaran);
        Mahasiswa pembeli = Mahasiswa.muatDariDb(c, rs.getString("pembeli"));
        Mahasiswa pemilik = Mahasiswa.muatDariDb(c, rs.getString("pemilik"));
        Timestamp tsBuat = rs.getTimestamp("tanggal_transaksi");
        Timestamp tsBatas = rs.getTimestamp("batas_konfirmasi");
        Timestamp tsSelesai = rs.getTimestamp("tanggal_selesai");
        return new Transaksi(
                rs.getInt("id_transaksi"),
                buku,
                tawaran,
                pembeli,
                pemilik,
                rs.getDouble("harga"),
                rs.getString("status"),
                tsBuat == null ? "-" : tsBuat.toString(),
                tsBatas == null ? "-" : tsBatas.toString(),
                tsSelesai == null ? "-" : tsSelesai.toString()
        );
    }

    public int getIdTransaksi() { return idTransaksi; }
    public Buku getBuku() { return buku; }
    public Tawaran getTawaran() { return tawaran; }
    public Mahasiswa getPembeli() { return pembeli; }
    public Mahasiswa getPemilik() { return pemilik; }
    public double getHarga() { return harga; }
    public String getStatus() { return status; }
    public String getTanggalTransaksi() { return tanggalTransaksi; }
    public String getBatasKonfirmasi() { return batasKonfirmasi; }
    public String getTanggalSelesai() { return tanggalSelesai; }
}
