package prelovedbooks;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * Halaman Register — pendaftaran akun khusus Mahasiswa.
 * Akun Admin hanya dibuat lewat seed SQL (schema.sql).
 */
public class Register extends JFrame {

    private JTextField txtNama;
    private JTextField txtNim;
    private JTextField txtUsername;
    private JTextField txtPhone;
    private JTextField txtEmail;
    private JPasswordField txtPassword;

    public Register() {
        setTitle("Register Mahasiswa - Preloved Books USU");
        setSize(420, 400);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                kembaliKeLogin();
            }
        });

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel judul = new JLabel("Daftar Akun Mahasiswa Baru", JLabel.CENTER);
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        panel.add(judul, g);
        g.gridwidth = 1;

        String[][] fields = {
            {"Nama Lengkap", "txtNama"},
            {"NIM (Angka)", "txtNim"},
            {"Username", "txtUsername"},
            {"Nomor HP", "txtPhone"},
            {"Email", "txtEmail"},
            {"Password", "txtPassword"},
        };
        int y = 1;
        for (String[] f : fields) {
            g.gridx = 0; g.gridy = y; panel.add(new JLabel(f[0]), g);
            g.gridx = 1; g.gridy = y;
            JTextField field = "txtPassword".equals(f[1])
                    ? new JPasswordField(16) : new JTextField(16);
            panel.add(field, g);
            simpanReferensi(f[1], field);
            y++;
        }

        JButton btnDaftar = new JButton("Daftar");
        JButton btnKembali = new JButton("Kembali ke Login");
        g.gridx = 0; g.gridy = y; g.gridwidth = 1; panel.add(btnKembali, g);
        g.gridx = 1; g.gridy = y; panel.add(btnDaftar, g);
        add(panel);

        btnDaftar.addActionListener(e -> prosesRegistrasi());
        btnKembali.addActionListener(e -> kembaliKeLogin());
    }

    private void kembaliKeLogin() {
        new Login().setVisible(true);
        dispose();
    }

    private void simpanReferensi(String nama, JTextField field) {
        switch (nama) {
            case "txtNama": txtNama = field; break;
            case "txtNim": txtNim = field; break;
            case "txtUsername": txtUsername = field; break;
            case "txtPhone": txtPhone = field; break;
            case "txtEmail": txtEmail = field; break;
            case "txtPassword": txtPassword = (JPasswordField) field; break;
        }
    }

    private void prosesRegistrasi() {
        String nama = txtNama.getText().trim();
        String nim = txtNim.getText().trim();
        String username = txtUsername.getText().trim();
        String phone = txtPhone.getText().trim();
        String email = txtEmail.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (nama.isEmpty() || nim.isEmpty() || username.isEmpty()
                || phone.isEmpty() || email.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Semua kolom wajib diisi.");
            return;
        }
        if (!nim.matches("\\d+")) {
            JOptionPane.showMessageDialog(this, "NIM harus berupa angka.");
            return;
        }
        int atIdx = email.indexOf('@');
        if (atIdx <= 0 || atIdx >= email.length() - 1) {
            JOptionPane.showMessageDialog(this, "Format email tidak valid (harus memuat '@').");
            return;
        }

        String sql = "INSERT INTO user (username, name, phone_number, email, "
                   + "password, nim, role, status_akun) VALUES (?, ?, ?, ?, ?, ?, 'mahasiswa', 'aktif')";
        try (Connection c = Koneksi.newConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, nama);
            ps.setString(3, phone);
            ps.setString(4, email);
            ps.setString(5, password);
            ps.setString(6, nim);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Registrasi berhasil, silakan login.");
            kembaliKeLogin();
        } catch (SQLException e) {
            String msg = e.getMessage() == null ? "" : e.getMessage();
            if (msg.contains("Duplicate")) {
                if (msg.contains("nim")) {
                    JOptionPane.showMessageDialog(this, "NIM sudah terdaftar pada akun lain.");
                } else {
                    JOptionPane.showMessageDialog(this, "Username sudah dipakai, coba yang lain.");
                }
            } else {
                JOptionPane.showMessageDialog(this,
                        "Registrasi gagal: " + msg
                        + "\n(Cek MySQL aktif dan schema.sql sudah diimport.)");
            }
        }
    }
}
