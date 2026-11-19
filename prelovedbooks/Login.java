package prelovedbooks;

import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * Halaman Login — GUI modul Autentikasi (Mahasiswa & Admin).
 */
public class Login extends JFrame {

    private JTextField txtUsername;
    private JPasswordField txtPassword;

    public Login() {
        setTitle("Login - Preloved Books USU");
        setSize(380, 240);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel judul = new JLabel("Preloved Books USU", JLabel.CENTER);
        judul.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        panel.add(judul, g);
        g.gridwidth = 1;

        g.gridx = 0; g.gridy = 1; panel.add(new JLabel("Username"), g);
        g.gridx = 1; g.gridy = 1; txtUsername = new JTextField(16); panel.add(txtUsername, g);

        g.gridx = 0; g.gridy = 2; panel.add(new JLabel("Password"), g);
        g.gridx = 1; g.gridy = 2; txtPassword = new JPasswordField(16); panel.add(txtPassword, g);

        JButton btnMasuk = new JButton("Masuk");
        g.gridx = 0; g.gridy = 3; panel.add(btnMasuk, g);

        JButton btnDaftar = new JButton("Daftar Mahasiswa");
        g.gridx = 1; g.gridy = 3; panel.add(btnDaftar, g);

        add(panel);

        btnMasuk.addActionListener(e -> prosesLogin());
        btnDaftar.addActionListener(e -> {
            new Register().setVisible(true);
            dispose();
        });
    }

    private void prosesLogin() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username dan password wajib diisi.");
            return;
        }

        String sql = "SELECT password, role, name, status_akun FROM user WHERE username = ?";
        try (Connection c = Koneksi.newConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getString("password").equals(password)) {
                    if (!"aktif".equalsIgnoreCase(rs.getString("status_akun"))) {
                        JOptionPane.showMessageDialog(this,
                                "Akun Anda telah dinonaktifkan oleh Admin.");
                        return;
                    }
                    String role = rs.getString("role");
                    if ("mahasiswa".equalsIgnoreCase(role)) {
                        Mahasiswa mhs = Mahasiswa.muatDariDb(c, username);
                        new HomeMahasiswa(mhs).setVisible(true);
                    } else {
                        Admin admin = Admin.muatDariDb(c, username);
                        new HomeAdmin(admin).setVisible(true);
                    }
                    dispose();
                } else {
                    JOptionPane.showMessageDialog(this, "Username atau password salah.");
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Login gagal: " + e.getMessage()
                    + "\n(Cek MySQL aktif dan schema.sql sudah diimport.)");
        }
    }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> new Login().setVisible(true));
    }
}
