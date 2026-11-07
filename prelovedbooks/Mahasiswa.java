package prelovedbooks;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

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

}
