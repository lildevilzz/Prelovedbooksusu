package prelovedbooks;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Class Tawaran — penawaran harga (opsional disertai Buku katalog)
 * yang dikirim Penawar untuk memenuhi Wishlist Pemohon.
 */
public class Tawaran {

    public static final Set<String> STATUS_VALID =
            new HashSet<>(Arrays.asList("menunggu", "diterima", "ditolak"));

    private int idTawaran;
    private Wishlist wishlist;
    private Mahasiswa penawar;
    private Buku bukuDitawarkan; // opsional (boleh null)
    private double hargaTawaran;
    private String catatan;
    private String tanggalTawaran;
    private String status;

    /** Constructor untuk tawaran baru. */
    public Tawaran(Wishlist wishlist, Mahasiswa penawar, Buku bukuDitawarkan,
                   double hargaTawaran, String catatan) {
        this(0, wishlist, penawar, bukuDitawarkan, hargaTawaran, catatan, "-", "menunggu");
    }

    /** Constructor lengkap (dari database). */
    public Tawaran(int idTawaran, Wishlist wishlist, Mahasiswa penawar,
                   Buku bukuDitawarkan, double hargaTawaran, String catatan,
                   String tanggalTawaran, String status) {
        if (wishlist == null) {
            throw new IllegalArgumentException("Tawaran wajib merujuk ke Wishlist.");
        }
        if (penawar == null) {
            throw new IllegalArgumentException("Tawaran wajib memiliki Penawar (Mahasiswa).");
        }
        if (penawar.getUsername().equalsIgnoreCase(wishlist.getPemohon().getUsername())) {
            throw new IllegalArgumentException("Tidak bisa mengirim tawaran ke wishlist sendiri.");
        }
        if (hargaTawaran <= 0) {
            throw new IllegalArgumentException("Harga tawaran harus lebih dari 0.");
        }
        if (bukuDitawarkan != null && !bukuDitawarkan.getPemilik().getUsername()
                .equalsIgnoreCase(penawar.getUsername())) {
            throw new IllegalArgumentException("Buku yang ditawarkan harus milik Penawar.");
        }
        String normStatus = (status == null || status.trim().isEmpty())
                ? "menunggu" : status.trim().toLowerCase();
        if (!STATUS_VALID.contains(normStatus)) {
            throw new IllegalArgumentException("Status tawaran tidak valid: " + status);
        }

        this.idTawaran = idTawaran;
        this.wishlist = wishlist;
        this.penawar = penawar;
        this.bukuDitawarkan = bukuDitawarkan;
        this.hargaTawaran = hargaTawaran;
        this.catatan = catatan == null ? "" : catatan.trim();
        this.tanggalTawaran = (tanggalTawaran == null || tanggalTawaran.trim().isEmpty())
                ? "-" : tanggalTawaran;
        this.status = normStatus;
    }

    /** Mengirim tawaran baru ke database untuk wishlist aktif. */
    public static String kirimTawaran(Tawaran tawaran) {
        if (tawaran == null) return "Data tawaran tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            Transaksi.kadaluwarsaOtomatis(c);

            Wishlist wl = Wishlist.cariDariId(c, tawaran.getWishlist().getIdWishlist());
            if (wl == null || !"aktif".equals(wl.getStatus())) {
                return "Wishlist tidak aktif atau sudah tidak tersedia.";
            }

            String cekDup = "SELECT 1 FROM tawaran WHERE id_wishlist = ? AND penawar = ? AND status = 'menunggu'";
            try (PreparedStatement ps = c.prepareStatement(cekDup)) {
                ps.setInt(1, wl.getIdWishlist());
                ps.setString(2, tawaran.getPenawar().getUsername());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return "Anda masih memiliki tawaran menunggu pada wishlist ini.";
                    }
                }
            }

            Buku buku = tawaran.getBukuDitawarkan();
            if (buku != null) {
                Buku dbBuku = Buku.cariDariId(c, buku.getIdBuku());
                if (dbBuku == null || !dbBuku.isBisaDibeli()) {
                    return "Buku yang dipilih harus berstatus 'tersedia' dan mode jual/keduanya.";
                }
                if (!dbBuku.getPemilik().getUsername().equals(tawaran.getPenawar().getUsername())) {
                    return "Buku yang ditawarkan bukan milik Anda.";
                }
            }

            String sql = "INSERT INTO tawaran (id_wishlist, penawar, id_buku, harga_tawaran, catatan, status) "
                    + "VALUES (?, ?, ?, ?, ?, 'menunggu')";
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, wl.getIdWishlist());
                ps.setString(2, tawaran.getPenawar().getUsername());
                if (buku == null) {
                    ps.setNull(3, Types.INTEGER);
                } else {
                    ps.setInt(3, buku.getIdBuku());
                }
                ps.setDouble(4, tawaran.getHargaTawaran());
                ps.setString(5, tawaran.getCatatan());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        tawaran.idTawaran = keys.getInt(1);
                    }
                }
            }
            return "OK";
        } catch (SQLException e) {
            return "Gagal mengirim tawaran: " + e.getMessage();
        }
    }

    /** Daftar tawaran yang masuk untuk satu wishlist. */
    public static List<Tawaran> daftarUntukWishlist(int idWishlist) {
        List<Tawaran> daftar = new ArrayList<>();
        String sql = "SELECT * FROM tawaran WHERE id_wishlist = ? ORDER BY id_tawaran DESC";
        try (Connection c = Koneksi.newConnection()) {
            Transaksi.kadaluwarsaOtomatis(c);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, idWishlist);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        daftar.add(petakan(c, rs));
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[Tawaran.daftarUntukWishlist] " + e.getMessage());
        }
        return daftar;
    }

    public static Tawaran cariDariId(Connection c, int idTawaran) throws SQLException {
        String sql = "SELECT * FROM tawaran WHERE id_tawaran = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idTawaran);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return petakan(c, rs);
                }
            }
        }
        return null;
    }

    public static Tawaran petakan(Connection c, ResultSet rs) throws SQLException {
        Wishlist wl = Wishlist.cariDariId(c, rs.getInt("id_wishlist"));
        String userPenawar = rs.getString("penawar");
        Mahasiswa penawar = Mahasiswa.muatDariDb(c, userPenawar);
        if (penawar == null) {
            penawar = new Mahasiswa(userPenawar, userPenawar, "-", "-", "-");
        }
        int idBuku = rs.getInt("id_buku");
        Buku buku = rs.wasNull() ? null : Buku.cariDariId(c, idBuku);
        Timestamp ts = rs.getTimestamp("tanggal_tawaran");
        return new Tawaran(
                rs.getInt("id_tawaran"),
                wl,
                penawar,
                buku,
                rs.getDouble("harga_tawaran"),
                rs.getString("catatan"),
                ts == null ? "-" : ts.toString(),
                rs.getString("status")
        );
    }

    public int getIdTawaran() { return idTawaran; }
    public Wishlist getWishlist() { return wishlist; }
    public Mahasiswa getPenawar() { return penawar; }
    public Buku getBukuDitawarkan() { return bukuDitawarkan; }
    public double getHargaTawaran() { return hargaTawaran; }
    public String getCatatan() { return catatan; }
    public String getTanggalTawaran() { return tanggalTawaran; }
    public String getStatus() { return status; }
}
