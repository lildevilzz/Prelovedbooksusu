package prelovedbooks;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.SwingWorker;

/**
 * Halaman Login — GUI modul Autentikasi (Mahasiswa & Admin).
 */
public class Login extends JFrame {

    private final UiComponents.CleanTextField txtUsername;
    private final UiComponents.CleanPasswordField txtPassword;
    private final UiComponents.ActionButton btnMasuk;
    private final UiComponents.ActionButton btnDaftar;
    private final UiComponents.InlineBanner banner;

    public Login() {
        this(null);
    }

    public Login(String initialNotice) {
        UiTheme.init();
        setTitle("Masuk - Preloved Books USU");
        setSize(490, 580);
        setMinimumSize(new Dimension(450, 540));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(UiTheme.BG_CANVAS);
        root.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        UiComponents.CardPanel card = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 28) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(412, Math.max(d.height, 430));
            }
        };
        card.setLayout(new GridBagLayout());

        // Brand & judul
        JPanel brandRow = new JPanel(new BorderLayout(12, 0));
        brandRow.setOpaque(false);
        JLabel emblem = new JLabel(UiTheme.brandEmblem(42, 22));
        brandRow.add(emblem, BorderLayout.WEST);

        JPanel titles = new JPanel(new BorderLayout(0, 2));
        titles.setOpaque(false);
        JLabel lblApp = new JLabel("Preloved Books USU");
        lblApp.setFont(UiTheme.FONT_DISPLAY);
        lblApp.setForeground(UiTheme.TEXT_PRIMARY);
        JLabel lblSub = new JLabel("Jual-beli & pinjam buku kuliah mahasiswa USU");
        lblSub.setFont(UiTheme.FONT_CAPTION);
        lblSub.setForeground(UiTheme.TEXT_SECONDARY);
        titles.add(lblApp, BorderLayout.NORTH);
        titles.add(lblSub, BorderLayout.CENTER);
        brandRow.add(titles, BorderLayout.CENTER);

        banner = new UiComponents.InlineBanner();

        txtUsername = new UiComponents.CleanTextField(20, "Masukkan username Anda");
        txtPassword = new UiComponents.CleanPasswordField(20, "Masukkan kata sandi");

        JPanel fieldUser = UiComponents.formField("Username", true, txtUsername, null);
        JPanel fieldPass = UiComponents.formField("Kata Sandi", true, txtPassword, null);

        btnMasuk = new UiComponents.ActionButton("Masuk", UiComponents.ButtonVariant.PRIMARY);
        btnMasuk.setPreferredSize(new Dimension(330, 40));

        JSeparator sep = new JSeparator();
        sep.setForeground(UiTheme.BORDER);

        JLabel lblBelum = new JLabel("Belum memiliki akun mahasiswa?");
        lblBelum.setFont(UiTheme.FONT_CAPTION);
        lblBelum.setForeground(UiTheme.TEXT_SECONDARY);

        btnDaftar = new UiComponents.ActionButton("Daftar Akun Mahasiswa",
                UiComponents.ButtonVariant.SECONDARY, UiTheme.IconType.USER);
        btnDaftar.setPreferredSize(new Dimension(330, 38));

        card.add(brandRow, UiComponents.gbc(0, 0, 1, 1.0, new Insets(0, 0, 16, 0)));
        card.add(banner, UiComponents.gbc(0, 1, 1, 1.0, new Insets(0, 0, 12, 0)));
        card.add(fieldUser, UiComponents.gbc(0, 2, 1, 1.0, new Insets(0, 0, 14, 0)));
        card.add(fieldPass, UiComponents.gbc(0, 3, 1, 1.0, new Insets(0, 0, 18, 0)));
        card.add(btnMasuk, UiComponents.gbc(0, 4, 1, 1.0, new Insets(0, 0, 18, 0)));
        card.add(sep, UiComponents.gbc(0, 5, 1, 1.0, new Insets(0, 0, 14, 0)));
        card.add(lblBelum, UiComponents.gbc(0, 6, 1, 1.0, new Insets(0, 0, 8, 0)));
        card.add(btnDaftar, UiComponents.gbc(0, 7, 1, 1.0, new Insets(0, 0, 0, 0)));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0, 0, 0, 0);
        root.add(card, g);
        setContentPane(root);

        getRootPane().setDefaultButton(btnMasuk);

        btnMasuk.addActionListener(e -> prosesLogin());
        txtPassword.addActionListener(e -> prosesLogin());
        btnDaftar.addActionListener(e -> {
            new Register().setVisible(true);
            dispose();
        });

        if (initialNotice != null && !initialNotice.trim().isEmpty()) {
            banner.showMessage(UiComponents.InlineBanner.Kind.SUCCESS, initialNotice, true);
        }
    }

    private void prosesLogin() {
        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            banner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                    "Username dan kata sandi wajib diisi.", false);
            if (username.isEmpty()) {
                txtUsername.requestFocusInWindow();
            } else {
                txtPassword.getPasswordField().requestFocusInWindow();
            }
            return;
        }

        banner.hideBanner();
        setLoading(true);

        new SwingWorker<LoginOutcome, Void>() {
            @Override
            protected LoginOutcome doInBackground() {
                String sql = "SELECT password, role, status_akun FROM user WHERE username = ?";
                try (Connection c = Koneksi.newConnection();
                     PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, username);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getString("password").equals(password)) {
                            if (!"aktif".equalsIgnoreCase(rs.getString("status_akun"))) {
                                return LoginOutcome.fail("Akun Anda telah dinonaktifkan oleh Admin.");
                            }
                            String role = rs.getString("role");
                            if ("mahasiswa".equalsIgnoreCase(role)) {
                                return LoginOutcome.mahasiswa(Mahasiswa.muatDariDb(c, username));
                            }
                            return LoginOutcome.admin(Admin.muatDariDb(c, username));
                        }
                        return LoginOutcome.fail("Username atau kata sandi tidak sesuai.");
                    }
                } catch (SQLException e) {
                    return LoginOutcome.fail("Koneksi database gagal: " + e.getMessage()
                            + " (Pastikan MySQL aktif dan schema.sql sudah diimport.)");
                }
            }

            @Override
            protected void done() {
                setLoading(false);
                try {
                    LoginOutcome out = get();
                    if (out.error != null) {
                        banner.showMessage(UiComponents.InlineBanner.Kind.ERROR, out.error, false);
                        return;
                    }
                    if (out.mahasiswa != null) {
                        new HomeMahasiswa(out.mahasiswa).setVisible(true);
                    } else if (out.admin != null) {
                        new HomeAdmin(out.admin).setVisible(true);
                    } else {
                        banner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                                "Profil akun tidak dapat dimuat.", false);
                        return;
                    }
                    dispose();
                } catch (Exception ex) {
                    banner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                            "Terjadi kesalahan saat masuk: " + ex.getMessage(), false);
                }
            }
        }.execute();
    }

    private void setLoading(boolean loading) {
        btnMasuk.setEnabled(!loading);
        btnDaftar.setEnabled(!loading);
        txtUsername.setEnabled(!loading);
        txtPassword.setEnabled(!loading);
        btnMasuk.setText(loading ? "Memeriksa akun..." : "Masuk");
    }

    private static final class LoginOutcome {
        final Mahasiswa mahasiswa;
        final Admin admin;
        final String error;

        private LoginOutcome(Mahasiswa mahasiswa, Admin admin, String error) {
            this.mahasiswa = mahasiswa;
            this.admin = admin;
            this.error = error;
        }

        static LoginOutcome mahasiswa(Mahasiswa m) { return new LoginOutcome(m, null, null); }
        static LoginOutcome admin(Admin a) { return new LoginOutcome(null, a, null); }
        static LoginOutcome fail(String msg) { return new LoginOutcome(null, null, msg); }
    }

    public static void main(String[] args) {
        UiTheme.init();
        java.awt.EventQueue.invokeLater(() -> new Login().setVisible(true));
    }
}
