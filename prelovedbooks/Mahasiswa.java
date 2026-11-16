package prelovedbooks;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Class Mahasiswa — aktor utama aplikasi (Pemilik buku, Pembeli, Peminjam,
 * Pemohon wishlist, Penawar, dan Pelapor).
 *
 * Konsep OOP: PEWARISAN (mewarisi User), POLIMORFISME (override getDetailProfile),
 * dan OVERLOADING (cariBuku).
 */
public class Mahasiswa extends User {

    private static final String ROLE = "mahasiswa";
    private String nim;

    public Mahasiswa(String username, String name, String phoneNumber,
                     String email, String nim) {
        this(username, name, phoneNumber, email, nim, "aktif");
    }

    public Mahasiswa(String username, String name, String phoneNumber,
                     String email, String nim, String statusAkun) {
        super(username, name, phoneNumber, email, statusAkun);
        this.nim = nim;
    }

    // ============================== Profil ==============================

    @Override
    public void getDetailProfile() {
        System.out.println(getRingkasanProfile());
    }

    @Override
    public String getRingkasanProfile() {
        return "Username : " + username + "\n"
                + "Nama     : " + name + "\n"
                + "NIM      : " + nim + "\n"
                + "Role     : Mahasiswa\n"
                + "No HP    : " + phoneNumber + "\n"
                + "Email    : " + email + "\n"
                + "Status   : " + statusAkun;
    }

    public String getNim() { return nim; }
    public String getRole() { return ROLE; }

    /** Memuat objek Mahasiswa dari tabel user berdasarkan username. */
    public static Mahasiswa muatDariDb(Connection c, String username) throws SQLException {
        String sql = "SELECT username, name, phone_number, email, nim, status_akun "
                + "FROM user WHERE username = ? AND role = 'mahasiswa'";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Mahasiswa(
                            rs.getString("username"),
                            rs.getString("name"),
                            rs.getString("phone_number"),
                            rs.getString("email"),
                            rs.getString("nim"),
                            rs.getString("status_akun")
                    );
                }
            }
        }
        return null;
    }

    /** Mengubah NIM di objek sekaligus di database (wajib numerik & unik). */
    public String updateNim(String nimBaru) {
        if (nimBaru == null || !nimBaru.trim().matches("\\d+")) {
            return "NIM wajib berupa angka dan tidak boleh kosong.";
        }
        String bersih = nimBaru.trim();
        String sql = "UPDATE user SET nim = ? WHERE username = ?";
        try (Connection c = Koneksi.newConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, bersih);
            ps.setString(2, username);
            if (ps.executeUpdate() > 0) {
                this.nim = bersih;
                return "OK";
            }
            return "Akun tidak ditemukan.";
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("Duplicate")) {
                return "NIM sudah terdaftar pada akun lain.";
            }
            return "Gagal memperbarui NIM: " + e.getMessage();
        }
    }

    // ===================== Pencarian (OVERLOADING) =====================

    /** Cari buku tersedia berdasarkan judul, mata kuliah, ATAU nama dosen. */
    public List<Buku> cariBuku(String keyword) {
        String sql = "SELECT b.* FROM buku b JOIN user u ON b.pemilik = u.username "
                + "WHERE b.status = 'tersedia' AND u.status_akun = 'aktif' "
                + "AND (b.judul LIKE ? OR b.mata_kuliah LIKE ? OR b.nama_dosen LIKE ?) "
                + "ORDER BY b.id_buku DESC";
        String like = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        return jalankanPencarian(sql, like, like, like);
    }

    /** Overloading: cari buku tersedia berdasarkan keyword DAN semester (1-8). */
    public List<Buku> cariBuku(String keyword, int semester) {
        if (semester <= 0) {
            return cariBuku(keyword);
        }
        String sql = "SELECT b.* FROM buku b JOIN user u ON b.pemilik = u.username "
                + "WHERE b.status = 'tersedia' AND u.status_akun = 'aktif' AND b.semester = ? "
                + "AND (b.judul LIKE ? OR b.mata_kuliah LIKE ? OR b.nama_dosen LIKE ?) "
                + "ORDER BY b.id_buku DESC";
        String like = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        return jalankanPencarian(sql, semester, like, like, like);
    }

    /** Mengambil seluruh listing aktif/berjalan milik mahasiswa ini. */
    public List<Buku> daftarBukuMilikSendiri() {
        String sql = "SELECT * FROM buku WHERE pemilik = ? AND status <> 'dihapus' "
                + "ORDER BY id_buku DESC";
        return jalankanPencarian(sql, username);
    }

    private List<Buku> jalankanPencarian(String sql, Object... params) {
        List<Buku> hasil = new ArrayList<>();
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                Transaksi.kadaluwarsaOtomatis(c);
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
            } finally {
                c.setAutoCommit(true);
            }

            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < params.length; i++) {
                    ps.setObject(i + 1, params[i]);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        hasil.add(Buku.petakan(c, rs));
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[Mahasiswa.cariBuku] " + e.getMessage());
        }
        return hasil;
    }

    // ============================ Jual & Kelola Buku ============================

    /** Mendaftarkan buku baru milik mahasiswa ini ke katalog. */
    public boolean jualBuku(Buku buku) {
        if (buku == null) return false;
        String sql = "INSERT INTO buku (judul, nama_dosen, mata_kuliah, semester, kategori_mk, "
                + "mode_penawaran, harga, tipe, status, pemilik) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'tersedia', ?)";
        try (Connection c = Koneksi.newConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, buku.getJudul());
            ps.setString(2, buku.getNamaDosen());
            ps.setString(3, buku.getMataKuliah());
            ps.setInt(4, buku.getSemester());
            ps.setString(5, buku.getKategoriMk());
            ps.setString(6, buku.getModePenawaran());
            ps.setDouble(7, buku.getHarga());
            ps.setString(8, buku.getTipe().isEmpty() ? null : buku.getTipe());
            ps.setString(9, username);
            if (ps.executeUpdate() > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        buku.setIdBuku(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[Mahasiswa.jualBuku] " + e.getMessage());
        }
        return false;
    }

    /** Memperbarui detail buku milik sendiri selama masih berstatus 'tersedia'. */
    public String editBuku(Buku buku) {
        if (buku == null || buku.getIdBuku() <= 0) return "Buku tidak valid.";
        try (Connection c = Koneksi.newConnection()) {
            Transaksi.kadaluwarsaOtomatis(c);
            Buku dbBuku = Buku.cariDariId(c, buku.getIdBuku());
            if (dbBuku == null) return "Buku tidak ditemukan.";
            if (!username.equals(dbBuku.getPemilik().getUsername())) {
                return "Anda bukan pemilik buku ini.";
            }
            if (!dbBuku.bisaDiubahPemilik()) {
                return "Buku berstatus '" + dbBuku.getStatus() + "' tidak dapat diubah.";
            }

            String sql = "UPDATE buku SET judul = ?, nama_dosen = ?, mata_kuliah = ?, "
                    + "semester = ?, kategori_mk = ?, mode_penawaran = ?, harga = ?, tipe = ? "
                    + "WHERE id_buku = ? AND pemilik = ? AND status = 'tersedia'";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, buku.getJudul());
                ps.setString(2, buku.getNamaDosen());
                ps.setString(3, buku.getMataKuliah());
                ps.setInt(4, buku.getSemester());
                ps.setString(5, buku.getKategoriMk());
                ps.setString(6, buku.getModePenawaran());
                ps.setDouble(7, buku.getHarga());
                ps.setString(8, buku.getTipe().isEmpty() ? null : buku.getTipe());
                ps.setInt(9, buku.getIdBuku());
                ps.setString(10, username);
                return ps.executeUpdate() > 0 ? "OK" : "Gagal memperbarui buku.";
            }
        } catch (SQLException e) {
            return "Gagal memperbarui buku: " + e.getMessage();
        }
    }

    /** Menarik listing buku milik sendiri ('dihapus') selama masih berstatus 'tersedia'. */
    public String tarikBuku(int idBuku) {
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                Transaksi.kadaluwarsaOtomatis(c);

                String cek = "SELECT pemilik, status FROM buku WHERE id_buku = ? FOR UPDATE";
                try (PreparedStatement ps = c.prepareStatement(cek)) {
                    ps.setInt(1, idBuku);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            return "Buku tidak ditemukan.";
                        }
                        if (!username.equals(rs.getString("pemilik"))) {
                            c.rollback();
                            return "Anda bukan pemilik buku ini.";
                        }
                        if (!"tersedia".equals(rs.getString("status"))) {
                            c.rollback();
                            return "Buku berstatus '" + rs.getString("status") + "' tidak dapat ditarik.";
                        }
                    }
                }

                try (PreparedStatement upd = c.prepareStatement(
                        "UPDATE buku SET status = 'dihapus' WHERE id_buku = ?")) {
                    upd.setInt(1, idBuku);
                    upd.executeUpdate();
                }
                Peminjaman.tolakPermintaanMenungguUntukBuku(c, idBuku);
                try (PreparedStatement tolakTaw = c.prepareStatement(
                        "UPDATE tawaran SET status = 'ditolak' WHERE id_buku = ? AND status = 'menunggu'")) {
                    tolakTaw.setInt(1, idBuku);
                    tolakTaw.executeUpdate();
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
            return "Gagal menarik buku: " + e.getMessage();
        }
    }

    // ============================ Wishlist, Beli & Pinjam ============================

    public boolean tambahWishlist(String judul, String mataKuliah, String namaDosen, int semester) {
        Wishlist wl = new Wishlist(this, judul, mataKuliah, namaDosen, semester,
                LocalDate.now().toString());
        return Wishlist.buatWishlist(wl);
    }

    public String beliBuku(Buku buku) {
        return Transaksi.buatDariPembelianBuku(this, buku);
    }

    public String pinjamBuku(Buku buku, LocalDate tglPinjam, LocalDate tglKembali, String catatan) {
        Peminjaman p = new Peminjaman(buku, this, tglPinjam, tglKembali, catatan);
        return Peminjaman.ajukan(p);
    }

    // ============================ Ringkasan Home ============================

    /** [buku aktif, wishlist aktif, pembelian selesai, pinjaman aktif]. */
    public int[] ambilRingkasanHome() {
        int[] r = new int[4];
        String[] sql = {
                "SELECT COUNT(*) FROM buku WHERE pemilik = ? AND status IN ('tersedia', 'dipesan', 'dipinjam')",
                "SELECT COUNT(*) FROM wishlist WHERE pemohon = ? AND status IN ('aktif', 'menunggu_konfirmasi')",
                "SELECT COUNT(*) FROM transaksi WHERE pembeli = ? AND status = 'selesai'",
                "SELECT COUNT(*) FROM peminjaman WHERE peminjam = ? AND status IN ('menunggu', 'disetujui')"
        };
        try (Connection c = Koneksi.newConnection()) {
            for (int i = 0; i < sql.length; i++) {
                try (PreparedStatement ps = c.prepareStatement(sql[i])) {
                    ps.setString(1, username);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) r[i] = rs.getInt(1);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[Mahasiswa.ambilRingkasanHome] " + e.getMessage());
        }
        return r;
    }

    public void tampilkanHome() {
        int[] r = ambilRingkasanHome();
        System.out.println("=== HOME MAHASISWA ===");
        getDetailProfile();
        System.out.println("----------------------");
        System.out.println("Buku aktif ditawarkan : " + r[0]);
        System.out.println("Wishlist aktif        : " + r[1]);
        System.out.println("Pembelian selesai     : " + r[2]);
        System.out.println("Pinjaman aktif        : " + r[3]);
    }
}
