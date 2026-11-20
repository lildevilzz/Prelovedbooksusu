package prelovedbooks;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * HomeMahasiswa — Dashboard utama GUI Swing untuk Mahasiswa
 * (Katalog & Cari, Buku Saya & Peminjaman, Wishlist & Tawaran, Transaksi COD, Profil).
 */
public class HomeMahasiswa extends JFrame {

    private final Mahasiswa mhs;
    private final JLabel lblRingkasan = new JLabel();

    // Katalog
    private JTextField txtCari;
    private JComboBox<String> cmbFilterSemester;
    private DefaultTableModel modelKatalog;
    private JTable tblKatalog;
    private List<Buku> cacheKatalog = new ArrayList<>();

    // Buku Saya + Peminjaman Masuk
    private JTextField txtJudulBuku, txtDosenBuku, txtMatkulBuku, txtHargaBuku, txtTipeBuku;
    private JComboBox<Integer> cmbSemBuku;
    private JComboBox<String> cmbKatBuku, cmbModeBuku;
    private Integer idBukuDiedit = null;
    private DefaultTableModel modelBukuSaya, modelPinjamMasuk;
    private JTable tblBukuSaya, tblPinjamMasuk;
    private List<Buku> cacheBukuSaya = new ArrayList<>();
    private List<Peminjaman> cachePinjamMasuk = new ArrayList<>();

    // Wishlist & Tawaran
    private JTextField txtWlJudul, txtWlMatkul, txtWlDosen;
    private JComboBox<Integer> cmbWlSem;
    private DefaultTableModel modelWlSaya, modelTawaranMasuk, modelWlTerbuka;
    private JTable tblWlSaya, tblTawaranMasuk, tblWlTerbuka;
    private List<Wishlist> cacheWlSaya = new ArrayList<>();
    private List<Tawaran> cacheTawaranMasuk = new ArrayList<>();
    private List<Wishlist> cacheWlTerbuka = new ArrayList<>();

    // Transaksi & Pinjaman Saya
    private DefaultTableModel modelTransaksi, modelPinjamSaya;
    private JTable tblTransaksi, tblPinjamSaya;
    private List<Transaksi> cacheTransaksi = new ArrayList<>();
    private List<Peminjaman> cachePinjamSaya = new ArrayList<>();

    // Profil
    private JTextArea txtProfil;
    private JTextField txtNimBaru;

    public HomeMahasiswa(Mahasiswa mhs) {
        this.mhs = mhs;
        setTitle("Preloved Books USU - Mahasiswa (" + mhs.getUsername() + ")");
        setSize(1020, 680);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        add(buatHeader(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Katalog & Cari Buku", buatTabKatalog());
        tabs.addTab("Buku Saya & Peminjaman", buatTabBukuSaya());
        tabs.addTab("Wishlist & Tawaran", buatTabWishlist());
        tabs.addTab("Transaksi COD & Pinjaman", buatTabTransaksi());
        tabs.addTab("Profil", buatTabProfil());
        add(tabs, BorderLayout.CENTER);

        muatSemuaData();
    }

    private JPanel buatHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 4, 12));
        JLabel lblJudul = new JLabel("Halo, " + mhs.getName() + " (NIM: " + mhs.getNim() + ")");
        header.add(lblJudul, BorderLayout.WEST);
        header.add(lblRingkasan, BorderLayout.CENTER);

        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnRefresh = new JButton("Refresh Semua");
        JButton btnLogout = new JButton("Logout");
        btnRefresh.addActionListener(e -> muatSemuaData());
        btnLogout.addActionListener(e -> {
            new Login().setVisible(true);
            dispose();
        });
        kanan.add(btnRefresh);
        kanan.add(btnLogout);
        header.add(kanan, BorderLayout.EAST);
        return header;
    }

    // ==================== TAB 1: KATALOG & CARI ====================

    private JPanel buatTabKatalog() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        txtCari = new JTextField(24);
        String[] semOps = {"Semua Sem", "1", "2", "3", "4", "5", "6", "7", "8"};
        cmbFilterSemester = new JComboBox<>(semOps);
        JButton btnCari = new JButton("Cari");
        atas.add(new JLabel("Kata kunci (Judul/MK/Dosen):"));
        atas.add(txtCari);
        atas.add(cmbFilterSemester);
        atas.add(btnCari);
        panel.add(atas, BorderLayout.NORTH);

        modelKatalog = buatModel(new String[]{
            "ID", "Judul", "Mata Kuliah", "Kategori", "Dosen", "Sem", "Mode", "Harga", "Pemilik"
        });
        tblKatalog = buatTabel(modelKatalog);
        panel.add(new JScrollPane(tblKatalog), BorderLayout.CENTER);

        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnDetail = new JButton("Lihat Detail");
        JButton btnBeli = new JButton("Beli (COD)");
        JButton btnPinjam = new JButton("Ajukan Pinjam");
        JButton btnLaporBuku = new JButton("Lapor Buku");
        JButton btnLaporUser = new JButton("Lapor Mahasiswa");
        bawah.add(btnDetail);
        bawah.add(btnBeli);
        bawah.add(btnPinjam);
        bawah.add(btnLaporBuku);
        bawah.add(btnLaporUser);
        panel.add(bawah, BorderLayout.SOUTH);

        btnCari.addActionListener(e -> muatKatalog());
        btnDetail.addActionListener(e -> aksiLihatDetail());
        btnBeli.addActionListener(e -> aksiBeliBuku());
        btnPinjam.addActionListener(e -> aksiPinjamBuku());
        btnLaporBuku.addActionListener(e -> aksiLaporBuku());
        btnLaporUser.addActionListener(e -> aksiLaporUser());
        return panel;
    }

    private void muatKatalog() {
        String kw = txtCari == null ? "" : txtCari.getText();
        int idx = cmbFilterSemester == null ? 0 : cmbFilterSemester.getSelectedIndex();
        cacheKatalog = idx == 0 ? mhs.cariBuku(kw) : mhs.cariBuku(kw, idx);
        modelKatalog.setRowCount(0);
        for (Buku b : cacheKatalog) {
            modelKatalog.addRow(new Object[]{
                b.getIdBuku(), b.getJudul(), b.getMataKuliah(), b.getKategoriMk().toUpperCase(),
                b.getNamaDosen(), b.getSemester() == 0 ? "Umum" : b.getSemester(),
                b.getModePenawaran(),
                "pinjam".equals(b.getModePenawaran()) ? "-" : String.format("Rp%,.0f", b.getHarga()),
                b.getPemilik().getUsername()
            });
        }
    }

    private Buku pilihBukuKatalog() {
        int row = tblKatalog.getSelectedRow();
        if (row < 0 || row >= cacheKatalog.size()) {
            pesan("Pilih buku pada tabel katalog terlebih dahulu.");
            return null;
        }
        return cacheKatalog.get(row);
    }

    private void aksiLihatDetail() {
        Buku b = pilihBukuKatalog();
        if (b != null) {
            JOptionPane.showMessageDialog(this, b.getRingkasanDetail(),
                    "Detail Buku", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void aksiBeliBuku() {
        Buku b = pilihBukuKatalog();
        if (b == null) return;
        String hasil = mhs.beliBuku(b);
        if ("OK".equals(hasil)) {
            pesan("Pesanan dibuat (status: menunggu_konfirmasi). Buku dikunci sebagai 'dipesan' selama 48 jam untuk COD dengan pemilik.");
            muatSemuaData();
        } else {
            pesan(hasil);
        }
    }

    private void aksiPinjamBuku() {
        Buku b = pilihBukuKatalog();
        if (b == null) return;
        JTextField tPinjam = new JTextField(LocalDate.now().toString());
        JTextField tKembali = new JTextField(LocalDate.now().plusDays(7).toString());
        JTextField tCatatan = new JTextField();
        JPanel form = new JPanel(new GridLayout(3, 2, 4, 4));
        form.add(new JLabel("Tgl Pinjam (YYYY-MM-DD):")); form.add(tPinjam);
        form.add(new JLabel("Tgl Kembali (maks 14 hari):")); form.add(tKembali);
        form.add(new JLabel("Catatan (opsional):")); form.add(tCatatan);
        if (JOptionPane.showConfirmDialog(this, form, "Ajukan Peminjaman",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            String hasil = mhs.pinjamBuku(b, LocalDate.parse(tPinjam.getText().trim()),
                    LocalDate.parse(tKembali.getText().trim()), tCatatan.getText());
            pesan("OK".equals(hasil) ? "Pengajuan peminjaman dikirim ke pemilik." : hasil);
            muatSemuaData();
        } catch (Exception ex) {
            pesan("Input tidak valid: " + ex.getMessage());
        }
    }

    private void aksiLaporBuku() {
        Buku b = pilihBukuKatalog();
        if (b == null) return;
        String alasan = JOptionPane.showInputDialog(this, "Alasan melaporkan buku \"" + b.getJudul() + "\":");
        if (alasan == null) return;
        try {
            Laporan lap = new Laporan(mhs, "buku", b, null, alasan, LocalDate.now().toString());
            String res = Laporan.simpanLaporan(lap);
            pesan("OK".equals(res) ? "Laporan buku berhasil dikirim ke Admin." : res);
        } catch (IllegalArgumentException ex) {
            pesan(ex.getMessage());
        }
    }

    private void aksiLaporUser() {
        JTextField tUser = new JTextField();
        JTextField tAlasan = new JTextField();
        JPanel form = new JPanel(new GridLayout(2, 2, 4, 4));
        form.add(new JLabel("Username Terlapor:")); form.add(tUser);
        form.add(new JLabel("Alasan Laporan:")); form.add(tAlasan);
        if (JOptionPane.showConfirmDialog(this, form, "Lapor Mahasiswa",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Laporan lap = new Laporan(mhs, "user", null, tUser.getText(), tAlasan.getText(),
                    LocalDate.now().toString());
            String res = Laporan.simpanLaporan(lap);
            pesan("OK".equals(res) ? "Laporan pengguna berhasil dikirim ke Admin." : res);
        } catch (IllegalArgumentException ex) {
            pesan(ex.getMessage());
        }
    }

    // ==================== TAB 2: BUKU SAYA & PEMINJAMAN MASUK ====================

    private JPanel buatTabBukuSaya() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));

        JPanel formWrap = new JPanel(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(2, 8, 4, 4));
        txtJudulBuku = new JTextField();
        txtDosenBuku = new JTextField();
        txtMatkulBuku = new JTextField();
        cmbSemBuku = new JComboBox<>(new Integer[]{0, 1, 2, 3, 4, 5, 6, 7, 8});
        cmbKatBuku = new JComboBox<>(new String[]{"umum", "mkwk", "mkwu"});
        cmbModeBuku = new JComboBox<>(new String[]{"jual", "pinjam", "keduanya"});
        txtHargaBuku = new JTextField("0");
        txtTipeBuku = new JTextField();

        form.add(new JLabel("Judul")); form.add(txtJudulBuku);
        form.add(new JLabel("Dosen")); form.add(txtDosenBuku);
        form.add(new JLabel("Mata Kuliah")); form.add(txtMatkulBuku);
        form.add(new JLabel("Semester (0=Umum)")); form.add(cmbSemBuku);
        form.add(new JLabel("Kategori MK")); form.add(cmbKatBuku);
        form.add(new JLabel("Mode")); form.add(cmbModeBuku);
        form.add(new JLabel("Harga Jual")); form.add(txtHargaBuku);
        form.add(new JLabel("Tipe (opsional)")); form.add(txtTipeBuku);
        formWrap.add(form, BorderLayout.CENTER);

        JPanel tombolForm = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnTambah = new JButton("Tayangkan Buku Baru");
        JButton btnIsiEdit = new JButton("Muat ke Form Edit");
        JButton btnSimpanEdit = new JButton("Simpan Perubahan");
        JButton btnTarik = new JButton("Tarik Listing");
        JButton btnReset = new JButton("Reset Form");
        tombolForm.add(btnTambah);
        tombolForm.add(btnIsiEdit);
        tombolForm.add(btnSimpanEdit);
        tombolForm.add(btnTarik);
        tombolForm.add(btnReset);
        formWrap.add(tombolForm, BorderLayout.SOUTH);
        panel.add(formWrap, BorderLayout.NORTH);

        modelBukuSaya = buatModel(new String[]{"ID", "Judul", "Matkul", "Mode", "Harga", "Status"});
        tblBukuSaya = buatTabel(modelBukuSaya);

        modelPinjamMasuk = buatModel(new String[]{
            "ID Pinjam", "Buku", "Peminjam", "Tgl Pinjam", "Tgl Kembali", "Catatan", "Status"
        });
        tblPinjamMasuk = buatTabel(modelPinjamMasuk);

        JPanel panelPinjamMasuk = new JPanel(new BorderLayout());
        panelPinjamMasuk.setBorder(BorderFactory.createTitledBorder("Permintaan Peminjaman Masuk"));
        panelPinjamMasuk.add(new JScrollPane(tblPinjamMasuk), BorderLayout.CENTER);
        JPanel aksiPinjam = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnSetujui = new JButton("Setujui Pinjaman");
        JButton btnTolak = new JButton("Tolak");
        JButton btnSelesaiPinjam = new JButton("Tandai Dikembalikan");
        aksiPinjam.add(btnSetujui);
        aksiPinjam.add(btnTolak);
        aksiPinjam.add(btnSelesaiPinjam);
        panelPinjamMasuk.add(aksiPinjam, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tblBukuSaya), panelPinjamMasuk);
        split.setResizeWeight(0.5);
        panel.add(split, BorderLayout.CENTER);

        btnTambah.addActionListener(e -> aksiSimpanBuku(false));
        btnIsiEdit.addActionListener(e -> isiFormEditBuku());
        btnSimpanEdit.addActionListener(e -> aksiSimpanBuku(true));
        btnTarik.addActionListener(e -> aksiTarikBuku());
        btnReset.addActionListener(e -> resetFormBuku());
        btnSetujui.addActionListener(e -> aksiPinjamMasuk("setujui"));
        btnTolak.addActionListener(e -> aksiPinjamMasuk("tolak"));
        btnSelesaiPinjam.addActionListener(e -> aksiPinjamMasuk("selesai"));
        return panel;
    }

    private void aksiSimpanBuku(boolean modeEdit) {
        try {
            double harga = Double.parseDouble(txtHargaBuku.getText().trim());
            int sem = (Integer) cmbSemBuku.getSelectedItem();
            String kat = (String) cmbKatBuku.getSelectedItem();
            String mode = (String) cmbModeBuku.getSelectedItem();
            if (!modeEdit) {
                Buku baru = new Buku(txtJudulBuku.getText(), txtDosenBuku.getText(),
                        txtMatkulBuku.getText(), sem, kat, mode, harga, txtTipeBuku.getText(), mhs);
                pesan(mhs.jualBuku(baru) ? "Buku berhasil ditayangkan." : "Gagal menyimpan buku.");
            } else {
                if (idBukuDiedit == null) {
                    pesan("Klik 'Muat ke Form Edit' dari tabel buku Anda dulu.");
                    return;
                }
                Buku ubah = new Buku(idBukuDiedit, txtJudulBuku.getText(), txtDosenBuku.getText(),
                        txtMatkulBuku.getText(), sem, kat, mode, harga, txtTipeBuku.getText(),
                        "tersedia", mhs);
                String res = mhs.editBuku(ubah);
                pesan("OK".equals(res) ? "Perubahan buku disimpan." : res);
            }
            resetFormBuku();
            muatSemuaData();
        } catch (Exception ex) {
            pesan("Data buku tidak valid: " + ex.getMessage());
        }
    }

    private void isiFormEditBuku() {
        int row = tblBukuSaya.getSelectedRow();
        if (row < 0 || row >= cacheBukuSaya.size()) {
            pesan("Pilih buku Anda di tabel terlebih dahulu.");
            return;
        }
        Buku b = cacheBukuSaya.get(row);
        idBukuDiedit = b.getIdBuku();
        txtJudulBuku.setText(b.getJudul());
        txtDosenBuku.setText(b.getNamaDosen());
        txtMatkulBuku.setText(b.getMataKuliah());
        cmbSemBuku.setSelectedItem(b.getSemester());
        cmbKatBuku.setSelectedItem(b.getKategoriMk());
        cmbModeBuku.setSelectedItem(b.getModePenawaran());
        txtHargaBuku.setText(String.valueOf((long) b.getHarga()));
        txtTipeBuku.setText(b.getTipe());
    }

    private void resetFormBuku() {
        idBukuDiedit = null;
        txtJudulBuku.setText("");
        txtDosenBuku.setText("");
        txtMatkulBuku.setText("");
        cmbSemBuku.setSelectedIndex(0);
        cmbKatBuku.setSelectedIndex(0);
        cmbModeBuku.setSelectedIndex(0);
        txtHargaBuku.setText("0");
        txtTipeBuku.setText("");
    }

    private void aksiTarikBuku() {
        int row = tblBukuSaya.getSelectedRow();
        if (row < 0 || row >= cacheBukuSaya.size()) {
            pesan("Pilih buku Anda terlebih dahulu.");
            return;
        }
        String res = mhs.tarikBuku(cacheBukuSaya.get(row).getIdBuku());
        pesan("OK".equals(res) ? "Listing buku ditarik ('dihapus')." : res);
        muatSemuaData();
    }

    private void aksiPinjamMasuk(String aksi) {
        int row = tblPinjamMasuk.getSelectedRow();
        if (row < 0 || row >= cachePinjamMasuk.size()) {
            pesan("Pilih baris pengajuan peminjaman.");
            return;
        }
        int idPinjam = cachePinjamMasuk.get(row).getIdPeminjaman();
        String res;
        if ("setujui".equals(aksi)) {
            res = Peminjaman.setujui(idPinjam, mhs);
        } else if ("tolak".equals(aksi)) {
            res = Peminjaman.tolak(idPinjam, mhs);
        } else {
            res = Peminjaman.selesaikan(idPinjam, mhs);
        }
        pesan("OK".equals(res) ? "Status peminjaman diperbarui." : res);
        muatSemuaData();
    }

    // ==================== TAB 3: WISHLIST & TAWARAN ====================

    private JPanel buatTabWishlist() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));

        JPanel formWl = new JPanel(new FlowLayout(FlowLayout.LEFT));
        txtWlJudul = new JTextField(14);
        txtWlMatkul = new JTextField(12);
        txtWlDosen = new JTextField(12);
        cmbWlSem = new JComboBox<>(new Integer[]{0, 1, 2, 3, 4, 5, 6, 7, 8});
        JButton btnTambahWl = new JButton("Tambah Wishlist");
        formWl.add(new JLabel("Judul dicari:")); formWl.add(txtWlJudul);
        formWl.add(new JLabel("Matkul:")); formWl.add(txtWlMatkul);
        formWl.add(new JLabel("Dosen:")); formWl.add(txtWlDosen);
        formWl.add(new JLabel("Sem:")); formWl.add(cmbWlSem);
        formWl.add(btnTambahWl);
        panel.add(formWl, BorderLayout.NORTH);

        modelWlSaya = buatModel(new String[]{"ID", "Judul Dicari", "Matkul", "Dosen", "Sem", "Status"});
        tblWlSaya = buatTabel(modelWlSaya);
        tblWlSaya.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) muatTawaranMasuk();
        });

        modelTawaranMasuk = buatModel(new String[]{"ID Tawaran", "Penawar", "Buku Katalog", "Harga Tawaran", "Catatan", "Status"});
        tblTawaranMasuk = buatTabel(modelTawaranMasuk);

        modelWlTerbuka = buatModel(new String[]{"ID", "Pemohon", "Judul Dicari", "Matkul", "Dosen", "Sem"});
        tblWlTerbuka = buatTabel(modelWlTerbuka);

        JPanel panelKiri = new JPanel(new BorderLayout(4, 4));
        panelKiri.setBorder(BorderFactory.createTitledBorder("Wishlist Saya & Tawaran Masuk"));
        JPanel aksiWl = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnHapusWl = new JButton("Hapus Wishlist");
        JButton btnTerimaTaw = new JButton("Terima Tawaran");
        JButton btnTolakTaw = new JButton("Tolak Tawaran");
        aksiWl.add(btnHapusWl);
        aksiWl.add(btnTerimaTaw);
        aksiWl.add(btnTolakTaw);

        JSplitPane splitKiri = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tblWlSaya), new JScrollPane(tblTawaranMasuk));
        splitKiri.setResizeWeight(0.5);
        panelKiri.add(splitKiri, BorderLayout.CENTER);
        panelKiri.add(aksiWl, BorderLayout.SOUTH);

        JPanel panelKanan = new JPanel(new BorderLayout(4, 4));
        panelKanan.setBorder(BorderFactory.createTitledBorder("Wishlist Mahasiswa Lain (Kirim Tawaran)"));
        panelKanan.add(new JScrollPane(tblWlTerbuka), BorderLayout.CENTER);
        JButton btnKirimTaw = new JButton("Kirim Tawaran ke Wishlist Terpilih");
        panelKanan.add(btnKirimTaw, BorderLayout.SOUTH);

        JSplitPane splitUtama = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, panelKiri, panelKanan);
        splitUtama.setResizeWeight(0.55);
        panel.add(splitUtama, BorderLayout.CENTER);

        btnTambahWl.addActionListener(e -> aksiTambahWishlist());
        btnHapusWl.addActionListener(e -> aksiHapusWishlist());
        btnTerimaTaw.addActionListener(e -> aksiTanggapiTawaran(true));
        btnTolakTaw.addActionListener(e -> aksiTanggapiTawaran(false));
        btnKirimTaw.addActionListener(e -> aksiKirimTawaran());
        return panel;
    }

    private void aksiTambahWishlist() {
        try {
            boolean ok = mhs.tambahWishlist(txtWlJudul.getText(), txtWlMatkul.getText(),
                    txtWlDosen.getText(), (Integer) cmbWlSem.getSelectedItem());
            if (ok) {
                txtWlJudul.setText("");
                txtWlMatkul.setText("");
                txtWlDosen.setText("");
                muatSemuaData();
            } else {
                pesan("Gagal menyimpan wishlist.");
            }
        } catch (IllegalArgumentException ex) {
            pesan(ex.getMessage());
        }
    }

    private void aksiHapusWishlist() {
        int row = tblWlSaya.getSelectedRow();
        if (row < 0 || row >= cacheWlSaya.size()) {
            pesan("Pilih wishlist Anda terlebih dahulu.");
            return;
        }
        String res = Wishlist.hapusWishlist(cacheWlSaya.get(row).getIdWishlist(), mhs);
        pesan("OK".equals(res) ? "Wishlist dihapus." : res);
        muatSemuaData();
    }

    private void muatTawaranMasuk() {
        modelTawaranMasuk.setRowCount(0);
        cacheTawaranMasuk.clear();
        int row = tblWlSaya.getSelectedRow();
        if (row < 0 || row >= cacheWlSaya.size()) return;
        cacheTawaranMasuk = Tawaran.daftarUntukWishlist(cacheWlSaya.get(row).getIdWishlist());
        for (Tawaran t : cacheTawaranMasuk) {
            modelTawaranMasuk.addRow(new Object[]{
                t.getIdTawaran(), t.getPenawar().getUsername(),
                t.getBukuDitawarkan() == null ? "(Tanpa listing katalog)" : t.getBukuDitawarkan().getJudul(),
                String.format("Rp%,.0f", t.getHargaTawaran()), t.getCatatan(), t.getStatus()
            });
        }
    }

    private void aksiTanggapiTawaran(boolean terima) {
        int row = tblTawaranMasuk.getSelectedRow();
        if (row < 0 || row >= cacheTawaranMasuk.size()) {
            pesan("Pilih tawaran pada tabel terlebih dahulu.");
            return;
        }
        int idTawaran = cacheTawaranMasuk.get(row).getIdTawaran();
        String res = terima ? Wishlist.terimaTawaran(idTawaran, mhs)
                : Wishlist.tolakTawaran(idTawaran, mhs);
        pesan("OK".equals(res)
                ? (terima ? "Tawaran diterima! Lanjutkan COD dalam 48 jam dan tunggu konfirmasi penawar."
                        : "Tawaran ditolak.")
                : res);
        muatSemuaData();
    }

    private void aksiKirimTawaran() {
        int row = tblWlTerbuka.getSelectedRow();
        if (row < 0 || row >= cacheWlTerbuka.size()) {
            pesan("Pilih wishlist mahasiswa lain di sebelah kanan.");
            return;
        }
        Wishlist target = cacheWlTerbuka.get(row);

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

        JComboBox<String> cmbBukuTaw = new JComboBox<>(pilihanBuku);
        JTextField txtHarga = new JTextField();
        JTextField txtCatatan = new JTextField();
        JPanel form = new JPanel(new GridLayout(3, 2, 4, 4));
        form.add(new JLabel("Buku Katalog (opsional):")); form.add(cmbBukuTaw);
        form.add(new JLabel("Harga Tawaran (Rp):")); form.add(txtHarga);
        form.add(new JLabel("Catatan:")); form.add(txtCatatan);

        if (JOptionPane.showConfirmDialog(this, form,
                "Tawarkan ke \"" + target.getJudul() + "\"",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            int idxBuku = cmbBukuTaw.getSelectedIndex();
            Buku bukuDipilih = idxBuku <= 0 ? null : bukuJualSaya.get(idxBuku - 1);
            double harga = Double.parseDouble(txtHarga.getText().trim());
            Tawaran taw = new Tawaran(target, mhs, bukuDipilih, harga, txtCatatan.getText());
            String res = Tawaran.kirimTawaran(taw);
            pesan("OK".equals(res) ? "Tawaran berhasil dikirim." : res);
            muatSemuaData();
        } catch (Exception ex) {
            pesan("Input tawaran tidak valid: " + ex.getMessage());
        }
    }

    // ==================== TAB 4: TRANSAKSI COD & PINJAMAN SAYA ====================

    private JPanel buatTabTransaksi() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        modelTransaksi = buatModel(new String[]{
            "ID", "Peran Saya", "Item", "Harga", "Status", "Batas Konfirmasi", "Selesai"
        });
        tblTransaksi = buatTabel(modelTransaksi);

        JPanel panelTx = new JPanel(new BorderLayout());
        panelTx.setBorder(BorderFactory.createTitledBorder("Transaksi Jual-Beli & COD (Batas 48 Jam)"));
        panelTx.add(new JScrollPane(tblTransaksi), BorderLayout.CENTER);
        JPanel aksiTx = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnKonfirmCod = new JButton("Konfirmasi COD Selesai (Penjual)");
        JButton btnBatalTx = new JButton("Batalkan Transaksi");
        aksiTx.add(btnKonfirmCod);
        aksiTx.add(btnBatalTx);
        panelTx.add(aksiTx, BorderLayout.SOUTH);

        modelPinjamSaya = buatModel(new String[]{
            "ID", "Buku", "Pemilik", "Tgl Pinjam", "Tgl Kembali", "Status"
        });
        tblPinjamSaya = buatTabel(modelPinjamSaya);
        JPanel panelPinjam = new JPanel(new BorderLayout());
        panelPinjam.setBorder(BorderFactory.createTitledBorder("Riwayat Pengajuan Peminjaman Saya"));
        panelPinjam.add(new JScrollPane(tblPinjamSaya), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, panelTx, panelPinjam);
        split.setResizeWeight(0.55);
        panel.add(split, BorderLayout.CENTER);

        btnKonfirmCod.addActionListener(e -> aksiTransaksi(true));
        btnBatalTx.addActionListener(e -> aksiTransaksi(false));
        return panel;
    }

    private void aksiTransaksi(boolean konfirmasiCod) {
        int row = tblTransaksi.getSelectedRow();
        if (row < 0 || row >= cacheTransaksi.size()) {
            pesan("Pilih transaksi terlebih dahulu.");
            return;
        }
        int idTx = cacheTransaksi.get(row).getIdTransaksi();
        String res = konfirmasiCod
                ? Transaksi.konfirmasiCod(idTx, mhs)
                : Transaksi.batalkan(idTx, mhs);
        pesan("OK".equals(res)
                ? (konfirmasiCod ? "COD dikonfirmasi selesai!" : "Transaksi dibatalkan.")
                : res);
        muatSemuaData();
    }

    // ==================== TAB 5: PROFIL ====================

    private JPanel buatTabProfil() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        txtProfil = new JTextArea(mhs.getRingkasanProfile());
        txtProfil.setEditable(false);
        JPanel ubahNim = new JPanel(new FlowLayout(FlowLayout.LEFT));
        txtNimBaru = new JTextField(mhs.getNim(), 16);
        JButton btnUpdateNim = new JButton("Perbarui NIM");
        ubahNim.add(new JLabel("NIM Baru:"));
        ubahNim.add(txtNimBaru);
        ubahNim.add(btnUpdateNim);

        btnUpdateNim.addActionListener(e -> {
            String res = mhs.updateNim(txtNimBaru.getText());
            pesan("OK".equals(res) ? "NIM diperbarui." : res);
            txtProfil.setText(mhs.getRingkasanProfile());
            setTitle("Preloved Books USU - Mahasiswa (" + mhs.getUsername() + ")");
        });

        panel.add(new JScrollPane(txtProfil));
        panel.add(ubahNim);
        return panel;
    }

    // ==================== REFRESH & HELPER ====================

    private void muatSemuaData() {
        int[] r = mhs.ambilRingkasanHome();
        lblRingkasan.setText(String.format(
                "  |  Buku Saya: %d  |  Wishlist: %d  |  Beli Selesai: %d  |  Pinjaman Aktif: %d",
                r[0], r[1], r[2], r[3]));

        muatKatalog();

        cacheBukuSaya = mhs.daftarBukuMilikSendiri();
        modelBukuSaya.setRowCount(0);
        for (Buku b : cacheBukuSaya) {
            modelBukuSaya.addRow(new Object[]{
                b.getIdBuku(), b.getJudul(), b.getMataKuliah(), b.getModePenawaran(),
                String.format("Rp%,.0f", b.getHarga()), b.getStatus()
            });
        }

        cachePinjamMasuk = Peminjaman.daftarMasukUntukPemilik(mhs.getUsername());
        modelPinjamMasuk.setRowCount(0);
        for (Peminjaman p : cachePinjamMasuk) {
            modelPinjamMasuk.addRow(new Object[]{
                p.getIdPeminjaman(), p.getBuku().getJudul(), p.getPeminjam().getUsername(),
                p.getTglPinjam(), p.getTglKembali(), p.getCatatan(), p.getStatus()
            });
        }

        cacheWlSaya = Wishlist.daftarMilikPemohon(mhs.getUsername());
        modelWlSaya.setRowCount(0);
        for (Wishlist w : cacheWlSaya) {
            modelWlSaya.addRow(new Object[]{
                w.getIdWishlist(), w.getJudul(), w.getMataKuliah(),
                w.getNamaDosen(), w.getSemester() == 0 ? "Umum" : w.getSemester(), w.getStatus()
            });
        }
        muatTawaranMasuk();

        cacheWlTerbuka = Wishlist.daftarTerbukaUntukPenawar(mhs.getUsername());
        modelWlTerbuka.setRowCount(0);
        for (Wishlist w : cacheWlTerbuka) {
            modelWlTerbuka.addRow(new Object[]{
                w.getIdWishlist(), w.getPemohon().getUsername(), w.getJudul(),
                w.getMataKuliah(), w.getNamaDosen(), w.getSemester() == 0 ? "Umum" : w.getSemester()
            });
        }

        cacheTransaksi = Transaksi.daftarUntukPengguna(mhs.getUsername());
        modelTransaksi.setRowCount(0);
        for (Transaksi t : cacheTransaksi) {
            String peran = mhs.getUsername().equals(t.getPembeli().getUsername())
                    ? "Pembeli" : "Penjual (Pemilik/Penawar)";
            String item = t.getBuku() != null ? t.getBuku().getJudul()
                    : (t.getTawaran() != null ? "Tawaran #" + t.getTawaran().getIdTawaran() : "-");
            modelTransaksi.addRow(new Object[]{
                t.getIdTransaksi(), peran, item, String.format("Rp%,.0f", t.getHarga()),
                t.getStatus(), t.getBatasKonfirmasi(), t.getTanggalSelesai()
            });
        }

        cachePinjamSaya = Peminjaman.daftarOlehPeminjam(mhs.getUsername());
        modelPinjamSaya.setRowCount(0);
        for (Peminjaman p : cachePinjamSaya) {
            modelPinjamSaya.addRow(new Object[]{
                p.getIdPeminjaman(), p.getBuku().getJudul(), p.getPemilik().getUsername(),
                p.getTglPinjam(), p.getTglKembali(), p.getStatus()
            });
        }

        if (txtProfil != null) {
            txtProfil.setText(mhs.getRingkasanProfile());
        }
    }

    private DefaultTableModel buatModel(String[] kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private JTable buatTabel(DefaultTableModel model) {
        JTable tabel = new JTable(model);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return tabel;
    }

    private void pesan(String teks) {
        JOptionPane.showMessageDialog(this, teks);
    }
}
