package prelovedbooks;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

/**
 * Halaman Register — pendaftaran akun khusus Mahasiswa.
 * Akun Admin hanya dibuat lewat seed SQL (schema.sql).
 */
public class Register extends JFrame {

    private final UiComponents.CleanTextField txtNama;
    private final UiComponents.CleanTextField txtNim;
    private final UiComponents.CleanTextField txtUsername;
    private final UiComponents.CleanTextField txtPhone;
    private final UiComponents.CleanTextField txtEmail;
    private final UiComponents.CleanPasswordField txtPassword;
    private final UiComponents.ActionButton btnDaftar;
    private final UiComponents.ActionButton btnKembali;
    private final UiComponents.InlineBanner banner;

    public Register() {
        UiTheme.init();
        setTitle("Daftar Mahasiswa - Preloved Books USU");
        setSize(600, 640);
        setMinimumSize(new Dimension(550, 590));
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                kembaliKeLogin(null);
            }
        });

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(UiTheme.BG_CANVAS);
        root.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        UiComponents.CardPanel card = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 28) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(530, Math.max(d.height, 450));
            }
        };
        card.setLayout(new GridBagLayout());

        // Header
        JPanel headerRow = new JPanel(new BorderLayout(12, 0));
        headerRow.setOpaque(false);
        headerRow.add(new JLabel(UiTheme.brandEmblem(40, 20)), BorderLayout.WEST);

        JPanel titles = new JPanel(new BorderLayout(0, 2));
        titles.setOpaque(false);
        JLabel lblJudul = new JLabel("Daftar Akun Mahasiswa Baru");
        lblJudul.setFont(UiTheme.FONT_TITLE);
        lblJudul.setForeground(UiTheme.TEXT_PRIMARY);
        JLabel lblSub = new JLabel("Khusus mahasiswa aktif Universitas Sumatera Utara");
        lblSub.setFont(UiTheme.FONT_CAPTION);
        lblSub.setForeground(UiTheme.TEXT_SECONDARY);
        titles.add(lblJudul, BorderLayout.NORTH);
        titles.add(lblSub, BorderLayout.CENTER);
        headerRow.add(titles, BorderLayout.CENTER);

        banner = new UiComponents.InlineBanner();

        // Grid 2 kolom yang rapi
        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);

        txtNama = new UiComponents.CleanTextField(14, "Nama lengkap Anda");
        txtNim = new UiComponents.CleanTextField(14, "Contoh: 231402115");
        txtUsername = new UiComponents.CleanTextField(14, "Contoh: siti_ti");
        txtPhone = new UiComponents.CleanTextField(14, "Contoh: 081234567890");
        txtEmail = new UiComponents.CleanTextField(14, "nama@usu.ac.id");
        txtPassword = new UiComponents.CleanPasswordField(14, "Minimal 4 karakter");

        formGrid.add(UiComponents.formField("Nama Lengkap", true, txtNama, null),
                UiComponents.gbc(0, 0, 1, 0.5, new Insets(0, 0, 14, 10)));
        formGrid.add(UiComponents.formField("NIM", true, txtNim, "Hanya angka, unik per mahasiswa"),
                UiComponents.gbc(1, 0, 1, 0.5, new Insets(0, 10, 14, 0)));

        formGrid.add(UiComponents.formField("Username", true, txtUsername, "Dipakai saat login"),
                UiComponents.gbc(0, 1, 1, 0.5, new Insets(0, 0, 14, 10)));
        formGrid.add(UiComponents.formField("Nomor HP / WhatsApp", true, txtPhone, "Untuk koordinasi COD"),
                UiComponents.gbc(1, 1, 1, 0.5, new Insets(0, 10, 14, 0)));

        formGrid.add(UiComponents.formField("Email", true, txtEmail, "Harus memuat '@'"),
                UiComponents.gbc(0, 2, 1, 0.5, new Insets(0, 0, 4, 10)));
        formGrid.add(UiComponents.formField("Kata Sandi", true, txtPassword, null),
                UiComponents.gbc(1, 2, 1, 0.5, new Insets(0, 10, 4, 0)));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        btnKembali = new UiComponents.ActionButton("Kembali ke Login", UiComponents.ButtonVariant.SECONDARY);
        btnDaftar = new UiComponents.ActionButton("Buat Akun Mahasiswa", UiComponents.ButtonVariant.PRIMARY);
        actions.add(btnKembali);
        actions.add(btnDaftar);

        card.add(headerRow, UiComponents.gbc(0, 0, 1, 1.0, new Insets(0, 0, 16, 0)));
        card.add(banner, UiComponents.gbc(0, 1, 1, 1.0, new Insets(0, 0, 12, 0)));
        card.add(formGrid, UiComponents.gbc(0, 2, 1, 1.0, new Insets(0, 0, 18, 0)));
        card.add(actions, UiComponents.gbc(0, 3, 1, 1.0, new Insets(0, 0, 0, 0)));

        GridBagConstraints g = new GridBagConstraints();
        root.add(card, g);
        setContentPane(root);

        getRootPane().setDefaultButton(btnDaftar);
        btnDaftar.addActionListener(e -> prosesRegistrasi());
        btnKembali.addActionListener(e -> kembaliKeLogin(null));
    }

    private void kembaliKeLogin(String notice) {
        new Login(notice).setVisible(true);
        dispose();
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
            banner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                    "Semua kolom bertanda * wajib diisi.", false);
            return;
        }
        if (!nim.matches("\\d+")) {
            banner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                    "NIM harus berupa angka (contoh: 231402115).", false);
            txtNim.requestFocusInWindow();
            return;
        }
        int atIdx = email.indexOf('@');
        if (atIdx <= 0 || atIdx >= email.length() - 1) {
            banner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                    "Format email tidak valid (harus memuat '@' seperti nama@usu.ac.id).", false);
            txtEmail.requestFocusInWindow();
            return;
        }

        banner.hideBanner();
        setLoading(true);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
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
                    return "OK";
                } catch (SQLException e) {
                    String msg = e.getMessage() == null ? "" : e.getMessage();
                    if (msg.contains("Duplicate")) {
                        if (msg.contains("nim")) {
                            return "NIM sudah terdaftar pada akun lain.";
                        }
                        return "Username sudah dipakai, coba username yang lain.";
                    }
                    return "Registrasi gagal: " + msg
                            + " (Pastikan MySQL aktif dan schema.sql sudah diimport.)";
                }
            }

            @Override
            protected void done() {
                setLoading(false);
                try {
                    String res = get();
                    if ("OK".equals(res)) {
                        kembaliKeLogin("Registrasi berhasil untuk @" + username + ". Silakan masuk.");
                    } else {
                        banner.showMessage(UiComponents.InlineBanner.Kind.ERROR, res, false);
                    }
                } catch (Exception ex) {
                    banner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                            "Registrasi gagal: " + ex.getMessage(), false);
                }
            }
        }.execute();
    }

    private void setLoading(boolean loading) {
        btnDaftar.setEnabled(!loading);
        btnKembali.setEnabled(!loading);
        txtNama.setEnabled(!loading);
        txtNim.setEnabled(!loading);
        txtUsername.setEnabled(!loading);
        txtPhone.setEnabled(!loading);
        txtEmail.setEnabled(!loading);
        txtPassword.setEnabled(!loading);
        btnDaftar.setText(loading ? "Mendaftarkan..." : "Buat Akun Mahasiswa");
    }
}
