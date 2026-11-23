package prelovedbooks;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSplitPane;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * HomeMahasiswa — Dashboard utama GUI Swing untuk Mahasiswa
 * (Katalog & Cari, Buku Saya & Peminjaman, Wishlist & Tawaran, Transaksi COD, Profil).
 */
public class HomeMahasiswa extends JFrame {

    private static final String PAGE_KATALOG   = "katalog";
    private static final String PAGE_BUKU      = "buku";
    private static final String PAGE_WISHLIST  = "wishlist";
    private static final String PAGE_TRANSAKSI = "transaksi";
    private static final String PAGE_PROFIL    = "profil";

    private final Mahasiswa mhs;

    // App shell
    private final CardLayout contentCards = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentCards);
    private final JLabel lblPageTitle = new JLabel("Katalog Buku");
    private final JLabel lblPageSubtitle = new JLabel("Cari, beli (COD), atau ajukan peminjaman buku kuliah mahasiswa USU");
    private final JLabel lblLastSync = new JLabel(" ");
    private final UiComponents.InlineBanner banner = new UiComponents.InlineBanner();
    private final UiComponents.ActionButton btnRefresh = new UiComponents.ActionButton(
            "Muat Ulang", UiComponents.ButtonVariant.SECONDARY, UiTheme.IconType.REFRESH);

    private UiComponents.SidebarButton navKatalog;
    private UiComponents.SidebarButton navBuku;
    private UiComponents.SidebarButton navWishlist;
    private UiComponents.SidebarButton navTransaksi;
    private UiComponents.SidebarButton navProfil;
    private JLabel lblSidebarUserMeta;

    // KPI Cards
    private UiComponents.StatCard statBuku;
    private UiComponents.StatCard statWishlist;
    private UiComponents.StatCard statBeli;
    private UiComponents.StatCard statPinjam;

    // Tab 1: Katalog
    private UiComponents.CleanTextField txtCari;
    private JComboBox<String> cmbFilterSemester;
    private JComboBox<String> cmbFilterMode;
    private JLabel lblJumlahKatalog;
    private DefaultTableModel modelKatalog;
    private UiComponents.CleanTable tblKatalog;
    private List<Buku> cacheKatalog = new ArrayList<>();
    private List<Buku> displayedKatalog = new ArrayList<>();
    private UiComponents.ActionButton btnDetail, btnBeli, btnPinjam, btnLaporBuku, btnLaporUser;

    // Tab 2: Buku Saya + Peminjaman Masuk
    private DefaultTableModel modelBukuSaya, modelPinjamMasuk;
    private UiComponents.CleanTable tblBukuSaya, tblPinjamMasuk;
    private List<Buku> cacheBukuSaya = new ArrayList<>();
    private List<Peminjaman> cachePinjamMasuk = new ArrayList<>();
    private UiComponents.ActionButton btnEditBuku, btnTarikBuku;
    private UiComponents.ActionButton btnSetujuiPinjam, btnTolakPinjam, btnSelesaiPinjam;

    // Tab 3: Wishlist & Tawaran
    private DefaultTableModel modelWlSaya, modelTawaranMasuk, modelWlTerbuka;
    private UiComponents.CleanTable tblWlSaya, tblTawaranMasuk, tblWlTerbuka;
    private List<Wishlist> cacheWlSaya = new ArrayList<>();
    private List<Tawaran> cacheTawaranMasuk = new ArrayList<>();
    private List<Wishlist> cacheWlTerbuka = new ArrayList<>();
    private List<Wishlist> displayedWlTerbuka = new ArrayList<>();
    private JLabel lblTawaranHeader;
    private UiComponents.CleanTextField txtCariWlTerbuka;
    private UiComponents.ActionButton btnHapusWl, btnTerimaTaw, btnTolakTaw, btnKirimTaw;

    // Tab 4: Transaksi & Pinjaman Saya
    private DefaultTableModel modelTransaksi, modelPinjamSaya;
    private UiComponents.CleanTable tblTransaksi, tblPinjamSaya;
    private List<Transaksi> cacheTransaksi = new ArrayList<>();
    private List<Peminjaman> cachePinjamSaya = new ArrayList<>();
    private UiComponents.ActionButton btnKonfirmCod, btnBatalTx;

    // Tab 5: Profil
    private JPanel profilDetailsWrap;
    private UiComponents.CleanTextField txtNimBaru;
    private UiComponents.ActionButton btnUpdateNim;

    public HomeMahasiswa(Mahasiswa mhs) {
        UiTheme.init();
        this.mhs = mhs;
        setTitle("Preloved Books USU - Mahasiswa (" + mhs.getUsername() + ")");
        setSize(1180, 740);
        setMinimumSize(new Dimension(980, 640));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UiTheme.BG_CANVAS);

        root.add(buatSidebar(), BorderLayout.WEST);
        root.add(buatWorkspace(), BorderLayout.CENTER);
        setContentPane(root);

        tampilkanHalaman(PAGE_KATALOG, navKatalog,
                "Katalog Buku Kuliah",
                "Cari, beli (COD), atau ajukan peminjaman buku mata kuliah antar mahasiswa USU");

        muatSemuaData(false);
    }

    // ==================== SHELL & SIDEBAR ====================

    private JPanel buatSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UiTheme.BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(UiTheme.SIDEBAR_WIDTH, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UiTheme.BORDER));

        // Brand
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
        JLabel lblCamp = new JLabel("USU Marketplace");
        lblCamp.setFont(UiTheme.FONT_CAPTION);
        lblCamp.setForeground(UiTheme.TEXT_SECONDARY);
        brandTxt.add(lblApp, BorderLayout.NORTH);
        brandTxt.add(lblCamp, BorderLayout.CENTER);
        brand.add(brandTxt, BorderLayout.CENTER);

        top.add(brand);
        top.add(UiComponents.vGap(18));

        JLabel lblMenu = new JLabel("MENU MAHASISWA");
        lblMenu.setFont(UiTheme.FONT_BADGE);
        lblMenu.setForeground(UiTheme.TEXT_SECONDARY);
        lblMenu.setBorder(BorderFactory.createEmptyBorder(0, 8, 6, 0));
        lblMenu.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(lblMenu);

        navKatalog = new UiComponents.SidebarButton("Katalog Buku", UiTheme.IconType.SEARCH);
        navBuku = new UiComponents.SidebarButton("Buku & Pinjaman", UiTheme.IconType.BOOK);
        navWishlist = new UiComponents.SidebarButton("Wishlist & Tawaran", UiTheme.IconType.HEART);
        navTransaksi = new UiComponents.SidebarButton("Transaksi & Pinjam", UiTheme.IconType.SWAP);
        navProfil = new UiComponents.SidebarButton("Profil Saya", UiTheme.IconType.USER);

        navKatalog.setAlignmentX(Component.LEFT_ALIGNMENT);
        navBuku.setAlignmentX(Component.LEFT_ALIGNMENT);
        navWishlist.setAlignmentX(Component.LEFT_ALIGNMENT);
        navTransaksi.setAlignmentX(Component.LEFT_ALIGNMENT);
        navProfil.setAlignmentX(Component.LEFT_ALIGNMENT);

        top.add(navKatalog);
        top.add(UiComponents.vGap(4));
        top.add(navBuku);
        top.add(UiComponents.vGap(4));
        top.add(navWishlist);
        top.add(UiComponents.vGap(4));
        top.add(navTransaksi);
        top.add(UiComponents.vGap(4));
        top.add(navProfil);

        navKatalog.addActionListener(e -> tampilkanHalaman(PAGE_KATALOG, navKatalog,
                "Katalog Buku Kuliah",
                "Cari, beli (COD), atau ajukan peminjaman buku mata kuliah antar mahasiswa USU"));
        navBuku.addActionListener(e -> tampilkanHalaman(PAGE_BUKU, navBuku,
                "Buku Saya & Peminjaman Masuk",
                "Tayangkan buku Anda dan kelola pengajuan pinjaman dari mahasiswa lain"));
        navWishlist.addActionListener(e -> tampilkanHalaman(PAGE_WISHLIST, navWishlist,
                "Wishlist & Tawaran",
                "Ajukan permintaan buku yang Anda cari atau kirim tawaran ke wishlist teman"));
        navTransaksi.addActionListener(e -> tampilkanHalaman(PAGE_TRANSAKSI, navTransaksi,
                "Transaksi COD & Pinjaman Saya",
                "Pantau kesepakatan pembelian 48 jam serta status pengajuan pinjaman Anda"));
        navProfil.addActionListener(e -> tampilkanHalaman(PAGE_PROFIL, navProfil,
                "Profil Mahasiswa",
                "Informasi akun akademik dan pembaruan NIM mahasiswa"));

        sidebar.add(top, BorderLayout.NORTH);

        // User summary + separated logout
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
        userBox.add(UiComponents.avatarBadge(mhs.getName(), 34,
                UiTheme.PRIMARY_SOFT, UiTheme.PRIMARY_SOFT_TEXT), BorderLayout.WEST);

        JPanel uInfo = new JPanel(new BorderLayout(0, 1));
        uInfo.setOpaque(false);
        JLabel lblNama = new JLabel(mhs.getName());
        lblNama.setFont(UiTheme.FONT_BODY_BOLD);
        lblNama.setForeground(UiTheme.TEXT_PRIMARY);
        lblSidebarUserMeta = new JLabel("@" + mhs.getUsername() + " • " + mhs.getNim());
        lblSidebarUserMeta.setFont(UiTheme.FONT_CAPTION);
        lblSidebarUserMeta.setForeground(UiTheme.TEXT_SECONDARY);
        uInfo.add(lblNama, BorderLayout.NORTH);
        uInfo.add(lblSidebarUserMeta, BorderLayout.CENTER);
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
        JPanel workspace = new JPanel(new BorderLayout(0, 0));
        workspace.setBackground(UiTheme.BG_CANVAS);

        // Top Bar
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

        // Body wrapper (Banner + Content)
        JPanel bodyWrap = new JPanel(new BorderLayout(0, 12));
        bodyWrap.setBackground(UiTheme.BG_CANVAS);
        bodyWrap.setBorder(BorderFactory.createEmptyBorder(16, 24, 20, 24));

        bodyWrap.add(banner, BorderLayout.NORTH);

        contentPanel.setOpaque(false);
        contentPanel.add(buatTabKatalog(), PAGE_KATALOG);
        contentPanel.add(buatTabBukuSaya(), PAGE_BUKU);
        contentPanel.add(buatTabWishlist(), PAGE_WISHLIST);
        contentPanel.add(buatTabTransaksi(), PAGE_TRANSAKSI);
        contentPanel.add(buatTabProfil(), PAGE_PROFIL);
        bodyWrap.add(contentPanel, BorderLayout.CENTER);

        workspace.add(topBar, BorderLayout.NORTH);
        workspace.add(bodyWrap, BorderLayout.CENTER);
        return workspace;
    }

    private void tampilkanHalaman(String pageKey, UiComponents.SidebarButton activeBtn,
                                  String title, String subtitle) {
        navKatalog.setActive(navKatalog == activeBtn);
        navBuku.setActive(navBuku == activeBtn);
        navWishlist.setActive(navWishlist == activeBtn);
        navTransaksi.setActive(navTransaksi == activeBtn);
        navProfil.setActive(navProfil == activeBtn);

        lblPageTitle.setText(title);
        lblPageSubtitle.setText(subtitle);
        contentCards.show(contentPanel, pageKey);
    }

    // ==================== TAB 1: KATALOG & CARI ====================

    private JPanel buatTabKatalog() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);

        // KPI strip
        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 12, 0));
        kpiGrid.setOpaque(false);
        statBuku = new UiComponents.StatCard("Buku Saya Aktif", UiTheme.IconType.BOOK,
                UiTheme.PRIMARY_SOFT, UiTheme.PRIMARY);
        statWishlist = new UiComponents.StatCard("Wishlist Aktif", UiTheme.IconType.HEART,
                UiTheme.INFO_BG, UiTheme.INFO_FG);
        statBeli = new UiComponents.StatCard("Pembelian Selesai", UiTheme.IconType.CHECK,
                UiTheme.SUCCESS_BG, UiTheme.SUCCESS_FG);
        statPinjam = new UiComponents.StatCard("Pinjaman Aktif", UiTheme.IconType.CLOCK,
                UiTheme.WARN_BG, UiTheme.WARN_FG);
        kpiGrid.add(statBuku);
        kpiGrid.add(statWishlist);
        kpiGrid.add(statBeli);
        kpiGrid.add(statPinjam);
        page.add(kpiGrid, BorderLayout.NORTH);

        // Catalog Card
        UiComponents.CardPanel card = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        card.setLayout(new BorderLayout(0, 12));

        // Search & Filter Bar
        JPanel searchBar = new JPanel(new BorderLayout(10, 0));
        searchBar.setOpaque(false);

        txtCari = new UiComponents.CleanTextField(16, "Cari judul, mata kuliah, atau dosen...");

        JPanel filterControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterControls.setOpaque(false);
        cmbFilterSemester = UiComponents.styleComboBox(new JComboBox<>(new String[]{
            "Semua Sem", "Sem 1", "Sem 2", "Sem 3", "Sem 4",
            "Sem 5", "Sem 6", "Sem 7", "Sem 8"
        }));
        cmbFilterMode = UiComponents.styleComboBox(new JComboBox<>(new String[]{
            "Semua Mode", "Bisa Dibeli", "Bisa Dipinjam"
        }));
        UiComponents.ActionButton btnCari = new UiComponents.ActionButton(
                "Cari", UiComponents.ButtonVariant.PRIMARY, UiTheme.IconType.SEARCH);
        UiComponents.ActionButton btnResetCari = new UiComponents.ActionButton(
                "Reset", UiComponents.ButtonVariant.GHOST);
        lblJumlahKatalog = new JLabel("0 buku");
        lblJumlahKatalog.setFont(UiTheme.FONT_CAPTION);
        lblJumlahKatalog.setForeground(UiTheme.TEXT_SECONDARY);
        lblJumlahKatalog.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));

        filterControls.add(cmbFilterSemester);
        filterControls.add(cmbFilterMode);
        filterControls.add(btnCari);
        filterControls.add(btnResetCari);
        filterControls.add(lblJumlahKatalog);

        searchBar.add(txtCari, BorderLayout.CENTER);
        searchBar.add(filterControls, BorderLayout.EAST);
        card.add(searchBar, BorderLayout.NORTH);

        // Table
        modelKatalog = buatModel(new String[]{
                "ID", "Judul", "Mata Kuliah", "Kategori", "Dosen", "Sem", "Mode", "Harga", "Pemilik"
        });
        tblKatalog = new UiComponents.CleanTable(modelKatalog);
        tblKatalog.setEmptyState("Belum ada buku yang sesuai",
                "Ubah kata kunci pencarian atau filter semester/mode di atas.");
        tblKatalog.getColumnModel().getColumn(0).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblKatalog.getColumnModel().getColumn(3).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        tblKatalog.getColumnModel().getColumn(5).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.CENTER));
        tblKatalog.getColumnModel().getColumn(6).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        tblKatalog.getColumnModel().getColumn(7).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        UiComponents.setColumnWidths(tblKatalog, 46, 200, 145, 88, 125, 64, 122, 94, 96);
        card.add(UiComponents.wrapTable(tblKatalog), BorderLayout.CENTER);

        // Action bar
        JPanel actionBar = new JPanel(new BorderLayout(12, 0));
        actionBar.setOpaque(false);

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftActions.setOpaque(false);
        btnBeli = new UiComponents.ActionButton("Beli (COD)", UiComponents.ButtonVariant.PRIMARY);
        btnPinjam = new UiComponents.ActionButton("Ajukan Pinjam", UiComponents.ButtonVariant.SECONDARY);
        btnDetail = new UiComponents.ActionButton("Lihat Detail", UiComponents.ButtonVariant.GHOST,
                UiTheme.IconType.INFO);
        leftActions.add(btnBeli);
        leftActions.add(btnPinjam);
        leftActions.add(btnDetail);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);
        btnLaporBuku = new UiComponents.ActionButton("Lapor Buku",
                UiComponents.ButtonVariant.DANGER_OUTLINE, UiTheme.IconType.SHIELD);
        btnLaporUser = new UiComponents.ActionButton("Lapor Mahasiswa",
                UiComponents.ButtonVariant.DANGER_OUTLINE, UiTheme.IconType.ALERT);
        rightActions.add(btnLaporBuku);
        rightActions.add(btnLaporUser);

        actionBar.add(leftActions, BorderLayout.WEST);
        actionBar.add(rightActions, BorderLayout.EAST);
        card.add(actionBar, BorderLayout.SOUTH);

        page.add(card, BorderLayout.CENTER);

        // Event listeners
        btnCari.addActionListener(e -> muatKatalogAsync());
        txtCari.addActionListener(e -> muatKatalogAsync());
        cmbFilterSemester.addActionListener(e -> muatKatalogAsync());
        cmbFilterMode.addActionListener(e -> terapkanFilterModeKatalog());
        btnResetCari.addActionListener(e -> {
            txtCari.setText("");
            cmbFilterSemester.setSelectedIndex(0);
            cmbFilterMode.setSelectedIndex(0);
            muatKatalogAsync();
        });

        tblKatalog.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiStatusAksiKatalog();
        });
        tblKatalog.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tblKatalog.getSelectedRow() >= 0) {
                    aksiLihatDetail();
                }
            }
        });

        btnDetail.addActionListener(e -> aksiLihatDetail());
        btnBeli.addActionListener(e -> aksiBeliBuku());
        btnPinjam.addActionListener(e -> aksiPinjamBuku());
        btnLaporBuku.addActionListener(e -> aksiLaporBuku());
        btnLaporUser.addActionListener(e -> aksiLaporUser());

        perbaruiStatusAksiKatalog();
        return page;
    }

    private void perbaruiStatusAksiKatalog() {
        int row = tblKatalog.getSelectedRow();
        Buku b = (row >= 0 && row < displayedKatalog.size()) ? displayedKatalog.get(row) : null;
        if (b == null) {
            btnDetail.setEnabled(false);
            btnBeli.setEnabled(false);
            btnPinjam.setEnabled(false);
            btnLaporBuku.setEnabled(false);
            btnDetail.setToolTipText("Pilih buku pada tabel terlebih dahulu");
            btnBeli.setToolTipText("Pilih buku pada tabel terlebih dahulu");
            btnPinjam.setToolTipText("Pilih buku pada tabel terlebih dahulu");
            btnLaporBuku.setToolTipText("Pilih buku pada tabel terlebih dahulu");
            return;
        }
        boolean milikSendiri = mhs.getUsername().equalsIgnoreCase(b.getPemilik().getUsername());
        btnDetail.setEnabled(true);
        btnDetail.setToolTipText(null);

        btnBeli.setEnabled(!milikSendiri && b.isBisaDibeli());
        btnBeli.setToolTipText(milikSendiri ? "Tidak dapat membeli buku milik sendiri"
                : (!b.isBisaDibeli() ? "Buku ini khusus peminjaman" : "Pesan buku dengan pembayaran COD"));

        btnPinjam.setEnabled(!milikSendiri && b.isBisaDipinjam());
        btnPinjam.setToolTipText(milikSendiri ? "Tidak dapat meminjam buku milik sendiri"
                : (!b.isBisaDipinjam() ? "Buku ini khusus untuk dijual" : "Ajukan pinjaman gratis maks 14 hari"));

        btnLaporBuku.setEnabled(!milikSendiri);
        btnLaporBuku.setToolTipText(milikSendiri ? "Tidak bisa melaporkan buku milik sendiri" : null);
    }

    private void muatKatalogAsync() {
        String kw = txtCari == null ? "" : txtCari.getText();
        int idx = cmbFilterSemester == null ? 0 : cmbFilterSemester.getSelectedIndex();
        new SwingWorker<List<Buku>, Void>() {
            @Override
            protected List<Buku> doInBackground() {
                return idx == 0 ? mhs.cariBuku(kw) : mhs.cariBuku(kw, idx);
            }

            @Override
            protected void done() {
                try {
                    cacheKatalog = get();
                    terapkanFilterModeKatalog();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void terapkanFilterModeKatalog() {
        displayedKatalog = new ArrayList<>();
        int modeIdx = cmbFilterMode == null ? 0 : cmbFilterMode.getSelectedIndex();
        for (Buku b : cacheKatalog) {
            if (modeIdx == 1 && !b.isBisaDibeli()) continue;
            if (modeIdx == 2 && !b.isBisaDipinjam()) continue;
            displayedKatalog.add(b);
        }

        modelKatalog.setRowCount(0);
        for (Buku b : displayedKatalog) {
            modelKatalog.addRow(new Object[]{
                    b.getIdBuku(), b.getJudul(), b.getMataKuliah(), b.getKategoriMk().toUpperCase(),
                    b.getNamaDosen(), b.getSemester() == 0 ? "-" : b.getSemester(),
                    b.getModePenawaran(),
                    "pinjam".equals(b.getModePenawaran()) ? "-" : String.format("Rp%,.0f", b.getHarga()),
                    b.getPemilik().getUsername()
            });
        }
        lblJumlahKatalog.setText(displayedKatalog.size() + " buku tersedia");
        perbaruiStatusAksiKatalog();
    }

    private Buku pilihBukuKatalog() {
        int row = tblKatalog.getSelectedRow();
        if (row < 0 || row >= displayedKatalog.size()) {
            tampilInfo("Pilih buku pada tabel katalog terlebih dahulu.");
            return null;
        }
        return displayedKatalog.get(row);
    }

    private void aksiLihatDetail() {
        Buku b = pilihBukuKatalog();
        if (b == null) return;

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(UiComponents.detailRow("ID Buku", "#" + b.getIdBuku()));
        body.add(UiComponents.detailRow("Judul", b.getJudul()));
        body.add(UiComponents.detailRow("Mata Kuliah",
                b.getMataKuliah() + " (" + b.getKategoriMk().toUpperCase() + ")"));
        body.add(UiComponents.detailRow("Dosen Pengampu", b.getNamaDosen()));
        body.add(UiComponents.detailRow("Semester",
                b.getSemester() == 0 ? "Umum" : "Semester " + b.getSemester()));
        body.add(UiComponents.detailRow("Mode Penawaran", b.getModePenawaran()));
        body.add(UiComponents.detailRow("Harga",
                "pinjam".equals(b.getModePenawaran()) ? "Gratis (Khusus Pinjam)" : String.format("Rp%,.0f", b.getHarga())));
        body.add(UiComponents.detailRow("Tipe / Kondisi", b.getTipe().isEmpty() ? "-" : b.getTipe()));
        body.add(UiComponents.detailRow("Pemilik",
                b.getPemilik().getName() + " (" + b.getPemilik().getNim() + " / @" + b.getPemilik().getUsername() + ")"));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        UiComponents.ActionButton btnClose = new UiComponents.ActionButton("Tutup", UiComponents.ButtonVariant.PRIMARY);
        footer.add(btnClose);
        JDialog d = UiComponents.createModal(this, "Detail Buku #" + b.getIdBuku(),
                "Informasi lengkap listing buku kuliah", body, footer, 480);
        d.getRootPane().setDefaultButton(btnClose);
        btnClose.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }

    private void aksiBeliBuku() {
        Buku b = pilihBukuKatalog();
        if (b == null) return;
        boolean ok = UiComponents.confirmAction(this, "Konfirmasi Pembelian COD",
                "Pesan buku \"" + b.getJudul() + "\" seharga " + String.format("Rp%,.0f", b.getHarga())
                        + "?\n\nBuku akan dikunci sebagai 'dipesan' selama 48 jam untuk COD dengan @"
                        + b.getPemilik().getUsername() + ".",
                "Ya, Pesan Sekarang", false);
        if (!ok) return;

        jalankanAksiBg(() -> mhs.beliBuku(b),
                "Pesanan dibuat (menunggu konfirmasi COD 48 jam dengan pemilik).");
    }

    private void aksiPinjamBuku() {
        Buku b = pilihBukuKatalog();
        if (b == null) return;

        UiComponents.CleanTextField tPinjam = new UiComponents.CleanTextField(16, "YYYY-MM-DD");
        tPinjam.setText(LocalDate.now().toString());
        UiComponents.CleanTextField tKembali = new UiComponents.CleanTextField(16, "YYYY-MM-DD");
        tKembali.setText(LocalDate.now().plusDays(7).toString());
        UiComponents.CleanTextField tCatatan = new UiComponents.CleanTextField(24, "Contoh: Untuk persiapan UTS");

        UiComponents.InlineBanner dlgBanner = new UiComponents.InlineBanner();
        JLabel lblDurasi = new JLabel("Durasi peminjaman: 7 hari (maks. 14 hari, gratis)");
        lblDurasi.setFont(UiTheme.FONT_CAPTION);
        lblDurasi.setForeground(UiTheme.PRIMARY_SOFT_TEXT);

        DocumentListener dl = new DocumentListener() {
            void update() {
                try {
                    LocalDate p = LocalDate.parse(tPinjam.getText().trim());
                    LocalDate k = LocalDate.parse(tKembali.getText().trim());
                    long days = ChronoUnit.DAYS.between(p, k);
                    if (days < 1 || days > Peminjaman.MAKS_DURASI_HARI) {
                        lblDurasi.setForeground(UiTheme.DANGER_FG);
                        lblDurasi.setText("Durasi harus antara 1 sampai 14 hari (saat ini: " + days + " hari)");
                    } else {
                        lblDurasi.setForeground(UiTheme.PRIMARY_SOFT_TEXT);
                        lblDurasi.setText("Durasi peminjaman: " + days + " hari (maks. 14 hari, gratis)");
                    }
                } catch (Exception ex) {
                    lblDurasi.setForeground(UiTheme.TEXT_SECONDARY);
                    lblDurasi.setText("Format tanggal: YYYY-MM-DD");
                }
            }
            @Override public void insertUpdate(DocumentEvent e) { update(); }
            @Override public void removeUpdate(DocumentEvent e) { update(); }
            @Override public void changedUpdate(DocumentEvent e) { update(); }
        };
        tPinjam.getDocument().addDocumentListener(dl);
        tKembali.getDocument().addDocumentListener(dl);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.add(dlgBanner, UiComponents.gbc(0, 0, 2, 1.0, new Insets(0, 0, 10, 0)));
        form.add(UiComponents.formField("Tanggal Pinjam", true, tPinjam, "Format YYYY-MM-DD"),
                UiComponents.gbc(0, 1, 1, 0.5, new Insets(0, 0, 12, 8)));
        form.add(UiComponents.formField("Tanggal Kembali", true, tKembali, "Maksimal 14 hari"),
                UiComponents.gbc(1, 1, 1, 0.5, new Insets(0, 8, 12, 0)));
        form.add(lblDurasi, UiComponents.gbc(0, 2, 2, 1.0, new Insets(0, 0, 12, 0)));
        form.add(UiComponents.formField("Catatan untuk Pemilik", false, tCatatan, "Opsional"),
                UiComponents.gbc(0, 3, 2, 1.0, new Insets(0, 0, 0, 0)));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        UiComponents.ActionButton btnBatal = new UiComponents.ActionButton("Batal", UiComponents.ButtonVariant.SECONDARY);
        UiComponents.ActionButton btnKirim = new UiComponents.ActionButton("Kirim Pengajuan", UiComponents.ButtonVariant.PRIMARY);
        footer.add(btnBatal);
        footer.add(btnKirim);

        JDialog dialog = UiComponents.createModal(this, "Ajukan Peminjaman Buku",
                "Buku: " + b.getJudul() + " (Pemilik: @" + b.getPemilik().getUsername() + ")",
                form, footer, 480);
        dialog.getRootPane().setDefaultButton(btnKirim);
        btnBatal.addActionListener(e -> dialog.dispose());
        btnKirim.addActionListener(e -> {
            try {
                LocalDate tglP = LocalDate.parse(tPinjam.getText().trim());
                LocalDate tglK = LocalDate.parse(tKembali.getText().trim());
                String cat = tCatatan.getText();
                // Validasi lokal dulu agar error langsung tampil di dialog
                new Peminjaman(b, mhs, tglP, tglK, cat);

                btnKirim.setEnabled(false);
                btnKirim.setText("Mengirim...");
                new SwingWorker<String, Void>() {
                    @Override
                    protected String doInBackground() {
                        return mhs.pinjamBuku(b, tglP, tglK, cat);
                    }

                    @Override
                    protected void done() {
                        btnKirim.setEnabled(true);
                        btnKirim.setText("Kirim Pengajuan");
                        try {
                            String res = get();
                            if ("OK".equals(res)) {
                                dialog.dispose();
                                tampilSukses("Pengajuan peminjaman dikirim ke @" + b.getPemilik().getUsername() + ".");
                                muatSemuaData(false);
                            } else {
                                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, res, false);
                            }
                        } catch (Exception ex) {
                            dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, ex.getMessage(), false);
                        }
                    }
                }.execute();
            } catch (Exception ex) {
                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                        "Input tidak valid: " + ex.getMessage(), false);
            }
        });
        dialog.setVisible(true);
    }

    private void aksiLaporBuku() {
        Buku b = pilihBukuKatalog();
        if (b == null) return;

        UiComponents.InlineBanner dlgBanner = new UiComponents.InlineBanner();
        UiComponents.CleanTextField tAlasan = new UiComponents.CleanTextField(28,
                "Jelaskan masalah buku (mis. deskripsi palsu, harga tidak wajar)");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.add(dlgBanner, UiComponents.gbc(0, 0, 1, 1.0, new Insets(0, 0, 10, 0)));
        form.add(UiComponents.formField("Alasan Laporan", true, tAlasan,
                "Akan ditinjau oleh Admin moderasi"),
                UiComponents.gbc(0, 1, 1, 1.0, new Insets(0, 0, 0, 0)));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        UiComponents.ActionButton btnBatal = new UiComponents.ActionButton("Batal", UiComponents.ButtonVariant.SECONDARY);
        UiComponents.ActionButton btnKirim = new UiComponents.ActionButton("Kirim Laporan", UiComponents.ButtonVariant.DANGER);
        footer.add(btnBatal);
        footer.add(btnKirim);

        JDialog dialog = UiComponents.createModal(this, "Lapor Buku Bermasalah",
                "Target: #" + b.getIdBuku() + " - " + b.getJudul(),
                form, footer, 460);
        dialog.getRootPane().setDefaultButton(btnKirim);
        btnBatal.addActionListener(e -> dialog.dispose());
        btnKirim.addActionListener(e -> {
            try {
                Laporan lap = new Laporan(mhs, "buku", b, null, tAlasan.getText(), LocalDate.now().toString());
                btnKirim.setEnabled(false);
                new SwingWorker<String, Void>() {
                    @Override protected String doInBackground() { return Laporan.simpanLaporan(lap); }
                    @Override protected void done() {
                        btnKirim.setEnabled(true);
                        try {
                            String res = get();
                            if ("OK".equals(res)) {
                                dialog.dispose();
                                tampilSukses("Laporan buku berhasil dikirim ke Admin.");
                            } else {
                                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, res, false);
                            }
                        } catch (Exception ex) {
                            dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, ex.getMessage(), false);
                        }
                    }
                }.execute();
            } catch (IllegalArgumentException ex) {
                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, ex.getMessage(), false);
            }
        });
        dialog.setVisible(true);
    }

    private void aksiLaporUser() {
        Buku terpilih = (tblKatalog.getSelectedRow() >= 0 && tblKatalog.getSelectedRow() < displayedKatalog.size())
                ? displayedKatalog.get(tblKatalog.getSelectedRow()) : null;

        UiComponents.InlineBanner dlgBanner = new UiComponents.InlineBanner();
        UiComponents.CleanTextField tUser = new UiComponents.CleanTextField(24, "Username mahasiswa terlapor");
        if (terpilih != null && !mhs.getUsername().equalsIgnoreCase(terpilih.getPemilik().getUsername())) {
            tUser.setText(terpilih.getPemilik().getUsername());
        }
        UiComponents.CleanTextField tAlasan = new UiComponents.CleanTextField(24,
                "Jelaskan pelanggaran atau kendala yang dialami");

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.add(dlgBanner, UiComponents.gbc(0, 0, 1, 1.0, new Insets(0, 0, 10, 0)));
        form.add(UiComponents.formField("Username Terlapor", true, tUser, null),
                UiComponents.gbc(0, 1, 1, 1.0, new Insets(0, 0, 12, 0)));
        form.add(UiComponents.formField("Alasan Laporan", true, tAlasan, null),
                UiComponents.gbc(0, 2, 1, 1.0, new Insets(0, 0, 0, 0)));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        UiComponents.ActionButton btnBatal = new UiComponents.ActionButton("Batal", UiComponents.ButtonVariant.SECONDARY);
        UiComponents.ActionButton btnKirim = new UiComponents.ActionButton("Kirim Laporan", UiComponents.ButtonVariant.DANGER);
        footer.add(btnBatal);
        footer.add(btnKirim);

        JDialog dialog = UiComponents.createModal(this, "Lapor Akun Mahasiswa",
                "Laporkan akun mahasiswa yang melanggar aturan platform", form, footer, 460);
        dialog.getRootPane().setDefaultButton(btnKirim);
        btnBatal.addActionListener(e -> dialog.dispose());
        btnKirim.addActionListener(e -> {
            try {
                Laporan lap = new Laporan(mhs, "user", null, tUser.getText(), tAlasan.getText(),
                        LocalDate.now().toString());
                btnKirim.setEnabled(false);
                new SwingWorker<String, Void>() {
                    @Override protected String doInBackground() { return Laporan.simpanLaporan(lap); }
                    @Override protected void done() {
                        btnKirim.setEnabled(true);
                        try {
                            String res = get();
                            if ("OK".equals(res)) {
                                dialog.dispose();
                                tampilSukses("Laporan pengguna berhasil dikirim ke Admin.");
                            } else {
                                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, res, false);
                            }
                        } catch (Exception ex) {
                            dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, ex.getMessage(), false);
                        }
                    }
                }.execute();
            } catch (IllegalArgumentException ex) {
                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, ex.getMessage(), false);
            }
        });
        dialog.setVisible(true);
    }

    // ==================== TAB 2: BUKU SAYA & PEMINJAMAN MASUK ====================

    private JPanel buatTabBukuSaya() {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);

        // Card atas: Daftar Buku Saya
        UiComponents.CardPanel cardBuku = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        cardBuku.setLayout(new BorderLayout(0, 8));

        JPanel bukuActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bukuActions.setOpaque(false);
        UiComponents.ActionButton btnTambahBuku = new UiComponents.ActionButton(
                "Tayangkan Buku", UiComponents.ButtonVariant.PRIMARY, UiTheme.IconType.PLUS);
        btnEditBuku = new UiComponents.ActionButton("Edit Terpilih",
                UiComponents.ButtonVariant.SECONDARY, UiTheme.IconType.EDIT);
        btnTarikBuku = new UiComponents.ActionButton("Tarik Listing",
                UiComponents.ButtonVariant.DANGER_OUTLINE, UiTheme.IconType.TRASH);
        bukuActions.add(btnTambahBuku);
        bukuActions.add(btnEditBuku);
        bukuActions.add(btnTarikBuku);

        cardBuku.add(UiComponents.sectionHeader("Daftar Buku Saya",
                "Kelola buku yang Anda jual atau pinjamkan (ubah/tarik saat 'tersedia')",
                bukuActions), BorderLayout.NORTH);

        modelBukuSaya = buatModel(new String[]{"ID", "Judul", "Mata Kuliah", "Mode", "Harga", "Status"});
        tblBukuSaya = new UiComponents.CleanTable(modelBukuSaya);
        tblBukuSaya.setEmptyState("Belum ada buku yang Anda tayangkan",
                "Klik 'Tayangkan Buku' untuk menambahkan buku kuliah bekas Anda.");
        tblBukuSaya.getColumnModel().getColumn(0).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblBukuSaya.getColumnModel().getColumn(3).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        tblBukuSaya.getColumnModel().getColumn(4).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblBukuSaya.getColumnModel().getColumn(5).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        UiComponents.setColumnWidths(tblBukuSaya, 50, 260, 190, 120, 105, 110);
        cardBuku.add(UiComponents.wrapTable(tblBukuSaya), BorderLayout.CENTER);

        // Card bawah: Permintaan Peminjaman Masuk
        UiComponents.CardPanel cardPinjam = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        cardPinjam.setLayout(new BorderLayout(0, 8));

        JPanel pinjamActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pinjamActions.setOpaque(false);
        btnSetujuiPinjam = new UiComponents.ActionButton("Setujui",
                UiComponents.ButtonVariant.PRIMARY, UiTheme.IconType.CHECK);
        btnTolakPinjam = new UiComponents.ActionButton("Tolak", UiComponents.ButtonVariant.DANGER_OUTLINE);
        btnSelesaiPinjam = new UiComponents.ActionButton("Tandai Dikembalikan", UiComponents.ButtonVariant.SECONDARY);
        pinjamActions.add(btnSetujuiPinjam);
        pinjamActions.add(btnTolakPinjam);
        pinjamActions.add(btnSelesaiPinjam);

        cardPinjam.add(UiComponents.sectionHeader("Permintaan Peminjaman Masuk",
                "Tinjau pengajuan pinjam buku milik Anda dari mahasiswa lain", pinjamActions),
                BorderLayout.NORTH);

        modelPinjamMasuk = buatModel(new String[]{
            "ID", "Buku", "Peminjam", "Tgl Pinjam", "Tgl Kembali", "Catatan", "Status"
        });
        tblPinjamMasuk = new UiComponents.CleanTable(modelPinjamMasuk);
        tblPinjamMasuk.setEmptyState("Belum ada permintaan peminjaman masuk",
                "Pengajuan pinjam dari mahasiswa lain akan muncul di sini.");
        tblPinjamMasuk.getColumnModel().getColumn(0).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblPinjamMasuk.getColumnModel().getColumn(6).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        UiComponents.setColumnWidths(tblPinjamMasuk, 50, 200, 110, 100, 100, 180, 105);
        cardPinjam.add(UiComponents.wrapTable(tblPinjamMasuk), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, cardBuku, cardPinjam);
        split.setBorder(null);
        split.setOpaque(false);
        split.setResizeWeight(0.5);
        page.add(split, BorderLayout.CENTER);

        // Listeners
        btnTambahBuku.addActionListener(e -> bukaDialogBuku(null));
        btnEditBuku.addActionListener(e -> {
            int row = tblBukuSaya.getSelectedRow();
            if (row >= 0 && row < cacheBukuSaya.size()) {
                bukaDialogBuku(cacheBukuSaya.get(row));
            }
        });
        btnTarikBuku.addActionListener(e -> aksiTarikBuku());
        btnSetujuiPinjam.addActionListener(e -> aksiPinjamMasuk("setujui"));
        btnTolakPinjam.addActionListener(e -> aksiPinjamMasuk("tolak"));
        btnSelesaiPinjam.addActionListener(e -> aksiPinjamMasuk("selesai"));

        tblBukuSaya.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiStatusAksiBukuSaya();
        });
        tblPinjamMasuk.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiStatusAksiPinjamMasuk();
        });

        perbaruiStatusAksiBukuSaya();
        perbaruiStatusAksiPinjamMasuk();
        return page;
    }

    private void perbaruiStatusAksiBukuSaya() {
        int row = tblBukuSaya.getSelectedRow();
        Buku b = (row >= 0 && row < cacheBukuSaya.size()) ? cacheBukuSaya.get(row) : null;
        boolean bisaUbah = b != null && b.bisaDiubahPemilik();
        btnEditBuku.setEnabled(bisaUbah);
        btnTarikBuku.setEnabled(bisaUbah);
        String tip = b == null ? "Pilih buku terlebih dahulu"
                : (!bisaUbah ? "Buku berstatus '" + b.getStatus() + "' tidak dapat diubah/ditarik" : null);
        btnEditBuku.setToolTipText(tip);
        btnTarikBuku.setToolTipText(tip);
    }

    private void perbaruiStatusAksiPinjamMasuk() {
        int row = tblPinjamMasuk.getSelectedRow();
        Peminjaman p = (row >= 0 && row < cachePinjamMasuk.size()) ? cachePinjamMasuk.get(row) : null;
        boolean menunggu = p != null && "menunggu".equals(p.getStatus());
        boolean disetujui = p != null && "disetujui".equals(p.getStatus());
        btnSetujuiPinjam.setEnabled(menunggu);
        btnTolakPinjam.setEnabled(menunggu);
        btnSelesaiPinjam.setEnabled(disetujui);
    }

    private void bukaDialogBuku(Buku existing) {
        boolean modeEdit = existing != null;

        UiComponents.InlineBanner dlgBanner = new UiComponents.InlineBanner();
        UiComponents.CleanTextField tJudul = new UiComponents.CleanTextField(16, "Contoh: Java How to Program");
        UiComponents.CleanTextField tDosen = new UiComponents.CleanTextField(16, "Contoh: Budi Santoyo, M.Kom.");
        UiComponents.CleanTextField tMatkul = new UiComponents.CleanTextField(16, "Contoh: Pemrograman Berorientasi Objek");
        JComboBox<String> cSem = UiComponents.styleComboBox(new JComboBox<>(new String[]{
            "0 - Umum", "1", "2", "3", "4", "5", "6", "7", "8"
        }));
        JComboBox<String> cKat = UiComponents.styleComboBox(new JComboBox<>(new String[]{"umum", "mkwk", "mkwu"}));
        JComboBox<String> cMode = UiComponents.styleComboBox(new JComboBox<>(new String[]{"jual", "pinjam", "keduanya"}));
        UiComponents.CleanTextField tHarga = new UiComponents.CleanTextField(16, "Contoh: 50000");
        UiComponents.CleanTextField tTipe = new UiComponents.CleanTextField(16, "Contoh: Buku Teks / Modul");

        if (modeEdit) {
            tJudul.setText(existing.getJudul());
            tDosen.setText(existing.getNamaDosen());
            tMatkul.setText(existing.getMataKuliah());
            cSem.setSelectedIndex(existing.getSemester());
            cKat.setSelectedItem(existing.getKategoriMk());
            cMode.setSelectedItem(existing.getModePenawaran());
            tHarga.setText(String.valueOf((long) existing.getHarga()));
            tTipe.setText(existing.getTipe());
        } else {
            tHarga.setText("0");
        }

        Runnable syncHargaByMode = () -> {
            boolean khususPinjam = "pinjam".equals(cMode.getSelectedItem());
            if (khususPinjam) {
                tHarga.setText("0");
            }
            tHarga.setEnabled(!khususPinjam);
        };
        cMode.addActionListener(e -> syncHargaByMode.run());
        syncHargaByMode.run();

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.add(dlgBanner, UiComponents.gbc(0, 0, 2, 1.0, new Insets(0, 0, 10, 0)));

        form.add(UiComponents.formField("Judul Buku", true, tJudul, null),
                UiComponents.gbc(0, 1, 2, 1.0, new Insets(0, 0, 12, 0)));
        form.add(UiComponents.formField("Mata Kuliah", false, tMatkul, "Isi '-' bila buku umum"),
                UiComponents.gbc(0, 2, 1, 0.5, new Insets(0, 0, 12, 8)));
        form.add(UiComponents.formField("Nama Dosen", false, tDosen, null),
                UiComponents.gbc(1, 2, 1, 0.5, new Insets(0, 8, 12, 0)));
        form.add(UiComponents.formField("Semester", true, cSem, null),
                UiComponents.gbc(0, 3, 1, 0.5, new Insets(0, 0, 12, 8)));
        form.add(UiComponents.formField("Kategori MK", true, cKat, null),
                UiComponents.gbc(1, 3, 1, 0.5, new Insets(0, 8, 12, 0)));
        form.add(UiComponents.formField("Mode Penawaran", true, cMode, null),
                UiComponents.gbc(0, 4, 1, 0.5, new Insets(0, 0, 12, 8)));
        form.add(UiComponents.formField("Harga Jual (Rp)", true, tHarga, "Otomatis 0 jika mode pinjam"),
                UiComponents.gbc(1, 4, 1, 0.5, new Insets(0, 8, 12, 0)));
        form.add(UiComponents.formField("Tipe / Keterangan Kondisi", false, tTipe, "Opsional"),
                UiComponents.gbc(0, 5, 2, 1.0, new Insets(0, 0, 0, 0)));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        UiComponents.ActionButton btnBatal = new UiComponents.ActionButton("Batal", UiComponents.ButtonVariant.SECONDARY);
        UiComponents.ActionButton btnSimpan = new UiComponents.ActionButton(
                modeEdit ? "Simpan Perubahan" : "Tayangkan Buku", UiComponents.ButtonVariant.PRIMARY);
        footer.add(btnBatal);
        footer.add(btnSimpan);

        JDialog dialog = UiComponents.createModal(this,
                modeEdit ? "Edit Buku #" + existing.getIdBuku() : "Tayangkan Buku Baru",
                "Pastikan informasi mata kuliah dan harga akurat agar mudah ditemukan pembeli/peminjam",
                form, footer, 540);
        dialog.getRootPane().setDefaultButton(btnSimpan);
        btnBatal.addActionListener(e -> dialog.dispose());
        btnSimpan.addActionListener(e -> {
            try {
                double harga = Double.parseDouble(tHarga.getText().trim());
                int sem = cSem.getSelectedIndex();
                String kat = (String) cKat.getSelectedItem();
                String mode = (String) cMode.getSelectedItem();

                Buku payload = modeEdit
                        ? new Buku(existing.getIdBuku(), tJudul.getText(), tDosen.getText(), tMatkul.getText(),
                                sem, kat, mode, harga, tTipe.getText(), "tersedia", mhs)
                        : new Buku(tJudul.getText(), tDosen.getText(), tMatkul.getText(),
                                sem, kat, mode, harga, tTipe.getText(), mhs);

                btnSimpan.setEnabled(false);
                btnSimpan.setText("Menyimpan...");
                new SwingWorker<String, Void>() {
                    @Override
                    protected String doInBackground() {
                        if (modeEdit) return mhs.editBuku(payload);
                        return mhs.jualBuku(payload) ? "OK" : "Gagal menyimpan buku ke database.";
                    }

                    @Override
                    protected void done() {
                        btnSimpan.setEnabled(true);
                        btnSimpan.setText(modeEdit ? "Simpan Perubahan" : "Tayangkan Buku");
                        try {
                            String res = get();
                            if ("OK".equals(res)) {
                                dialog.dispose();
                                tampilSukses(modeEdit ? "Perubahan buku disimpan." : "Buku berhasil ditayangkan.");
                                muatSemuaData(false);
                            } else {
                                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, res, false);
                            }
                        } catch (Exception ex) {
                            dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, ex.getMessage(), false);
                        }
                    }
                }.execute();
            } catch (Exception ex) {
                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                        "Data buku tidak valid: " + ex.getMessage(), false);
            }
        });
        dialog.setVisible(true);
    }

    private void aksiTarikBuku() {
        int row = tblBukuSaya.getSelectedRow();
        if (row < 0 || row >= cacheBukuSaya.size()) return;
        Buku b = cacheBukuSaya.get(row);
        if (!UiComponents.confirmAction(this, "Tarik Listing Buku",
                "Yakin ingin menarik buku #" + b.getIdBuku() + " (" + b.getJudul()
                        + ") dari katalog? Permintaan pinjam/tawaran menunggu untuk buku ini juga akan ditolak.",
                "Tarik Listing", true)) {
            return;
        }
        jalankanAksiBg(() -> mhs.tarikBuku(b.getIdBuku()), "Listing buku ditarik dari katalog.");
    }

    private void aksiPinjamMasuk(String aksi) {
        int row = tblPinjamMasuk.getSelectedRow();
        if (row < 0 || row >= cachePinjamMasuk.size()) return;
        Peminjaman p = cachePinjamMasuk.get(row);
        if ("tolak".equals(aksi) && !UiComponents.confirmAction(this, "Tolak Pengajuan Pinjam",
                "Tolak pengajuan peminjaman dari @" + p.getPeminjam().getUsername()
                        + " untuk \"" + p.getBuku().getJudul() + "\"?",
                "Ya, Tolak", true)) {
            return;
        }
        if ("selesai".equals(aksi) && !UiComponents.confirmAction(this, "Konfirmasi Pengembalian",
                "Tandai buku \"" + p.getBuku().getJudul() + "\" sudah dikembalikan oleh @"
                        + p.getPeminjam().getUsername() + "?",
                "Sudah Dikembalikan", false)) {
            return;
        }

        int idPinjam = p.getIdPeminjaman();
        jalankanAksiBg(() -> {
            if ("setujui".equals(aksi)) return Peminjaman.setujui(idPinjam, mhs);
            if ("tolak".equals(aksi)) return Peminjaman.tolak(idPinjam, mhs);
            return Peminjaman.selesaikan(idPinjam, mhs);
        }, "Status peminjaman diperbarui.");
    }

    // ==================== TAB 3: WISHLIST & TAWARAN ====================

    private JPanel buatTabWishlist() {
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setOpaque(false);

        // Top controls: segmented sub-tabs + primary CTA
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);

        CardLayout subCards = new CardLayout();
        JPanel subPanel = new JPanel(subCards);
        subPanel.setOpaque(false);

        UiComponents.SegmentedTabs seg = new UiComponents.SegmentedTabs();
        seg.addTab("Wishlist Saya & Tawaran Masuk", e -> subCards.show(subPanel, "saya"));
        seg.addTab("Bursa Wishlist Mahasiswa Lain", e -> subCards.show(subPanel, "bursa"));

        UiComponents.ActionButton btnBuatWl = new UiComponents.ActionButton(
                "Buat Wishlist", UiComponents.ButtonVariant.PRIMARY, UiTheme.IconType.PLUS);
        btnBuatWl.addActionListener(e -> bukaDialogWishlist());

        topBar.add(seg, BorderLayout.WEST);
        topBar.add(btnBuatWl, BorderLayout.EAST);
        page.add(topBar, BorderLayout.NORTH);

        // Sub-view 1: Wishlist Saya + Tawaran Masuk
        UiComponents.CardPanel cardWlSaya = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        cardWlSaya.setLayout(new BorderLayout(0, 8));

        JPanel wlSayaActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        wlSayaActions.setOpaque(false);
        btnHapusWl = new UiComponents.ActionButton("Hapus Wishlist",
                UiComponents.ButtonVariant.DANGER_OUTLINE, UiTheme.IconType.TRASH);
        wlSayaActions.add(btnHapusWl);
        cardWlSaya.add(UiComponents.sectionHeader("Wishlist Saya",
                "Pilih salah satu wishlist untuk melihat penawaran masuk dari mahasiswa lain",
                wlSayaActions), BorderLayout.NORTH);

        modelWlSaya = buatModel(new String[]{"ID", "Judul Dicari", "Mata Kuliah", "Dosen", "Sem", "Status"});
        tblWlSaya = new UiComponents.CleanTable(modelWlSaya);
        tblWlSaya.setEmptyState("Anda belum memiliki wishlist",
                "Klik 'Buat Wishlist' di kanan atas untuk mencari buku dari mahasiswa lain.");
        tblWlSaya.getColumnModel().getColumn(0).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblWlSaya.getColumnModel().getColumn(4).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.CENTER));
        tblWlSaya.getColumnModel().getColumn(5).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        UiComponents.setColumnWidths(tblWlSaya, 50, 240, 180, 150, 64, 130);
        cardWlSaya.add(UiComponents.wrapTable(tblWlSaya), BorderLayout.CENTER);

        UiComponents.CardPanel cardTawaran = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        cardTawaran.setLayout(new BorderLayout(0, 8));

        JPanel tawActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tawActions.setOpaque(false);
        btnTerimaTaw = new UiComponents.ActionButton("Terima Tawaran",
                UiComponents.ButtonVariant.PRIMARY, UiTheme.IconType.CHECK);
        btnTolakTaw = new UiComponents.ActionButton("Tolak Tawaran",
                UiComponents.ButtonVariant.DANGER_OUTLINE);
        tawActions.add(btnTerimaTaw);
        tawActions.add(btnTolakTaw);

        JPanel tawHead = UiComponents.sectionHeader("Tawaran Masuk",
                "Pilih wishlist di atas lalu tanggapi tawaran harga dari penawar", tawActions);
        lblTawaranHeader = (JLabel) ((JPanel) tawHead.getComponent(0)).getComponent(0);
        cardTawaran.add(tawHead, BorderLayout.NORTH);

        modelTawaranMasuk = buatModel(new String[]{
            "ID", "Penawar", "Buku Katalog", "Harga Tawaran", "Catatan", "Status"
        });
        tblTawaranMasuk = new UiComponents.CleanTable(modelTawaranMasuk);
        tblTawaranMasuk.setEmptyState("Belum ada tawaran ditampilkan",
                "Pilih salah satu wishlist Anda di atas untuk melihat tawaran masuk.");
        tblTawaranMasuk.getColumnModel().getColumn(0).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblTawaranMasuk.getColumnModel().getColumn(3).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblTawaranMasuk.getColumnModel().getColumn(5).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        UiComponents.setColumnWidths(tblTawaranMasuk, 50, 110, 220, 115, 210, 105);
        cardTawaran.add(UiComponents.wrapTable(tblTawaranMasuk), BorderLayout.CENTER);

        JSplitPane splitSaya = new JSplitPane(JSplitPane.VERTICAL_SPLIT, cardWlSaya, cardTawaran);
        splitSaya.setBorder(null);
        splitSaya.setOpaque(false);
        splitSaya.setResizeWeight(0.48);

        // Sub-view 2: Bursa Wishlist Mahasiswa Lain
        UiComponents.CardPanel cardBursa = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        cardBursa.setLayout(new BorderLayout(0, 12));

        JPanel bursaRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bursaRight.setOpaque(false);
        txtCariWlTerbuka = new UiComponents.CleanTextField(18, "Filter judul atau matkul...");
        btnKirimTaw = new UiComponents.ActionButton("Kirim Tawaran",
                UiComponents.ButtonVariant.PRIMARY, UiTheme.IconType.SWAP);
        bursaRight.add(txtCariWlTerbuka);
        bursaRight.add(btnKirimTaw);

        cardBursa.add(UiComponents.sectionHeader("Bursa Wishlist Mahasiswa Lain",
                "Bantu mahasiswa lain menemukan buku yang mereka cari dan ajukan penawaran harga",
                bursaRight), BorderLayout.NORTH);

        modelWlTerbuka = buatModel(new String[]{"ID", "Pemohon", "Judul Dicari", "Mata Kuliah", "Dosen", "Sem"});
        tblWlTerbuka = new UiComponents.CleanTable(modelWlTerbuka);
        tblWlTerbuka.setEmptyState("Belum ada wishlist terbuka dari mahasiswa lain",
                "Permintaan buku aktif dari mahasiswa lain akan tampil di sini.");
        tblWlTerbuka.getColumnModel().getColumn(0).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblWlTerbuka.getColumnModel().getColumn(5).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.CENTER));
        UiComponents.setColumnWidths(tblWlTerbuka, 50, 120, 260, 200, 160, 64);
        cardBursa.add(UiComponents.wrapTable(tblWlTerbuka), BorderLayout.CENTER);

        subPanel.add(splitSaya, "saya");
        subPanel.add(cardBursa, "bursa");
        page.add(subPanel, BorderLayout.CENTER);

        // Listeners
        tblWlSaya.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                muatTawaranMasukAsync();
                perbaruiStatusAksiWishlist();
            }
        });
        tblTawaranMasuk.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiStatusAksiWishlist();
        });
        tblWlTerbuka.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiStatusAksiWishlist();
        });

        txtCariWlTerbuka.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { renderWlTerbukaFiltered(); }
            @Override public void removeUpdate(DocumentEvent e) { renderWlTerbukaFiltered(); }
            @Override public void changedUpdate(DocumentEvent e) { renderWlTerbukaFiltered(); }
        });

        btnHapusWl.addActionListener(e -> aksiHapusWishlist());
        btnTerimaTaw.addActionListener(e -> aksiTanggapiTawaran(true));
        btnTolakTaw.addActionListener(e -> aksiTanggapiTawaran(false));
        btnKirimTaw.addActionListener(e -> aksiKirimTawaran());

        perbaruiStatusAksiWishlist();
        return page;
    }

    private void perbaruiStatusAksiWishlist() {
        int wlRow = tblWlSaya.getSelectedRow();
        Wishlist w = (wlRow >= 0 && wlRow < cacheWlSaya.size()) ? cacheWlSaya.get(wlRow) : null;
        btnHapusWl.setEnabled(w != null && "aktif".equals(w.getStatus()));

        int tawRow = tblTawaranMasuk.getSelectedRow();
        Tawaran t = (tawRow >= 0 && tawRow < cacheTawaranMasuk.size()) ? cacheTawaranMasuk.get(tawRow) : null;
        boolean menunggu = t != null && "menunggu".equals(t.getStatus());
        btnTerimaTaw.setEnabled(menunggu);
        btnTolakTaw.setEnabled(menunggu);

        int openRow = tblWlTerbuka.getSelectedRow();
        btnKirimTaw.setEnabled(openRow >= 0 && openRow < displayedWlTerbuka.size());
    }

    private void bukaDialogWishlist() {
        UiComponents.InlineBanner dlgBanner = new UiComponents.InlineBanner();
        UiComponents.CleanTextField tJudul = new UiComponents.CleanTextField(20, "Contoh: Pendidikan Kewarganegaraan");
        UiComponents.CleanTextField tMatkul = new UiComponents.CleanTextField(20, "Contoh: Kewarganegaraan");
        UiComponents.CleanTextField tDosen = new UiComponents.CleanTextField(20, "Opsional (contoh: Dr. Andi)");
        JComboBox<String> cSem = UiComponents.styleComboBox(new JComboBox<>(new String[]{
            "0 - Umum", "1", "2", "3", "4", "5", "6", "7", "8"
        }));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.add(dlgBanner, UiComponents.gbc(0, 0, 2, 1.0, new Insets(0, 0, 10, 0)));
        form.add(UiComponents.formField("Judul Buku Dicari", true, tJudul, null),
                UiComponents.gbc(0, 1, 2, 1.0, new Insets(0, 0, 12, 0)));
        form.add(UiComponents.formField("Mata Kuliah", true, tMatkul, null),
                UiComponents.gbc(0, 2, 1, 0.55, new Insets(0, 0, 12, 8)));
        form.add(UiComponents.formField("Semester", true, cSem, null),
                UiComponents.gbc(1, 2, 1, 0.45, new Insets(0, 8, 12, 0)));
        form.add(UiComponents.formField("Nama Dosen", false, tDosen, "Opsional"),
                UiComponents.gbc(0, 3, 2, 1.0, new Insets(0, 0, 0, 0)));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        UiComponents.ActionButton btnBatal = new UiComponents.ActionButton("Batal", UiComponents.ButtonVariant.SECONDARY);
        UiComponents.ActionButton btnSimpan = new UiComponents.ActionButton("Simpan Wishlist", UiComponents.ButtonVariant.PRIMARY);
        footer.add(btnBatal);
        footer.add(btnSimpan);

        JDialog dialog = UiComponents.createModal(this, "Buat Permintaan Wishlist Baru",
                "Mahasiswa lain yang memiliki buku sesuai permintaan dapat mengirimkan tawaran ke Anda",
                form, footer, 480);
        dialog.getRootPane().setDefaultButton(btnSimpan);
        btnBatal.addActionListener(e -> dialog.dispose());
        btnSimpan.addActionListener(e -> {
            try {
                // Validasi domain terlebih dahulu
                new Wishlist(mhs, tJudul.getText(), tMatkul.getText(), tDosen.getText(),
                        cSem.getSelectedIndex(), LocalDate.now().toString());
                btnSimpan.setEnabled(false);
                btnSimpan.setText("Menyimpan...");
                new SwingWorker<Boolean, Void>() {
                    @Override
                    protected Boolean doInBackground() {
                        return mhs.tambahWishlist(tJudul.getText(), tMatkul.getText(),
                                tDosen.getText(), cSem.getSelectedIndex());
                    }

                    @Override
                    protected void done() {
                        btnSimpan.setEnabled(true);
                        btnSimpan.setText("Simpan Wishlist");
                        try {
                            if (Boolean.TRUE.equals(get())) {
                                dialog.dispose();
                                tampilSukses("Wishlist berhasil ditambahkan.");
                                muatSemuaData(false);
                            } else {
                                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                                        "Gagal menyimpan wishlist ke database.", false);
                            }
                        } catch (Exception ex) {
                            dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, ex.getMessage(), false);
                        }
                    }
                }.execute();
            } catch (IllegalArgumentException ex) {
                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, ex.getMessage(), false);
            }
        });
        dialog.setVisible(true);
    }

    private void aksiHapusWishlist() {
        int row = tblWlSaya.getSelectedRow();
        if (row < 0 || row >= cacheWlSaya.size()) return;
        Wishlist w = cacheWlSaya.get(row);
        if (!UiComponents.confirmAction(this, "Hapus Wishlist",
                "Hapus wishlist \"" + w.getJudul() + "\"?", "Hapus", true)) {
            return;
        }
        jalankanAksiBg(() -> Wishlist.hapusWishlist(w.getIdWishlist(), mhs), "Wishlist dihapus.");
    }

    private void muatTawaranMasukAsync() {
        modelTawaranMasuk.setRowCount(0);
        cacheTawaranMasuk.clear();
        int row = tblWlSaya.getSelectedRow();
        if (row < 0 || row >= cacheWlSaya.size()) {
            lblTawaranHeader.setText("Tawaran Masuk");
            tblTawaranMasuk.setEmptyState("Belum ada tawaran ditampilkan",
                    "Pilih salah satu wishlist Anda di atas untuk melihat tawaran masuk.");
            perbaruiStatusAksiWishlist();
            return;
        }
        Wishlist selected = cacheWlSaya.get(row);
        lblTawaranHeader.setText("Tawaran Masuk — " + selected.getJudul());
        tblTawaranMasuk.setEmptyState("Belum ada tawaran untuk wishlist ini",
                "Tawaran harga dari mahasiswa lain akan muncul di sini.");

        new SwingWorker<List<Tawaran>, Void>() {
            @Override
            protected List<Tawaran> doInBackground() {
                return Tawaran.daftarUntukWishlist(selected.getIdWishlist());
            }

            @Override
            protected void done() {
                try {
                    cacheTawaranMasuk = get();
                    modelTawaranMasuk.setRowCount(0);
                    for (Tawaran t : cacheTawaranMasuk) {
                        modelTawaranMasuk.addRow(new Object[]{
                            t.getIdTawaran(),
                            "@" + t.getPenawar().getUsername(),
                            t.getBukuDitawarkan() == null ? "(Tanpa listing katalog)" : t.getBukuDitawarkan().getJudul(),
                            String.format("Rp%,.0f", t.getHargaTawaran()),
                            t.getCatatan().isEmpty() ? "-" : t.getCatatan(),
                            t.getStatus()
                        });
                    }
                    perbaruiStatusAksiWishlist();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void aksiTanggapiTawaran(boolean terima) {
        int row = tblTawaranMasuk.getSelectedRow();
        if (row < 0 || row >= cacheTawaranMasuk.size()) return;
        Tawaran t = cacheTawaranMasuk.get(row);
        String msg = terima
                ? "Terima tawaran dari @" + t.getPenawar().getUsername() + " sebesar "
                        + String.format("Rp%,.0f", t.getHargaTawaran())
                        + "? Transaksi COD dengan batas waktu 48 jam akan dibuat."
                : "Tolak tawaran dari @" + t.getPenawar().getUsername() + "?";
        if (!UiComponents.confirmAction(this,
                terima ? "Terima Tawaran" : "Tolak Tawaran",
                msg, terima ? "Terima Tawaran" : "Tolak", !terima)) {
            return;
        }

        int idTaw = t.getIdTawaran();
        jalankanAksiBg(() -> terima ? Wishlist.terimaTawaran(idTaw, mhs) : Wishlist.tolakTawaran(idTaw, mhs),
                terima ? "Tawaran diterima! Lanjutkan COD dalam 48 jam dan tunggu konfirmasi penawar."
                        : "Tawaran ditolak.");
    }

    private void aksiKirimTawaran() {
        int row = tblWlTerbuka.getSelectedRow();
        if (row < 0 || row >= displayedWlTerbuka.size()) return;
        Wishlist target = displayedWlTerbuka.get(row);

        List<Buku> bukuJualSaya = new ArrayList<>();
        for (Buku b : cacheBukuSaya) {
            if (b.isBisaDibeli()) bukuJualSaya.add(b);
        }
        String[] pilihanBuku = new String[bukuJualSaya.size() + 1];
        pilihanBuku[0] = "(Tanpa menautkan buku katalog)";
        for (int i = 0; i < bukuJualSaya.size(); i++) {
            Buku b = bukuJualSaya.get(i);
            pilihanBuku[i + 1] = "#" + b.getIdBuku() + " - " + b.getJudul();
        }

        UiComponents.InlineBanner dlgBanner = new UiComponents.InlineBanner();
        JComboBox<String> cmbBukuTaw = UiComponents.styleComboBox(new JComboBox<>(pilihanBuku));
        UiComponents.CleanTextField txtHarga = new UiComponents.CleanTextField(16, "Contoh: 45000");
        UiComponents.CleanTextField txtCatatan = new UiComponents.CleanTextField(16, "Contoh: Kondisi mulus 90%");

        cmbBukuTaw.addActionListener(e -> {
            int idx = cmbBukuTaw.getSelectedIndex();
            if (idx > 0 && txtHarga.getText().trim().isEmpty()) {
                txtHarga.setText(String.valueOf((long) bukuJualSaya.get(idx - 1).getHarga()));
            }
        });

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.add(dlgBanner, UiComponents.gbc(0, 0, 1, 1.0, new Insets(0, 0, 10, 0)));
        form.add(UiComponents.formField("Tautkan Buku Katalog", false, cmbBukuTaw,
                "Opsional — jika ditautkan, buku dikunci saat tawaran diterima"),
                UiComponents.gbc(0, 1, 1, 1.0, new Insets(0, 0, 12, 0)));
        form.add(UiComponents.formField("Harga Tawaran (Rp)", true, txtHarga, null),
                UiComponents.gbc(0, 2, 1, 1.0, new Insets(0, 0, 12, 0)));
        form.add(UiComponents.formField("Catatan untuk Pemohon", false, txtCatatan, "Opsional"),
                UiComponents.gbc(0, 3, 1, 1.0, new Insets(0, 0, 0, 0)));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        UiComponents.ActionButton btnBatal = new UiComponents.ActionButton("Batal", UiComponents.ButtonVariant.SECONDARY);
        UiComponents.ActionButton btnKirim = new UiComponents.ActionButton("Kirim Tawaran", UiComponents.ButtonVariant.PRIMARY);
        footer.add(btnBatal);
        footer.add(btnKirim);

        JDialog dialog = UiComponents.createModal(this,
                "Kirim Tawaran ke Wishlist",
                "Pemohon: @" + target.getPemohon().getUsername() + " • Dicari: " + target.getJudul(),
                form, footer, 470);
        dialog.getRootPane().setDefaultButton(btnKirim);
        btnBatal.addActionListener(e -> dialog.dispose());
        btnKirim.addActionListener(e -> {
            try {
                int idxBuku = cmbBukuTaw.getSelectedIndex();
                Buku bukuDipilih = idxBuku <= 0 ? null : bukuJualSaya.get(idxBuku - 1);
                double harga = Double.parseDouble(txtHarga.getText().trim());
                Tawaran taw = new Tawaran(target, mhs, bukuDipilih, harga, txtCatatan.getText());
                btnKirim.setEnabled(false);
                btnKirim.setText("Mengirim...");
                new SwingWorker<String, Void>() {
                    @Override protected String doInBackground() { return Tawaran.kirimTawaran(taw); }
                    @Override protected void done() {
                        btnKirim.setEnabled(true);
                        btnKirim.setText("Kirim Tawaran");
                        try {
                            String res = get();
                            if ("OK".equals(res)) {
                                dialog.dispose();
                                tampilSukses("Tawaran berhasil dikirim ke @" + target.getPemohon().getUsername() + ".");
                                muatSemuaData(false);
                            } else {
                                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, res, false);
                            }
                        } catch (Exception ex) {
                            dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR, ex.getMessage(), false);
                        }
                    }
                }.execute();
            } catch (Exception ex) {
                dlgBanner.showMessage(UiComponents.InlineBanner.Kind.ERROR,
                        "Input tawaran tidak valid: " + ex.getMessage(), false);
            }
        });
        dialog.setVisible(true);
    }

    private void renderWlTerbukaFiltered() {
        String kw = txtCariWlTerbuka == null ? "" : txtCariWlTerbuka.getText().trim().toLowerCase();
        displayedWlTerbuka = new ArrayList<>();
        for (Wishlist w : cacheWlTerbuka) {
            if (kw.isEmpty()
                    || w.getJudul().toLowerCase().contains(kw)
                    || w.getMataKuliah().toLowerCase().contains(kw)
                    || w.getPemohon().getUsername().toLowerCase().contains(kw)) {
                displayedWlTerbuka.add(w);
            }
        }
        modelWlTerbuka.setRowCount(0);
        for (Wishlist w : displayedWlTerbuka) {
            modelWlTerbuka.addRow(new Object[]{
                w.getIdWishlist(),
                "@" + w.getPemohon().getUsername(),
                w.getJudul(),
                w.getMataKuliah(),
                w.getNamaDosen().isEmpty() ? "-" : w.getNamaDosen(),
                w.getSemester() == 0 ? "Umum" : w.getSemester()
            });
        }
        perbaruiStatusAksiWishlist();
    }

    // ==================== TAB 4: TRANSAKSI COD & PINJAMAN SAYA ====================

    private JPanel buatTabTransaksi() {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);

        // Card Transaksi COD
        UiComponents.CardPanel cardTx = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        cardTx.setLayout(new BorderLayout(0, 8));

        JPanel txActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        txActions.setOpaque(false);
        btnKonfirmCod = new UiComponents.ActionButton("Konfirmasi COD Selesai (Penjual)",
                UiComponents.ButtonVariant.PRIMARY, UiTheme.IconType.CHECK);
        btnBatalTx = new UiComponents.ActionButton("Batalkan Transaksi",
                UiComponents.ButtonVariant.DANGER_OUTLINE);
        txActions.add(btnKonfirmCod);
        txActions.add(btnBatalTx);

        cardTx.add(UiComponents.sectionHeader("Transaksi Jual-Beli & COD (Batas 48 Jam)",
                "Konfirmasi COD selesai oleh penjual; otomatis batal setelah 48 jam",
                txActions), BorderLayout.NORTH);

        modelTransaksi = buatModel(new String[]{
                "ID", "Peran Saya", "Item", "Harga", "Status", "Batas Konfirmasi", "Selesai"
        });
        tblTransaksi = new UiComponents.CleanTable(modelTransaksi);
        tblTransaksi.setEmptyState("Belum ada transaksi COD",
                "Pembelian buku atau penerimaan tawaran wishlist akan tampil di sini.");
        tblTransaksi.getColumnModel().getColumn(0).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblTransaksi.getColumnModel().getColumn(1).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        tblTransaksi.getColumnModel().getColumn(3).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblTransaksi.getColumnModel().getColumn(4).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        UiComponents.setColumnWidths(tblTransaksi, 50, 100, 220, 100, 120, 145, 130);
        cardTx.add(UiComponents.wrapTable(tblTransaksi), BorderLayout.CENTER);

        // Card Pinjaman Saya
        UiComponents.CardPanel cardPinjam = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 16);
        cardPinjam.setLayout(new BorderLayout(0, 8));
        cardPinjam.add(UiComponents.sectionHeader("Riwayat Pengajuan Peminjaman Saya",
                "Pantau persetujuan pemilik dan tanggal pengembalian buku", null),
                BorderLayout.NORTH);

        modelPinjamSaya = buatModel(new String[]{
                "ID", "Buku", "Pemilik", "Tgl Pinjam", "Tgl Kembali", "Status"
        });
        tblPinjamSaya = new UiComponents.CleanTable(modelPinjamSaya);
        tblPinjamSaya.setEmptyState("Belum ada pengajuan peminjaman",
                "Ajukan peminjaman gratis dari halaman Katalog Buku.");
        tblPinjamSaya.getColumnModel().getColumn(0).setCellRenderer(
                new UiComponents.CleanCellRenderer(SwingConstants.RIGHT));
        tblPinjamSaya.getColumnModel().getColumn(5).setCellRenderer(new UiComponents.StatusBadgeRenderer());
        UiComponents.setColumnWidths(tblPinjamSaya, 50, 260, 130, 110, 110, 110);
        cardPinjam.add(UiComponents.wrapTable(tblPinjamSaya), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, cardTx, cardPinjam);
        split.setBorder(null);
        split.setOpaque(false);
        split.setResizeWeight(0.55);
        page.add(split, BorderLayout.CENTER);

        tblTransaksi.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) perbaruiStatusAksiTransaksi();
        });
        btnKonfirmCod.addActionListener(e -> aksiTransaksi(true));
        btnBatalTx.addActionListener(e -> aksiTransaksi(false));

        perbaruiStatusAksiTransaksi();
        return page;
    }

    private void perbaruiStatusAksiTransaksi() {
        int row = tblTransaksi.getSelectedRow();
        Transaksi t = (row >= 0 && row < cacheTransaksi.size()) ? cacheTransaksi.get(row) : null;
        boolean menunggu = t != null && "menunggu_konfirmasi".equals(t.getStatus());
        boolean adalahPenjual = t != null && mhs.getUsername().equals(t.getPemilik().getUsername());
        btnKonfirmCod.setEnabled(menunggu && adalahPenjual);
        btnBatalTx.setEnabled(menunggu);
        if (t != null && menunggu && !adalahPenjual) {
            btnKonfirmCod.setToolTipText("Hanya pihak penjual yang dapat mengonfirmasi COD selesai");
        } else {
            btnKonfirmCod.setToolTipText(null);
        }
    }

    private void aksiTransaksi(boolean konfirmasiCod) {
        int row = tblTransaksi.getSelectedRow();
        if (row < 0 || row >= cacheTransaksi.size()) return;
        Transaksi t = cacheTransaksi.get(row);
        String judul = konfirmasiCod ? "Konfirmasi COD Selesai" : "Batalkan Transaksi";
        String msg = konfirmasiCod
                ? "Konfirmasi bahwa pembayaran & serah terima COD untuk Transaksi #" + t.getIdTransaksi()
                        + " sudah selesai?"
                : "Batalkan Transaksi #" + t.getIdTransaksi() + "? Buku/wishlist akan dilepas kembali.";
        if (!UiComponents.confirmAction(this, judul, msg,
                konfirmasiCod ? "Ya, COD Selesai" : "Batalkan Transaksi", !konfirmasiCod)) {
            return;
        }
        int idTx = t.getIdTransaksi();
        jalankanAksiBg(() -> konfirmasiCod ? Transaksi.konfirmasiCod(idTx, mhs) : Transaksi.batalkan(idTx, mhs),
                konfirmasiCod ? "COD dikonfirmasi selesai!" : "Transaksi dibatalkan.");
    }

    // ==================== TAB 5: PROFIL ====================

    private JPanel buatTabProfil() {
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        // Kartu Profil Utama
        UiComponents.CardPanel cardInfo = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 22);
        cardInfo.setLayout(new BorderLayout(0, 16));
        cardInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
        cardInfo.setMaximumSize(new Dimension(720, 400));

        JPanel profileTop = new JPanel(new BorderLayout(14, 0));
        profileTop.setOpaque(false);
        profileTop.add(UiComponents.avatarBadge(mhs.getName(), 52,
                UiTheme.PRIMARY_SOFT, UiTheme.PRIMARY_SOFT_TEXT), BorderLayout.WEST);

        JPanel nameBlock = new JPanel(new BorderLayout(0, 3));
        nameBlock.setOpaque(false);
        JLabel lblNama = new JLabel(mhs.getName());
        lblNama.setFont(UiTheme.FONT_TITLE);
        lblNama.setForeground(UiTheme.TEXT_PRIMARY);
        JLabel lblRole = new JLabel("@" + mhs.getUsername() + " • Mahasiswa USU");
        lblRole.setFont(UiTheme.FONT_CAPTION);
        lblRole.setForeground(UiTheme.TEXT_SECONDARY);
        nameBlock.add(lblNama, BorderLayout.NORTH);
        nameBlock.add(lblRole, BorderLayout.CENTER);
        profileTop.add(nameBlock, BorderLayout.CENTER);
        cardInfo.add(profileTop, BorderLayout.NORTH);

        profilDetailsWrap = new JPanel();
        profilDetailsWrap.setOpaque(false);
        profilDetailsWrap.setLayout(new BoxLayout(profilDetailsWrap, BoxLayout.Y_AXIS));
        cardInfo.add(profilDetailsWrap, BorderLayout.CENTER);

        // Kartu Perbarui NIM
        UiComponents.CardPanel cardNim = new UiComponents.CardPanel(UiTheme.RADIUS_LG, 22);
        cardNim.setLayout(new BorderLayout(0, 12));
        cardNim.setAlignmentX(Component.LEFT_ALIGNMENT);
        cardNim.setMaximumSize(new Dimension(720, 175));
        cardNim.add(UiComponents.sectionHeader("Perbarui NIM",
                "NIM wajib berupa angka dan unik untuk setiap akun mahasiswa.", null),
                BorderLayout.NORTH);

        JPanel nimRow = new JPanel(new BorderLayout(12, 0));
        nimRow.setOpaque(false);
        txtNimBaru = new UiComponents.CleanTextField(20, "Masukkan NIM baru");
        txtNimBaru.setText(mhs.getNim());
        btnUpdateNim = new UiComponents.ActionButton("Simpan NIM", UiComponents.ButtonVariant.PRIMARY);
        nimRow.add(txtNimBaru, BorderLayout.CENTER);
        nimRow.add(btnUpdateNim, BorderLayout.EAST);
        cardNim.add(nimRow, BorderLayout.CENTER);

        btnUpdateNim.addActionListener(e -> aksiUpdateNim());
        txtNimBaru.addActionListener(e -> aksiUpdateNim());

        stack.add(cardInfo);
        stack.add(UiComponents.vGap(16));
        stack.add(cardNim);

        JScrollPane sp = new JScrollPane(stack);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        page.add(sp, BorderLayout.CENTER);
        renderDetailProfil();
        return page;
    }

    private void renderDetailProfil() {
        if (profilDetailsWrap == null) return;
        profilDetailsWrap.removeAll();
        profilDetailsWrap.add(UiComponents.detailRow("Username", "@" + mhs.getUsername()));
        profilDetailsWrap.add(UiComponents.detailRow("Nama Lengkap", mhs.getName()));
        profilDetailsWrap.add(UiComponents.detailRow("NIM", mhs.getNim()));
        profilDetailsWrap.add(UiComponents.detailRow("No HP / WhatsApp", mhs.getPhoneNumber()));
        profilDetailsWrap.add(UiComponents.detailRow("Email", mhs.getEmail()));
        profilDetailsWrap.add(UiComponents.detailRow("Status Akun", mhs.getStatusAkun().toUpperCase()));
        profilDetailsWrap.revalidate();
        profilDetailsWrap.repaint();
    }

    private void aksiUpdateNim() {
        String nimBaru = txtNimBaru.getText();
        btnUpdateNim.setEnabled(false);
        btnUpdateNim.setText("Menyimpan...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return mhs.updateNim(nimBaru);
            }

            @Override
            protected void done() {
                btnUpdateNim.setEnabled(true);
                btnUpdateNim.setText("Simpan NIM");
                try {
                    String res = get();
                    if ("OK".equals(res)) {
                        tampilSukses("NIM berhasil diperbarui menjadi " + mhs.getNim() + ".");
                        renderDetailProfil();
                        lblSidebarUserMeta.setText("@" + mhs.getUsername() + " • " + mhs.getNim());
                    } else {
                        tampilError(res);
                    }
                } catch (Exception ex) {
                    tampilError(ex.getMessage());
                }
            }
        }.execute();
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
        String kw = txtCari == null ? "" : txtCari.getText();
        int semIdx = cmbFilterSemester == null ? 0 : cmbFilterSemester.getSelectedIndex();

        new SwingWorker<DashboardSnapshot, Void>() {
            @Override
            protected DashboardSnapshot doInBackground() {
                DashboardSnapshot s = new DashboardSnapshot();
                s.ringkasan = mhs.ambilRingkasanHome();
                s.katalog = semIdx == 0 ? mhs.cariBuku(kw) : mhs.cariBuku(kw, semIdx);
                s.bukuSaya = mhs.daftarBukuMilikSendiri();
                s.pinjamMasuk = Peminjaman.daftarMasukUntukPemilik(mhs.getUsername());
                s.wlSaya = Wishlist.daftarMilikPemohon(mhs.getUsername());
                s.wlTerbuka = Wishlist.daftarTerbukaUntukPenawar(mhs.getUsername());
                s.transaksi = Transaksi.daftarUntukPengguna(mhs.getUsername());
                s.pinjamSaya = Peminjaman.daftarOlehPeminjam(mhs.getUsername());
                return s;
            }

            @Override
            protected void done() {
                btnRefresh.setEnabled(true);
                btnRefresh.setText("Muat Ulang");
                try {
                    DashboardSnapshot s = get();
                    terapkanSnapshot(s);
                    lblLastSync.setText("Diperbarui " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
                    if (showRefreshToast) {
                        tampilSukses("Semua data berhasil dimuat ulang.");
                    }
                } catch (Exception ex) {
                    tampilError("Gagal memuat data: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void terapkanSnapshot(DashboardSnapshot s) {
        statBuku.setStat(s.ringkasan[0], "Ditawarkan / berjalan");
        statWishlist.setStat(s.ringkasan[1], "Permintaan aktif");
        statBeli.setStat(s.ringkasan[2], "Transaksi COD tuntas");
        statPinjam.setStat(s.ringkasan[3], "Menunggu / disetujui");

        cacheKatalog = s.katalog;
        terapkanFilterModeKatalog();

        cacheBukuSaya = s.bukuSaya;
        modelBukuSaya.setRowCount(0);
        for (Buku b : cacheBukuSaya) {
            modelBukuSaya.addRow(new Object[]{
                b.getIdBuku(), b.getJudul(), b.getMataKuliah(), b.getModePenawaran(),
                "pinjam".equals(b.getModePenawaran()) ? "Gratis" : String.format("Rp%,.0f", b.getHarga()),
                b.getStatus()
            });
        }
        perbaruiStatusAksiBukuSaya();

        cachePinjamMasuk = s.pinjamMasuk;
        modelPinjamMasuk.setRowCount(0);
        int pendingPinjam = 0;
        for (Peminjaman p : cachePinjamMasuk) {
            if ("menunggu".equals(p.getStatus())) pendingPinjam++;
            modelPinjamMasuk.addRow(new Object[]{
                p.getIdPeminjaman(), p.getBuku().getJudul(), "@" + p.getPeminjam().getUsername(),
                p.getTglPinjam(), p.getTglKembali(),
                p.getCatatan().isEmpty() ? "-" : p.getCatatan(), p.getStatus()
            });
        }
        navBuku.setBadgeCount(pendingPinjam);
        perbaruiStatusAksiPinjamMasuk();

        cacheWlSaya = s.wlSaya;
        modelWlSaya.setRowCount(0);
        for (Wishlist w : cacheWlSaya) {
            modelWlSaya.addRow(new Object[]{
                w.getIdWishlist(), w.getJudul(), w.getMataKuliah(),
                w.getNamaDosen().isEmpty() ? "-" : w.getNamaDosen(),
                w.getSemester() == 0 ? "Umum" : w.getSemester(),
                w.getStatus()
            });
        }
        muatTawaranMasukAsync();

        cacheWlTerbuka = s.wlTerbuka;
        navWishlist.setBadgeCount(cacheWlTerbuka.size());
        renderWlTerbukaFiltered();

        cacheTransaksi = s.transaksi;
        modelTransaksi.setRowCount(0);
        int pendingCod = 0;
        for (Transaksi t : cacheTransaksi) {
            if ("menunggu_konfirmasi".equals(t.getStatus())) pendingCod++;
            String peran = mhs.getUsername().equals(t.getPembeli().getUsername())
                    ? "Pembeli" : "Penjual (Pemilik/Penawar)";
            String item = t.getBuku() != null ? t.getBuku().getJudul()
                    : (t.getTawaran() != null ? "Tawaran #" + t.getTawaran().getIdTawaran() : "-");
            modelTransaksi.addRow(new Object[]{
                t.getIdTransaksi(), peran, item, String.format("Rp%,.0f", t.getHarga()),
                t.getStatus(),
                UiComponents.formatTimestamp(t.getBatasKonfirmasi()),
                UiComponents.formatTimestamp(t.getTanggalSelesai())
            });
        }
        navTransaksi.setBadgeCount(pendingCod);
        perbaruiStatusAksiTransaksi();

        cachePinjamSaya = s.pinjamSaya;
        modelPinjamSaya.setRowCount(0);
        for (Peminjaman p : cachePinjamSaya) {
            modelPinjamSaya.addRow(new Object[]{
                p.getIdPeminjaman(), p.getBuku().getJudul(), "@" + p.getPemilik().getUsername(),
                p.getTglPinjam(), p.getTglKembali(), p.getStatus()
            });
        }

        renderDetailProfil();
    }

    private static final class DashboardSnapshot {
        int[] ringkasan = new int[4];
        List<Buku> katalog = new ArrayList<>();
        List<Buku> bukuSaya = new ArrayList<>();
        List<Peminjaman> pinjamMasuk = new ArrayList<>();
        List<Wishlist> wlSaya = new ArrayList<>();
        List<Wishlist> wlTerbuka = new ArrayList<>();
        List<Transaksi> transaksi = new ArrayList<>();
        List<Peminjaman> pinjamSaya = new ArrayList<>();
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

    private void tampilInfo(String teks) {
        banner.showMessage(UiComponents.InlineBanner.Kind.INFO, teks, true);
    }

    private void tampilError(String teks) {
        banner.showMessage(UiComponents.InlineBanner.Kind.ERROR, teks, false);
    }
}