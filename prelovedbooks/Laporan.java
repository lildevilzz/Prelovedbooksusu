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
 * Class Laporan — mahasiswa melaporkan buku / pengguna yang bermasalah,
 * lalu Admin menindaklanjuti (menunggu -> diproses -> selesai + tindakan).
 */
public class Laporan {

    private int idLaporan;
    private Mahasiswa pelapor;
    private String jenisTerlapor;    // "buku" atau "user"
    private Buku bukuTerlapor;       // diisi jika jenisTerlapor "buku"
    private String usernameTerlapor; // diisi jika jenisTerlapor "user"
    private String alasan;
    private String status;           // menunggu / diproses / selesai
    private String tanggalLapor;
    private String tindakan;

    /** Constructor untuk laporan baru. */
    public Laporan(Mahasiswa pelapor, String jenisTerlapor, Buku bukuTerlapor,
                   String usernameTerlapor, String alasan, String tanggalLapor) {
        this(0, pelapor, jenisTerlapor, bukuTerlapor, usernameTerlapor,
                alasan, "menunggu", tanggalLapor, "-");
    }

    /** Constructor 8-arg untuk kompatibilitas konstruktor sebelumnya. */
    public Laporan(int idLaporan, Mahasiswa pelapor, String jenisTerlapor,
                   Buku bukuTerlapor, String usernameTerlapor, String alasan,
                   String status, String tanggalLapor) {
        this(idLaporan, pelapor, jenisTerlapor, bukuTerlapor, usernameTerlapor,
                alasan, status, tanggalLapor, "-");
    }

    /** Constructor lengkap (dipakai saat membaca data dari database). */
    public Laporan(int idLaporan, Mahasiswa pelapor, String jenisTerlapor,
                   Buku bukuTerlapor, String usernameTerlapor, String alasan,
                   String status, String tanggalLapor, String tindakan) {
        if (pelapor == null) {
            throw new IllegalArgumentException(
                    "Laporan wajib punya pelapor (Mahasiswa) saat object dibuat.");
        }
        if (alasan == null || alasan.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Alasan laporan wajib diisi, tidak boleh kosong.");
        }
        if (!"buku".equals(jenisTerlapor) && !"user".equals(jenisTerlapor)) {
            throw new IllegalArgumentException(
                    "Jenis terlapor hanya boleh \"buku\" atau \"user\".");
        }
        if ("buku".equals(jenisTerlapor)) {
            if (bukuTerlapor == null) {
                throw new IllegalArgumentException(
                        "Laporan jenis \"buku\" wajib menyertakan object Buku.");
            }
            if (pelapor.getUsername().equalsIgnoreCase(
                    bukuTerlapor.getPemilik().getUsername())) {
                throw new IllegalArgumentException(
                        "Tidak bisa melaporkan buku milik sendiri.");
            }
        }
        if ("user".equals(jenisTerlapor)) {
            if (usernameTerlapor == null || usernameTerlapor.trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "Laporan jenis \"user\" wajib menyertakan username yang dilaporkan.");
            }
            if (pelapor.getUsername().equalsIgnoreCase(usernameTerlapor.trim())) {
                throw new IllegalArgumentException(
                        "Tidak bisa melaporkan diri sendiri.");
            }
        }

        this.idLaporan = idLaporan;
        this.pelapor = pelapor;
        this.jenisTerlapor = jenisTerlapor;
        this.bukuTerlapor = bukuTerlapor;
        this.usernameTerlapor = ("user".equals(jenisTerlapor))
                ? usernameTerlapor.trim() : null;
        this.alasan = alasan.trim();
        this.status = (status == null || status.trim().isEmpty())
                ? "menunggu" : status.trim();
        this.tanggalLapor = (tanggalLapor == null || tanggalLapor.trim().isEmpty())
                ? "-" : tanggalLapor;
        this.tindakan = (tindakan == null || tindakan.trim().isEmpty())
                ? "-" : tindakan.trim();
    }

    public void getDetailLaporan() {
        System.out.println("ID Laporan   : " + (idLaporan == 0 ? "-" : idLaporan));
        System.out.println("Pelapor      : " + pelapor.getName() + " (" + pelapor.getUsername() + ")");
        System.out.println("Jenis        : " + jenisTerlapor);
        if ("buku".equals(jenisTerlapor)) {
            System.out.println("Buku dilapor : " + bukuTerlapor.getJudul());
        } else {
            System.out.println("User dilapor : " + usernameTerlapor);
        }
        System.out.println("Alasan       : " + alasan);
        System.out.println("Status       : " + status);
        System.out.println("Tindakan     : " + tindakan);
        System.out.println("Tanggal      : " + tanggalLapor);
    }

    public String getRingkasan() {
        String objek = "buku".equals(jenisTerlapor)
                ? "Buku \"" + bukuTerlapor.getJudul() + "\""
                : "User \"" + usernameTerlapor + "\"";
        return "[#" + (idLaporan == 0 ? "-" : idLaporan) + "] " + objek
                + " | pelapor: " + pelapor.getUsername()
                + " | status: " + status;
    }

    // ---------- perubahan status ----------

    public void tandaiDiproses() {
        if (!"menunggu".equals(status)) {
            throw new IllegalStateException(
                    "Laporan hanya bisa diproses saat statusnya masih \"menunggu\".");
        }
        status = "diproses";
    }

    public void tandaiSelesai(String tindakan) {
        if (!"diproses".equals(status)) {
            throw new IllegalStateException(
                    "Tandai laporan \"diproses\" dulu sebelum diselesaikan.");
        }
        if (tindakan == null || tindakan.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Tindakan admin wajib dicatat (mis. \"buku dihapus\" / \"laporan ditolak\").");
        }
        status = "selesai";
        this.tindakan = tindakan.trim();
    }

    // ---------- operasi JDBC ----------

    /** Menyimpan laporan baru ke DB dengan penjagaan duplikat laporan aktif. */
    public static String simpanLaporan(Laporan l) {
        if (l == null) return "Data laporan tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            if ("user".equals(l.getJenisTerlapor())) {
                try (PreparedStatement cekUser = c.prepareStatement(
                        "SELECT 1 FROM user WHERE username = ? AND role = 'mahasiswa'")) {
                    cekUser.setString(1, l.getUsernameTerlapor());
                    try (ResultSet rs = cekUser.executeQuery()) {
                        if (!rs.next()) {
                            return "Username mahasiswa terlapor tidak ditemukan.";
                        }
                    }
                }
            }

            String cekDup = "buku".equals(l.getJenisTerlapor())
                    ? "SELECT 1 FROM laporan WHERE username_pelapor = ? AND jenis_terlapor = 'buku' "
                            + "AND id_buku = ? AND status IN ('menunggu', 'diproses')"
                    : "SELECT 1 FROM laporan WHERE username_pelapor = ? AND jenis_terlapor = 'user' "
                            + "AND username_terlapor = ? AND status IN ('menunggu', 'diproses')";
            try (PreparedStatement ps = c.prepareStatement(cekDup)) {
                ps.setString(1, l.getPelapor().getUsername());
                if ("buku".equals(l.getJenisTerlapor())) {
                    ps.setInt(2, l.getBukuTerlapor().getIdBuku());
                } else {
                    ps.setString(2, l.getUsernameTerlapor());
                }
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return "Anda masih memiliki laporan aktif untuk target yang sama.";
                    }
                }
            }

            String sql = "INSERT INTO laporan (username_pelapor, jenis_terlapor, id_buku, "
                    + "username_terlapor, alasan, status, tindakan) VALUES (?, ?, ?, ?, ?, 'menunggu', '-')";
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, l.getPelapor().getUsername());
                ps.setString(2, l.getJenisTerlapor());
                if ("buku".equals(l.getJenisTerlapor())) {
                    ps.setInt(3, l.getBukuTerlapor().getIdBuku());
                    ps.setNull(4, Types.VARCHAR);
                } else {
                    ps.setNull(3, Types.INTEGER);
                    ps.setString(4, l.getUsernameTerlapor());
                }
                ps.setString(5, l.getAlasan());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        l.setIdLaporan(keys.getInt(1));
                    }
                }
            }
            return "OK";
        } catch (SQLException e) {
            return "Gagal menyimpan laporan: " + e.getMessage();
        }
    }

    /** Mengambil seluruh laporan (untuk dashboard Admin). */
    public static List<Laporan> daftarSemuaLaporan() {
        List<Laporan> daftar = new ArrayList<>();
        String sql = "SELECT * FROM laporan ORDER BY id_laporan DESC";
        try (Connection c = Koneksi.newConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                daftar.add(petakan(c, rs));
            }
        } catch (SQLException e) {
            System.err.println("[Laporan.daftarSemuaLaporan] " + e.getMessage());
        }
        return daftar;
    }

    public static Laporan cariDariId(Connection c, int idLaporan) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM laporan WHERE id_laporan = ?")) {
            ps.setInt(1, idLaporan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return petakan(c, rs);
                }
            }
        }
        return null;
    }

    private static Laporan petakan(Connection c, ResultSet rs) throws SQLException {
        String userPelapor = rs.getString("username_pelapor");
        Mahasiswa pelapor = Mahasiswa.muatDariDb(c, userPelapor);
        if (pelapor == null) {
            pelapor = new Mahasiswa(userPelapor, userPelapor, "-", "-", "-");
        }
        String jenis = rs.getString("jenis_terlapor");
        int rawBuku = rs.getInt("id_buku");
        Buku buku = rs.wasNull() ? null : Buku.cariDariId(c, rawBuku);
        Timestamp ts = rs.getTimestamp("tanggal_lapor");
        return new Laporan(
                rs.getInt("id_laporan"),
                pelapor,
                jenis,
                buku,
                rs.getString("username_terlapor"),
                rs.getString("alasan"),
                rs.getString("status"),
                ts == null ? "-" : ts.toString(),
                rs.getString("tindakan")
        );
    }

    // ---------- getter / setter ----------

    public int getIdLaporan() { return idLaporan; }
    public void setIdLaporan(int idLaporan) { this.idLaporan = idLaporan; }
    public Mahasiswa getPelapor() { return pelapor; }
    public String getJenisTerlapor() { return jenisTerlapor; }
    public Buku getBukuTerlapor() { return bukuTerlapor; }
    public String getUsernameTerlapor() { return usernameTerlapor; }
    public String getAlasan() { return alasan; }
    public String getStatus() { return status; }
    public String getTanggalLapor() { return tanggalLapor; }
    public String getTindakan() { return tindakan; }
}
