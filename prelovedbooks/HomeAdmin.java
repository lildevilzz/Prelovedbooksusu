package prelovedbooks;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * HomeAdmin — Dashboard GUI Swing untuk Admin
 * (Kelola Laporan, Kelola Pengguna, Kelola Buku, Profil Admin).
 */
public class HomeAdmin extends JFrame {

    private static final String PAGE_LAPORAN  = "laporan";
    private static final String PAGE_PENGGUNA = "pengguna";
    private static final String PAGE_BUKU     = "buku";
    private static final String PAGE_PROFIL   = "profil";

    private final Admin admin;

    // App shell
    private final CardLayout contentCards = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentCards);
    private final JLabel lblPageTitle = new JLabel("Kelola Laporan");
    private final JLabel lblPageSubtitle = new JLabel("Tindak lanjuti laporan buku dan akun bermasalah dari mahasiswa");
    private final JLabel lblLastSync = new JLabel(" ");
    private final UiComponents.InlineBanner banner = new UiComponents.InlineBanner();
    private final UiComponents.ActionButton btnRefresh = new UiComponents.ActionButton(
            "Muat Ulang", UiComponents.ButtonVariant.SECONDARY, UiTheme.IconType.REFRESH);

    private UiComponents.SidebarButton navLaporan;
    private UiComponents.SidebarButton navPengguna;
    private UiComponents.SidebarButton navBuku;
    private UiComponents.SidebarButton navProfil;

    // KPI Cards
    private UiComponents.StatCard statLapAktif;
    private UiComponents.StatCard statLapSelesai;
    private UiComponents.StatCard statUserAktif;
    private UiComponents.StatCard statBukuTersedia;

    // Tab 1: Laporan
    private DefaultTableModel modelLaporan;
    private UiComponents.CleanTable tblLaporan;
    private List<Laporan> cacheLaporan = new ArrayList<>();
    private List<Laporan> displayedLaporan = new ArrayList<>();
    private UiComponents.CleanTextField txtCariLaporan;
    private JComboBox<String> cmbFilterLap;
    private UiComponents.ActionButton btnProsesLap, btnSelesaiLap, btnDetailLap;

    // Tab 2: Pengguna
    private DefaultTableModel modelUser;
    private UiComponents.CleanTable tblUser;
    private List<Mahasiswa> cacheUser = new ArrayList<>();
    private List<Mahasiswa> displayedUser = new ArrayList<>();
    private UiComponents.CleanTextField txtCariUser;
    private UiComponents.ActionButton btnNonaktifUser;

    // Tab 3: Buku
    private DefaultTableModel modelBuku;
    private UiComponents.CleanTable tblBuku;
    private List<Buku> cacheBuku = new ArrayList<>();
    private List<Buku> displayedBuku = new ArrayList<>();
    private UiComponents.CleanTextField txtCariBuku;
    private JComboBox<String> cmbFilterStatusBuku;
    private UiComponents.ActionButton btnHapusBuku;

    public HomeAdmin(Admin admin) {
        UiTheme.init();
        this.admin = admin;
        setTitle("Preloved Books USU - Admin (" + admin.getUsername() + ")");
        setSize(1140, 720);
        setMinimumSize(new Dimension(940, 620));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UiTheme.BG_CANVAS);
        root.add(buatSidebar(), BorderLayout.WEST);
        root.add(buatWorkspace(), BorderLayout.CENTER);
        setContentPane(root);

        tampilkanHalaman(PAGE_LAPORAN, navLaporan,
                "Kelola Laporan Moderasi",
                "Tinjau, proses, dan selesaikan laporan buku atau akun mahasiswa");

        muatSemuaData(false);
    }

    // ==================== SHELL & SIDEBAR ====================

    private JPanel buatSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UiTheme.BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(UiTheme.SIDEBAR_WIDTH, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UiTheme.BORDER));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBorder(BorderFactory.createEmptyBorder(18, 16, 12, 16));

        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(new JLabel(UiTheme.brandEmblem(34, 18)), BorderLayout.WEST);

        JPanel brandTxt = new JPanel(new BorderLayout(0, 1));
        brandTxt.setOpaque(false);
        JLabel lblApp = new JLabel("Preloved Books");
        lblApp.setFont(UiTheme.FONT_BODY_BOLD);
        lblApp.setForeground(UiTheme.TEXT_PRIMARY);
        JLabel lblRole = new JLabel("Panel Admin USU");
        lblRole.setFont(UiTheme.FONT_CAPTION);
        lblRole.setForeground(UiTheme.TEXT_SECONDARY);
        brandTxt.add(lblApp, BorderLayout.NORTH);
        brandTxt.add(lblRole, BorderLayout.CENTER);
        brand.add(brandTxt, BorderLayout.CENTER);

        top.add(brand);
        top.add(UiComponents.vGap(18));

        JLabel lblMenu = new JLabel("MODERASI SISTEM");
        lblMenu.setFont(UiTheme.FONT_BADGE);
        lblMenu.setForeground(UiTheme.TEXT_SECONDARY);
        lblMenu.setBorder(BorderFactory.createEmptyBorder(0, 8, 6, 0));
        lblMenu.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(lblMenu);

        navLaporan = new UiComponents.SidebarButton("Kelola Laporan", UiTheme.IconType.SHIELD);
        navPengguna = new UiComponents.SidebarButton("Kelola Pengguna", UiTheme.IconType.USERS);
        navBuku = new UiComponents.SidebarButton("Kelola Buku", UiTheme.IconType.BOOK);
        navProfil = new UiComponents.SidebarButton("Profil Admin", UiTheme.IconType.USER);

        navLaporan.setAlignmentX(Component.LEFT_ALIGNMENT);
        navPengguna.setAlignmentX(Component.LEFT_ALIGNMENT);
        navBuku.setAlignmentX(Component.LEFT_ALIGNMENT);
        navProfil.setAlignmentX(Component.LEFT_ALIGNMENT);

        top.add(navLaporan);
        top.add(UiComponents.vGap(4));
        top.add(navPengguna);
        top.add(UiComponents.vGap(4));
        top.add(navBuku);
        top.add(UiComponents.vGap(4));
        top.add(navProfil);

        navLaporan.addActionListener(e -> tampilkanHalaman(PAGE_LAPORAN, navLaporan,
                "Kelola Laporan Moderasi",
                "Tinjau, proses, dan selesaikan laporan buku atau akun mahasiswa"));
        navPengguna.addActionListener(e -> tampilkanHalaman(PAGE_PENGGUNA, navPengguna,
                "Kelola Pengguna Mahasiswa",
                "Pantau akun terdaftar dan nonaktifkan akun yang melanggar aturan"));
        navBuku.addActionListener(e -> tampilkanHalaman(PAGE_BUKU, navBuku,
                "Kelola Listing Buku",
                "Monitoring seluruh listing buku beserta status transaksi/peminjaman"));
        navProfil.addActionListener(e -> tampilkanHalaman(PAGE_PROFIL, navProfil,
                "Profil Administrator",
                "Detail akun pengelola sistem Preloved Books USU"));

        sidebar.add(top, BorderLayout.NORTH);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));

        JSeparator sep = new JSeparator();
        sep.setForeground(UiTheme.BORDER);
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        bottom.add(sep);
        bottom.add(UiComponents.vGap(12));

        JPanel userBox = new JPanel(new BorderLayout(10, 0));
        userBox.setOpaque(false);
        userBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        userBox.setBorder(BorderFactory.createEmptyBorder(0, 4, 10, 4));
        userBox.add(UiComponents.avatarBadge(admin.getName(), 34,
                UiTheme.INFO_BG, UiTheme.INFO_FG), BorderLayout.WEST);

        JPanel uInfo = new JPanel(new BorderLayout(0, 1));
        uInfo.setOpaque(false);
        JLabel lblNama = new JLabel(admin.getName());
        lblNama.setFont(UiTheme.FONT_BODY_BOLD);
        lblNama.setForeground(UiTheme.TEXT_PRIMARY);
        JLabel lblMeta = new JLabel("@" + admin.getUsername() + " • Admin");
        lblMeta.setFont(UiTheme.FONT_CAPTION);
        lblMeta.setForeground(UiTheme.TEXT_SECONDARY);
        uInfo.add(lblNama, BorderLayout.NORTH);
        uInfo.add(lblMeta, BorderLayout.CENTER);
        userBox.add(uInfo, BorderLayout.CENTER);
        bottom.add(userBox);

        UiComponents.SidebarButton btnLogout = new UiComponents.SidebarButton("Keluar", UiTheme.IconType.LOGOUT);
        btnLogout.setDangerStyle(true);
        btnLogout.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnLogout.addActionListener(e -> {
            new Login().setVisible(true);
            dispose();
        });
        bottom.add(btnLogout);

        sidebar.add(bottom, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buatWorkspace() {
        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setBackground(UiTheme.BG_CANVAS);

        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setBackground(UiTheme.BG_CARD);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JPanel titles = new JPanel(new BorderLayout(0, 3));
        titles.setOpaque(false);
        lblPageTitle.setFont(UiTheme.FONT_TITLE);
        lblPageTitle.setForeground(UiTheme.TEXT_PRIMARY);
        lblPageSubtitle.setFont(UiTheme.FONT_CAPTION);
        lblPageSubtitle.setForeground(UiTheme.TEXT_SECONDARY);
        titles.add(lblPageTitle, BorderLayout.NORTH);
        titles.add(lblPageSubtitle, BorderLayout.CENTER);

        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightTop.setOpaque(false);
        lblLastSync.setFont(UiTheme.FONT_CAPTION);
        lblLastSync.setForeground(UiTheme.TEXT_SECONDARY);
        btnRefresh.addActionListener(e -> muatSemuaData(true));
        rightTop.add(lblLastSync);
        rightTop.add(btnRefresh);

        topBar.add(titles, BorderLayout.CENTER);
        topBar.add(rightTop, BorderLayout.EAST);

        JPanel bodyWrap = new JPanel(new BorderLayout(0, 12));
        bodyWrap.setBackground(UiTheme.BG_CANVAS);
        bodyWrap.setBorder(BorderFactory.createEmptyBorder(16, 24, 20, 24));

        // KPI strip + inline banner di atas
        JPanel topStack = new JPanel();
        topStack.setOpaque(false);
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 12, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        statLapAktif = new UiComponents.StatCard("Laporan Aktif", UiTheme.IconType.ALERT,
                UiTheme.WARN_BG, UiTheme.WARN_FG);
        statLapSelesai = new UiComponents.StatCard("Laporan Selesai", UiTheme.IconType.CHECK,
                UiTheme.SUCCESS_BG, UiTheme.SUCCESS_FG);
        statUserAktif = new UiComponents.StatCard("Mahasiswa Aktif", UiTheme.IconType.USERS,
                UiTheme.INFO_BG, UiTheme.INFO_FG);
        statBukuTersedia = new UiComponents.StatCard("Buku Tersedia", UiTheme.IconType.BOOK,
                UiTheme.PRIMARY_SOFT, UiTheme.PRIMARY);
        kpiGrid.add(statLapAktif);
        kpiGrid.add(statLapSelesai);
        kpiGrid.add(statUserAktif);
        kpiGrid.add(statBukuTersedia);

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        topStack.add(kpiGrid);
        topStack.add(UiComponents.vGap(10));
        topStack.add(banner);

        bodyWrap.add(topStack, BorderLayout.NORTH);

        contentPanel.setOpaque(false);
        contentPanel.add(buatTabLaporan(), PAGE_LAPORAN);
        contentPanel.add(buatTabPengguna(), PAGE_PENGGUNA);
        contentPanel.add(buatTabBuku(), PAGE_BUKU);
        contentPanel.add(buatTabProfil(), PAGE_PROFIL);
        bodyWrap.add(contentPanel, BorderLayout.CENTER);

        workspace.add(topBar, BorderLayout.NORTH);
        workspace.add(bodyWrap, BorderLayout.CENTER);
        return workspace;
    }

    private void tampilkanHalaman(String key, UiComponents.SidebarButton activeBtn,
                                  String title, String subtitle) {
        navLaporan.setActive(navLaporan == activeBtn);
        navPengguna.setActive(navPengguna == activeBtn);
        navBuku.setActive(navBuku == activeBtn);
        navProfil.setActive(navProfil == activeBtn);

        lblPageTitle.setText(title);
        lblPageSubtitle.setText(subtitle);
        contentCards.show(contentPanel, key);
    }

    // ==================== TAB 1: KELOLA LAPORAN ====================

    private JPanel buatTabLaporan() {
        UiComponents.CardPanel card = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        card.setLayout(new BorderLayout(0, 12));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        txtCariLaporan = new UiComponents.CleanTextField(16, "Cari pelapor, target, atau alasan...");

        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightGroup.setOpaque(false);
        cmbFilterLap = UiComponents.styleComboBox(new JComboBox<>(new String[]{
            "Semua Status", "menunggu", "diproses", "selesai"
        }));
        btnDetailLap = new UiComponents.ActionButton("Detail", UiComponents.ButtonVariant.GHOST,
                UiTheme.IconType.INFO);
        btnProsesLap = new UiComponents.ActionButton("Proses", UiComponents.ButtonVariant.SECONDARY);
        btnSelesaiLap = new UiComponents.ActionButton("Selesaikan",
                UiComponents.ButtonVariant.PRIMARY, UiTheme.IconType.CHECK);
        rightGroup.add(cmbFilterLap);
        rightGroup.add(btnDetailLap);
        rightGroup.add(btnProsesLap);
        rightGroup.add(btnSelesaiLap);

        toolbar.add(txtCariLaporan, BorderLayout.CENTER);
        toolbar.add(rightGroup, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH);

        modelLaporan = buatModel(new String[]{
            "ID", "Pelapor", "Jenis", "Target", "Alasan", "Status", "Tindakan", "Tanggal"
        });
        tblLaporan = new UiComponents.CleanTable(modelLaporan);
        tblLaporan.setEmptyState("Belum ada laporan yang sesuai",
                "Laporan moderasi dari mahasiswa akan muncul di sini.");
        tblLaporan.getColumnModel().getColumn(0).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblLaporan.getColumnModel().getColumn(2).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        tblLaporan.getColumnModel().getColumn(5).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        UiComponents.setColumnWidths(tblLaporan, 48, 92, 102, 156, 162, 110, 130, 162);
        card.add(UiComponents.wrapTable(tblLaporan), BorderLayout.CENTER);

        txtCariLaporan.getDocument().addDocumentListener(new SimpleDocListener(this::renderLaporanFiltered));
        cmbFilterLap.addActionListener(e -> renderLaporanFiltered());
        tblLaporan.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiStatusAksiLaporan();
        });

        btnDetailLap.addActionListener(e -> aksiLihatDetailLaporan());
        btnProsesLap.addActionListener(e -> aksiProsesLaporan());
        btnSelesaiLap.addActionListener(e -> aksiSelesaikanLaporan());

        perbaruiStatusAksiLaporan();
        return card;
    }

    private void perbaruiStatusAksiLaporan() {
        int row = tblLaporan.getSelectedRow();
        Laporan l = (row >= 0 && row < displayedLaporan.size()) ? displayedLaporan.get(row) : null;
        btnDetailLap.setEnabled(l != null);
        btnProsesLap.setEnabled(l != null && "menunggu".equals(l.getStatus()));
        btnSelesaiLap.setEnabled(l != null && "diproses".equals(l.getStatus()));
    }

    private void renderLaporanFiltered() {
        String kw = txtCariLaporan == null ? "" : txtCariLaporan.getText().trim().toLowerCase();
        String statusFilter = cmbFilterLap == null || cmbFilterLap.getSelectedIndex() == 0
                ? "" : (String) cmbFilterLap.getSelectedItem();

        displayedLaporan = new ArrayList<>();
        for (Laporan l : cacheLaporan) {
            if (!statusFilter.isEmpty() && !statusFilter.equalsIgnoreCase(l.getStatus())) continue;
            String target = formatTargetLaporan(l);
            if (kw.isEmpty()
                    || l.getPelapor().getUsername().toLowerCase().contains(kw)
                    || target.toLowerCase().contains(kw)
                    || l.getAlasan().toLowerCase().contains(kw)) {
                displayedLaporan.add(l);
            }
        }

        modelLaporan.setRowCount(0);
        for (Laporan l : displayedLaporan) {
            modelLaporan.addRow(new Object[]{
                l.getIdLaporan(),
                "@" + l.getPelapor().getUsername(),
                l.getJenisTerlapor(),
                formatTargetLaporan(l),
                l.getAlasan(),
                l.getStatus(),
                l.getTindakan(),
                UiComponents.formatTimestamp(l.getTanggalLapor())
            });
        }
        perbaruiStatusAksiLaporan();
    }

    private String formatTargetLaporan(Laporan l) {
        if ("buku".equals(l.getJenisTerlapor())) {
            return l.getBukuTerlapor() == null
                    ? "-"
                    : "#" + l.getBukuTerlapor().getIdBuku() + " " + l.getBukuTerlapor().getJudul();
        }
        return "@" + l.getUsernameTerlapor();
    }

    private void aksiLihatDetailLaporan() {
        int row = tblLaporan.getSelectedRow();
        if (row < 0 || row >= displayedLaporan.size()) return;
        Laporan l = displayedLaporan.get(row);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(UiComponents.detailRow("ID Laporan", "#" + l.getIdLaporan()));
        body.add(UiComponents.detailRow("Pelapor", l.getPelapor().getName() + " (@" + l.getPelapor().getUsername() + ")"));
        body.add(UiComponents.detailRow("Jenis Target", l.getJenisTerlapor()));
        body.add(UiComponents.detailRow("Target Terlapor", formatTargetLaporan(l)));
        body.add(UiComponents.detailRow("Alasan Laporan", l.getAlasan()));
        body.add(UiComponents.detailRow("Status", l.getStatus()));
        body.add(UiComponents.detailRow("Tindakan Admin", l.getTindakan()));
        body.add(UiComponents.detailRow("Tanggal Lapor", UiComponents.formatTimestamp(l.getTanggalLapor())));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        UiComponents.ActionButton btnTutup = new UiComponents.ActionButton("Tutup", UiComponents.ButtonVariant.PRIMARY);
        footer.add(btnTutup);
        JDialog d = UiComponents.createModal(this, "Detail Laporan #" + l.getIdLaporan(),
                "Ringkasan lengkap laporan moderasi", body, footer, 480);
        d.getRootPane().setDefaultButton(btnTutup);
        btnTutup.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }

    private void aksiProsesLaporan() {
        int row = tblLaporan.getSelectedRow();
        if (row < 0 || row >= displayedLaporan.size()) return;
        int idLap = displayedLaporan.get(row).getIdLaporan();
        jalankanAksiBg(() -> admin.prosesLaporan(idLap),
                "Laporan #" + idLap + " ditandai 'diproses'.");
    }

    private void aksiSelesaikanLaporan() {
        int row = tblLaporan.getSelectedRow();
        if (row < 0 || row >= displayedLaporan.size()) return;
        Laporan lap = displayedLaporan.get(row);

        UiComponents.InlineBanner dlgBanner = new UiComponents.InlineBanner();
        UiComponents.CleanTextField txtTindakan = new UiComponents.CleanTextField(26,
                "Contoh: Listing dihapus karena tidak sesuai deskripsi");
        JCheckBox chkNonaktif = new JCheckBox("Sekaligus nonaktifkan akun/buku terlapor (soft-delete)");
        chkNonaktif.setFont(UiTheme.FONT_BODY);
        chkNonaktif.setForeground(UiTheme.TEXT_PRIMARY);
        chkNonaktif.setOpaque(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.add(dlgBanner, UiComponents.gbc(0, 0, 1, 1.0, new Insets(0, 0, 10, 0)));
        form.add(UiComponents.formField("Catatan Tindakan Admin", true, txtTindakan,
                "Wajib dicatat sebagai jejak moderasi"),
                UiComponents.gbc(0, 1, 1, 1.0, new Insets(0, 0, 12, 0)));
        form.add(chkNonaktif, UiComponents.gbc(0, 2, 1, 1.0, new Insets(0, 0, 0, 0)));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        UiComponents.ActionButton btnBatal = new UiComponents.ActionButton("Batal", UiComponents.ButtonVariant.SECONDARY);
        UiComponents.ActionButton btnSimpan = new UiComponents.ActionButton("Selesaikan Laporan",
                UiComponents.ButtonVariant.PRIMARY);
        footer.add(btnBatal);
        footer.add(btnSimpan);

        JDialog dialog = UiComponents.createModal(this, "Selesaikan Laporan #" + lap.getIdLaporan(),
                "Target: " + formatTargetLaporan(lap) + " • Pelapor: @" + lap.getPelapor().getUsername(),
                form, footer, 490);
        dialog.getRootPane().setDefaultButton(btnSimpan);
        btnBatal.addActionListener(e -> dialog.dispose());
        btnSimpan.addActionListener(e -> {
            String tindakan = txtTindakan.getText();
            if (tindakan == null || tindakan.trim().isEmpty()) {
                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                        "Catatan tindakan Admin wajib diisi.", false);
                txtTindakan.requestFocusInWindow();
                return;
            }
            boolean nonaktif = chkNonaktif.isSelected();
            btnSimpan.setEnabled(false);
            btnSimpan.setText("Menyimpan...");
            new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() {
                    return admin.selesaikanLaporan(lap.getIdLaporan(), tindakan, nonaktif);
                }

                @Override
                protected void done() {
                    btnSimpan.setEnabled(true);
                    btnSimpan.setText("Selesaikan Laporan");
                    try {
                        String res = get();
                        if ("OK".equals(res)) {
                            dialog.dispose();
                            tampilSukses("Laporan #" + lap.getIdLaporan() + " telah diselesaikan.");
                            muatSemuaData(false);
                        } else {
                            dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, res, false);
                        }
                    } catch (Exception ex) {
                        dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, ex.getMessage(), false);
                    }
                }
            }.execute();
        });
        dialog.setVisible(true);
    }

    // ==================== TAB 2: KELOLA PENGGUNA ====================

    private JPanel buatTabPengguna() {
        UiComponents.CardPanel card = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        card.setLayout(new BorderLayout(0, 12));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        txtCariUser = new UiComponents.CleanTextField(20, "Cari username, nama, NIM, atau email...");
        btnNonaktifUser = new UiComponents.ActionButton("Nonaktifkan Akun (Soft-Delete)",
                UiComponents.ButtonVariant.DANGER, UiTheme.IconType.TRASH);

        toolbar.add(txtCariUser, BorderLayout.CENTER);
        toolbar.add(btnNonaktifUser, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH);

        modelUser = buatModel(new String[]{"Username", "Nama", "NIM", "No HP", "Email", "Status Akun"});
        tblUser = new UiComponents.CleanTable(modelUser);
        tblUser.setEmptyState("Belum ada pengguna mahasiswa",
                "Akun mahasiswa yang mendaftar akan tampil di sini.");
        tblUser.getColumnModel().getColumn(5).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        UiComponents.setColumnWidths(tblUser, 125, 190, 115, 130, 195, 110);
        card.add(UiComponents.wrapTable(tblUser), BorderLayout.CENTER);

        txtCariUser.getDocument().addDocumentListener(new SimpleDocListener(this::renderUserFiltered));
        tblUser.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiStatusAksiUser();
        });
        btnNonaktifUser.addActionListener(e -> aksiNonaktifkanUser());

        perbaruiStatusAksiUser();
        return card;
    }

    private void perbaruiStatusAksiUser() {
        int row = tblUser.getSelectedRow();
        Mahasiswa m = (row >= 0 && row < displayedUser.size()) ? displayedUser.get(row) : null;
        btnNonaktifUser.setEnabled(m != null && m.isAktif());
    }

    private void renderUserFiltered() {
        String kw = txtCariUser == null ? "" : txtCariUser.getText().trim().toLowerCase();
        displayedUser = new ArrayList<>();
        for (Mahasiswa m : cacheUser) {
            if (kw.isEmpty()
                    || m.getUsername().toLowerCase().contains(kw)
                    || m.getName().toLowerCase().contains(kw)
                    || m.getNim().toLowerCase().contains(kw)
                    || m.getEmail().toLowerCase().contains(kw)) {
                displayedUser.add(m);
            }
        }
        modelUser.setRowCount(0);
        for (Mahasiswa m : displayedUser) {
            modelUser.addRow(new Object[]{
                "@" + m.getUsername(), m.getName(), m.getNim(),
                m.getPhoneNumber(), m.getEmail(), m.getStatusAkun()
            });
        }
        perbaruiStatusAksiUser();
    }

    private void aksiNonaktifkanUser() {
        int row = tblUser.getSelectedRow();
        if (row < 0 || row >= displayedUser.size()) return;
        Mahasiswa target = displayedUser.get(row);
        if (!UiComponents.confirmAction(this, "Konfirmasi Penonaktifan Akun",
                "Nonaktifkan akun @" + target.getUsername() + " (" + target.getName()
                        + ")?\n\nListing tersedia dan transaksi/pengajuan tertunda milik akun ini akan dibatalkan otomatis.",
                "Nonaktifkan Akun", true)) {
            return;
        }
        jalankanAksiBg(() -> admin.deleteUser(target.getUsername()),
                "Akun @" + target.getUsername() + " dinonaktifkan.");
    }

    // ==================== TAB 3: KELOLA BUKU ====================

    private JPanel buatTabBuku() {
        UiComponents.CardPanel card = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        card.setLayout(new BorderLayout(0, 12));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        txtCariBuku = new UiComponents.CleanTextField(16, "Cari judul, matkul, atau pemilik...");
        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightGroup.setOpaque(false);
        cmbFilterStatusBuku = UiComponents.styleComboBox(new JComboBox<>(new String[]{
            "Semua Status", "tersedia", "dipesan", "dipinjam", "terjual", "dihapus"
        }));
        btnHapusBuku = new UiComponents.ActionButton("Hapus Buku (Soft-Delete)",
                UiComponents.ButtonVariant.DANGER, UiTheme.IconType.TRASH);
        rightGroup.add(cmbFilterStatusBuku);
        rightGroup.add(btnHapusBuku);

        toolbar.add(txtCariBuku, BorderLayout.CENTER);
        toolbar.add(rightGroup, BorderLayout.EAST);
        card.add(toolbar, BorderLayout.NORTH);

        modelBuku = buatModel(new String[]{"ID", "Judul", "Mata Kuliah", "Mode", "Harga", "Pemilik", "Status"});
        tblBuku = new UiComponents.CleanTable(modelBuku);
        tblBuku.setEmptyState("Belum ada listing buku",
                "Seluruh buku yang pernah ditayangkan oleh mahasiswa akan muncul di sini.");
        tblBuku.getColumnModel().getColumn(0).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblBuku.getColumnModel().getColumn(3).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        tblBuku.getColumnModel().getColumn(4).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblBuku.getColumnModel().getColumn(6).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        UiComponents.setColumnWidths(tblBuku, 50, 240, 180, 115, 100, 115, 105);
        card.add(UiComponents.wrapTable(tblBuku), BorderLayout.CENTER);

        txtCariBuku.getDocument().addDocumentListener(new SimpleDocListener(this::renderBukuFiltered));
        cmbFilterStatusBuku.addActionListener(e -> renderBukuFiltered());
        tblBuku.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiStatusAksiBuku();
        });
        btnHapusBuku.addActionListener(e -> aksiHapusBuku());

        perbaruiStatusAksiBuku();
        return card;
    }

    private void perbaruiStatusAksiBuku() {
        int row = tblBuku.getSelectedRow();
        Buku b = (row >= 0 && row < displayedBuku.size()) ? displayedBuku.get(row) : null;
        btnHapusBuku.setEnabled(b != null && !"dihapus".equals(b.getStatus()));
    }

    private void renderBukuFiltered() {
        String kw = txtCariBuku == null ? "" : txtCariBuku.getText().trim().toLowerCase();
        String statusFilter = cmbFilterStatusBuku == null || cmbFilterStatusBuku.getSelectedIndex() == 0
                ? "" : (String) cmbFilterStatusBuku.getSelectedItem();

        displayedBuku = new ArrayList<>();
        for (Buku b : cacheBuku) {
            if (!statusFilter.isEmpty() && !statusFilter.equalsIgnoreCase(b.getStatus())) continue;
            if (kw.isEmpty()
                    || b.getJudul().toLowerCase().contains(kw)
                    || b.getMataKuliah().toLowerCase().contains(kw)
                    || b.getPemilik().getUsername().toLowerCase().contains(kw)) {
                displayedBuku.add(b);
            }
        }
        modelBuku.setRowCount(0);
        for (Buku b : displayedBuku) {
            modelBuku.addRow(new Object[]{
                b.getIdBuku(), b.getJudul(), b.getMataKuliah(), b.getModePenawaran(),
                "pinjam".equals(b.getModePenawaran()) ? "Gratis" : String.format("Rp%,.0f", b.getHarga()),
                "@" + b.getPemilik().getUsername(), b.getStatus()
            });
        }
        perbaruiStatusAksiBuku();
    }

    private void aksiHapusBuku() {
        int row = tblBuku.getSelectedRow();
        if (row < 0 || row >= displayedBuku.size()) return;
        Buku target = displayedBuku.get(row);
        if (!UiComponents.confirmAction(this, "Konfirmasi Soft-Delete Buku",
                "Tandai buku #" + target.getIdBuku() + " (" + target.getJudul()
                        + ") sebagai 'dihapus'? Transaksi COD atau pengajuan pinjam yang masih menunggu akan dibatalkan.",
                "Hapus Buku", true)) {
            return;
        }
        jalankanAksiBg(() -> admin.hapusBuku(target.getIdBuku()),
                "Buku #" + target.getIdBuku() + " ditandai 'dihapus'.");
    }

    // ==================== TAB 4: PROFIL ADMIN ====================

    private JPanel buatTabProfil() {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);

        UiComponents.CardPanel card = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 22);
        card.setLayout(new BorderLayout(0, 16));
        card.setMaximumSize(new Dimension(680, 380));

        JPanel top = new JPanel(new BorderLayout(14, 0));
        top.setOpaque(false);
        top.add(UiComponents.avatarBadge(admin.getName(), 52, UiTheme.INFO_BG, UiTheme.INFO_FG),
                BorderLayout.WEST);

        JPanel nameBlock = new JPanel(new BorderLayout(0, 3));
        nameBlock.setOpaque(false);
        JLabel lblNama = new JLabel(admin.getName());
        lblNama.setFont(UiTheme.FONT_TITLE);
        lblNama.setForeground(UiTheme.TEXT_PRIMARY);
        JLabel lblSub = new JLabel("@" + admin.getUsername() + " • Administrator Sistem");
        lblSub.setFont(UiTheme.FONT_CAPTION);
        lblSub.setForeground(UiTheme.TEXT_SECONDARY);
        nameBlock.add(lblNama, BorderLayout.NORTH);
        nameBlock.add(lblSub, BorderLayout.CENTER);
        top.add(nameBlock, BorderLayout.CENTER);
        card.add(top, BorderLayout.NORTH);

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        details.add(UiComponents.detailRow("Username", "@" + admin.getUsername()));
        details.add(UiComponents.detailRow("Nama Lengkap", admin.getName()));
        details.add(UiComponents.detailRow("Peran", "Admin"));
        details.add(UiComponents.detailRow("Nomor HP", admin.getPhoneNumber()));
        details.add(UiComponents.detailRow("Email", admin.getEmail()));
        details.add(UiComponents.detailRow("Status Akun", admin.getStatusAkun().toUpperCase()));
        card.add(details, BorderLayout.CENTER);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(card, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(wrap);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        page.add(sp, BorderLayout.CENTER);
        return page;
    }

    // ==================== REFRESH & HELPER ====================

    private interface DbTask {
        String run();
    }

    private void jalankanAksiBg(DbTask task, String successMessage) {
        btnRefresh.setEnabled(false);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return task.run();
            }

            @Override
            protected void done() {
                btnRefresh.setEnabled(true);
                try {
                    String res = get();
                    if ("OK".equals(res)) {
                        tampilSukses(successMessage);
                        muatSemuaData(false);
                    } else {
                        tampilError(res);
                    }
                } catch (Exception ex) {
                    tampilError("Terjadi kesalahan: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void muatSemuaData(boolean showRefreshToast) {
        btnRefresh.setEnabled(false);
        btnRefresh.setText("Memuat...");
        new SwingWorker<AdminSnapshot, Void>() {
            @Override
            protected AdminSnapshot doInBackground() {
                AdminSnapshot s = new AdminSnapshot();
                s.laporan = Laporan.daftarSemuaLaporan();
                s.users = admin.daftarSemuaMahasiswa();
                s.buku = admin.daftarSemuaBuku();
                return s;
            }

            @Override
            protected void done() {
                btnRefresh.setEnabled(true);
                btnRefresh.setText("Muat Ulang");
                try {
                    AdminSnapshot s = get();
                    terapkanSnapshot(s);
                    lblLastSync.setText("Diperbarui " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
                    if (showRefreshToast) {
                        tampilSukses("Semua data admin berhasil dimuat ulang.");
                    }
                } catch (Exception ex) {
                    tampilError("Gagal memuat data: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void terapkanSnapshot(AdminSnapshot s) {
        cacheLaporan = s.laporan;
        int lapAktif = 0;
        int lapSelesai = 0;
        for (Laporan l : cacheLaporan) {
            if ("selesai".equals(l.getStatus())) lapSelesai++;
            else lapAktif++;
        }
        navLaporan.setBadgeCount(lapAktif);
        statLapAktif.setStat(lapAktif, "Menunggu / diproses");
        statLapSelesai.setStat(lapSelesai, "Sudah ditindaklanjuti");
        renderLaporanFiltered();

        cacheUser = s.users;
        int userAktif = 0;
        for (Mahasiswa m : cacheUser) {
            if (m.isAktif()) userAktif++;
        }
        statUserAktif.setStat(userAktif, "Dari " + cacheUser.size() + " akun terdaftar");
        renderUserFiltered();

        cacheBuku = s.buku;
        int bukuTersedia = 0;
        for (Buku b : cacheBuku) {
            if ("tersedia".equals(b.getStatus())) bukuTersedia++;
        }
        statBukuTersedia.setStat(bukuTersedia, "Dari " + cacheBuku.size() + " total listing");
        renderBukuFiltered();
    }

    private static final class AdminSnapshot {
        List<Laporan> laporan = new ArrayList<>();
        List<Mahasiswa> users = new ArrayList<>();
        List<Buku> buku = new ArrayList<>();
    }

    private DefaultTableModel buatModel(String[] kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private void tampilSukses(String teks) {
        banner.showMessage(UiComponents.InlineBanner.Kind.SUCCESS, teks, true);
    }

    private void tampilError(String teks) {
        banner.showMessage(UiComponents.InlineBanner.Kind.ERROR, teks, false);
    }

    private static final class SimpleDocListener implements DocumentListener {
        private final Runnable callback;
        SimpleDocListener(Runnable callback) { this.callback = callback; }
        @Override public void insertUpdate(DocumentEvent e) { callback.run(); }
        @Override public void removeUpdate(DocumentEvent e) { callback.run(); }
        @Override public void changedUpdate(DocumentEvent e) { callback.run(); }
    }
}
