package prelovedbooks;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Class Admin — aktor pengelola sistem & moderasi.
 *
 * Konsep OOP: PEWARISAN (mewarisi User) + POLIMORFISME (override getDetailProfile).
 * Penonaktifan pengguna dan buku menggunakan soft-delete untuk menjaga riwayat.
 */
public class Admin extends User {

    public Admin(String username, String name, String phoneNumber, String email) {
        this(username, name, phoneNumber, email, "aktif");
    }

    public Admin(String username, String name, String phoneNumber, String email, String statusAkun) {
        super(username, name, phoneNumber, email, statusAkun);
    }

    @Override
    public void getDetailProfile() {
        System.out.println(getRingkasanProfile());
    }

    @Override
    public String getRingkasanProfile() {
        return "Username : " + username + "\n"
                + "Nama     : " + name + "\n"
                + "Role     : Admin\n"
                + "No HP    : " + phoneNumber + "\n"
                + "Email    : " + email + "\n"
                + "Status   : " + statusAkun;
    }

    public static Admin muatDariDb(Connection c, String username) throws SQLException {
        String sql = "SELECT username, name, phone_number, email, status_akun "
                + "FROM user WHERE username = ? AND role = 'admin'";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Admin(
                            rs.getString("username"),
                            rs.getString("name"),
                            rs.getString("phone_number"),
                            rs.getString("email"),
                            rs.getString("status_akun")
                    );
                }
            }
        }
        return null;
    }

    /** Soft-delete akun mahasiswa ('nonaktif') sambil menjaga riwayat & relasi FK. */
    public String deleteUser(String targetUsername) {
        if (targetUsername == null || targetUsername.trim().isEmpty()) {
            return "Username target tidak valid.";
        }
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                String pesan = nonaktifkanUserInternal(c, targetUsername.trim());
                if (!"OK".equals(pesan)) {
                    c.rollback();
                    return pesan;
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
            return "Gagal menonaktifkan pengguna: " + e.getMessage();
        }
    }

    /** Soft-delete listing buku ('dihapus') dan batalkan transaksi/antrean tertunda. */
    public String hapusBuku(int idBuku) {
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                String pesan = hapusBukuInternal(c, idBuku);
                if (!"OK".equals(pesan)) {
                    c.rollback();
                    return pesan;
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
            return "Gagal menghapus buku: " + e.getMessage();
        }
    }

    /** Mengubah status laporan dari 'menunggu' ke 'diproses'. */
    public String prosesLaporan(int idLaporan) {
        try (Connection c = Koneksi.newConnection()) {
            Laporan laporan = Laporan.cariDariId(c, idLaporan);
            if (laporan == null) return "Laporan tidak ditemukan.";
            laporan.tandaiDiproses();

            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE laporan SET status = 'diproses' WHERE id_laporan = ? AND status = 'menunggu'")) {
                ps.setInt(1, idLaporan);
                return ps.executeUpdate() > 0 ? "OK" : "Status laporan sudah berubah.";
            }
        } catch (IllegalStateException e) {
            return e.getMessage();
        } catch (SQLException e) {
            return "Gagal memproses laporan: " + e.getMessage();
        }
    }

    /**
     * Menyelesaikan laporan ('diproses' -> 'selesai' dengan tindakan wajib),
     * opsional menonaktifkan buku/akun terlapor dalam satu transaksi atomik.
     */
    public String selesaikanLaporan(int idLaporan, String tindakan, boolean terapkanPenonaktifan) {
        try (Connection c = Koneksi.newConnection()) {
            c.setAutoCommit(false);
            try {
                Laporan laporan = Laporan.cariDariId(c, idLaporan);
                if (laporan == null) {
                    c.rollback();
                    return "Laporan tidak ditemukan.";
                }
                laporan.tandaiSelesai(tindakan);

                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE laporan SET status = 'selesai', tindakan = ? "
                                + "WHERE id_laporan = ? AND status = 'diproses'")) {
                    ps.setString(1, laporan.getTindakan());
                    ps.setInt(2, idLaporan);
                    if (ps.executeUpdate() == 0) {
                        c.rollback();
                        return "Laporan tidak dalam status 'diproses'.";
                    }
                }

                if (terapkanPenonaktifan) {
                    if ("buku".equals(laporan.getJenisTerlapor()) && laporan.getBukuTerlapor() != null) {
                        hapusBukuInternal(c, laporan.getBukuTerlapor().getIdBuku());
                    } else if ("user".equals(laporan.getJenisTerlapor())
                            && laporan.getUsernameTerlapor() != null) {
                        nonaktifkanUserInternal(c, laporan.getUsernameTerlapor());
                    }
                }

                c.commit();
                return "OK";
            } catch (IllegalStateException | IllegalArgumentException e) {
                c.rollback();
                return e.getMessage();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            return "Gagal menyelesaikan laporan: " + e.getMessage();
        }
    }

    private String nonaktifkanUserInternal(Connection c, String targetUsername) throws SQLException {
        String cek = "SELECT role, status_akun FROM user WHERE username = ? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(cek)) {
            ps.setString(1, targetUsername);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "Pengguna tidak ditemukan.";
                if ("admin".equals(rs.getString("role"))) {
                    return "Akun admin tidak dapat dinonaktifkan lewat modul ini.";
                }
                if ("nonaktif".equals(rs.getString("status_akun"))) {
                    return "Akun pengguna sudah nonaktif.";
                }
            }
        }

        try (PreparedStatement updUser = c.prepareStatement(
                "UPDATE user SET status_akun = 'nonaktif' WHERE username = ?")) {
            updUser.setString(1, targetUsername);
            updUser.executeUpdate();
        }

        // Batalkan transaksi COD yang masih menunggu_konfirmasi melibatkan user ini
        String sqlTx = "SELECT id_transaksi, id_buku, id_tawaran FROM transaksi "
                + "WHERE status = 'menunggu_konfirmasi' AND (pembeli = ? OR pemilik = ?) FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sqlTx)) {
            ps.setString(1, targetUsername);
            ps.setString(2, targetUsername);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int b = rs.getInt("id_buku");
                    Integer idBuku = rs.wasNull() ? null : b;
                    int t = rs.getInt("id_tawaran");
                    Integer idTaw = rs.wasNull() ? null : t;
                    Transaksi.batalkanInternal(c, rs.getInt("id_transaksi"), idBuku, idTaw);
                }
            }
        }

        // Hapus (soft-delete) buku milik user yang belum terjual/dipinjam
        List<Integer> bukuTarget = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id_buku FROM buku WHERE pemilik = ? AND status IN ('tersedia', 'dipesan')")) {
            ps.setString(1, targetUsername);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) bukuTarget.add(rs.getInt("id_buku"));
            }
        }
        for (int idBuku : bukuTarget) {
            hapusBukuInternal(c, idBuku);
        }

        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE peminjaman SET status = 'ditolak' "
                        + "WHERE status = 'menunggu' AND (peminjam = ? OR pemilik = ?)")) {
            ps.setString(1, targetUsername);
            ps.setString(2, targetUsername);
            ps.executeUpdate();
        }

        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE wishlist SET status = 'dihapus' "
                        + "WHERE pemohon = ? AND status IN ('aktif', 'menunggu_konfirmasi')")) {
            ps.setString(1, targetUsername);
            ps.executeUpdate();
        }

        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE tawaran SET status = 'ditolak' WHERE penawar = ? AND status = 'menunggu'")) {
            ps.setString(1, targetUsername);
            ps.executeUpdate();
        }

        return "OK";
    }

    private String hapusBukuInternal(Connection c, int idBuku) throws SQLException {
        String statusBuku;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT status FROM buku WHERE id_buku = ? FOR UPDATE")) {
            ps.setInt(1, idBuku);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return "Buku tidak ditemukan.";
                statusBuku = rs.getString("status");
                if ("dihapus".equals(statusBuku)) {
                    return "Buku sudah berstatus 'dihapus'.";
                }
            }
        }

        if ("dipesan".equals(statusBuku)) {
            String sqlTx = "SELECT id_transaksi, id_tawaran FROM transaksi "
                    + "WHERE id_buku = ? AND status = 'menunggu_konfirmasi' FOR UPDATE";
            try (PreparedStatement ps = c.prepareStatement(sqlTx)) {
                ps.setInt(1, idBuku);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int t = rs.getInt("id_tawaran");
                        Integer idTaw = rs.wasNull() ? null : t;
                        Transaksi.batalkanInternal(c, rs.getInt("id_transaksi"), idBuku, idTaw);
                    }
                }
            }
        }

        try (PreparedStatement upd = c.prepareStatement(
                "UPDATE buku SET status = 'dihapus' WHERE id_buku = ?")) {
            upd.setInt(1, idBuku);
            upd.executeUpdate();
        }

        Peminjaman.tolakPermintaanMenungguUntukBuku(c, idBuku);
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE tawaran SET status = 'ditolak' WHERE id_buku = ? AND status = 'menunggu'")) {
            ps.setInt(1, idBuku);
            ps.executeUpdate();
        }
        return "OK";
    }

    /** Daftar seluruh akun mahasiswa untuk tabel kelola pengguna Admin. */
    public List<Mahasiswa> daftarSemuaMahasiswa() {
        List<Mahasiswa> daftar = new ArrayList<>();
        String sql = "SELECT username, name, phone_number, email, nim, status_akun "
                + "FROM user WHERE role = 'mahasiswa' ORDER BY username";
        try (Connection c = Koneksi.newConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                daftar.add(new Mahasiswa(
                        rs.getString("username"),
                        rs.getString("name"),
                        rs.getString("phone_number"),
                        rs.getString("email"),
                        rs.getString("nim"),
                        rs.getString("status_akun")
                ));
            }
        } catch (SQLException e) {
            System.err.println("[Admin.daftarSemuaMahasiswa] " + e.getMessage());
        }
        return daftar;
    }

    /** Daftar seluruh buku (termasuk terjual/dipinjam/dihapus) untuk monitoring Admin. */
    public List<Buku> daftarSemuaBuku() {
        List<Buku> daftar = new ArrayList<>();
        String sql = "SELECT * FROM buku ORDER BY id_buku DESC";
        try (Connection c = Koneksi.newConnection()) {
            Transaksi.kadaluwarsaOtomatis(c);
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(Buku.petakan(c, rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[Admin.daftarSemuaBuku] " + e.getMessage());
        }
        return daftar;
    }
}
