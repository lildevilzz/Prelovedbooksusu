package prelovedbooks;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * HomeAdmin — Dashboard GUI Swing untuk Admin
 * (Kelola Laporan, Kelola Pengguna, Kelola Buku, Profil Admin).
 */
public class HomeAdmin extends JFrame {

    private final Admin admin;

    private DefaultTableModel modelLaporan, modelUser, modelBuku;
    private JTable tblLaporan, tblUser, tblBuku;
    private List<Laporan> cacheLaporan = new ArrayList<>();
    private List<Mahasiswa> cacheUser = new ArrayList<>();
    private List<Buku> cacheBuku = new ArrayList<>();

    public HomeAdmin(Admin admin) {
        this.admin = admin;
        setTitle("Preloved Books USU - Admin (" + admin.getUsername() + ")");
        setSize(980, 620);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 4, 12));
        header.add(new JLabel("Dashboard Admin - " + admin.getName()), BorderLayout.WEST);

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
        add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Kelola Laporan", buatTabLaporan());
        tabs.addTab("Kelola Pengguna", buatTabPengguna());
        tabs.addTab("Kelola Buku", buatTabBuku());
        tabs.addTab("Profil Admin", buatTabProfil());
        add(tabs, BorderLayout.CENTER);

        muatSemuaData();
    }

    private JPanel buatTabLaporan() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        modelLaporan = buatModel(new String[]{
            "ID", "Pelapor", "Jenis", "Target", "Alasan", "Status", "Tindakan", "Tanggal"
        });
        tblLaporan = buatTabel(modelLaporan);
        panel.add(new JScrollPane(tblLaporan), BorderLayout.CENTER);

        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnProses = new JButton("Tandai Diproses");
        JButton btnSelesai = new JButton("Selesaikan Laporan");
        bawah.add(btnProses);
        bawah.add(btnSelesai);
        panel.add(bawah, BorderLayout.SOUTH);

        btnProses.addActionListener(e -> aksiProsesLaporan());
        btnSelesai.addActionListener(e -> aksiSelesaikanLaporan());
        return panel;
    }

    private JPanel buatTabPengguna() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        modelUser = buatModel(new String[]{"Username", "Nama", "NIM", "No HP", "Email", "Status Akun"});
        tblUser = buatTabel(modelUser);
        panel.add(new JScrollPane(tblUser), BorderLayout.CENTER);

        JButton btnNonaktif = new JButton("Nonaktifkan Akun (Soft-Delete)");
        btnNonaktif.addActionListener(e -> aksiNonaktifkanUser());
        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bawah.add(btnNonaktif);
        panel.add(bawah, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buatTabBuku() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        modelBuku = buatModel(new String[]{"ID", "Judul", "Matkul", "Mode", "Harga", "Pemilik", "Status"});
        tblBuku = buatTabel(modelBuku);
        panel.add(new JScrollPane(tblBuku), BorderLayout.CENTER);

        JButton btnHapus = new JButton("Hapus Buku (Soft-Delete)");
        btnHapus.addActionListener(e -> aksiHapusBuku());
        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bawah.add(btnHapus);
        panel.add(bawah, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buatTabProfil() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JTextArea area = new JTextArea(admin.getRingkasanProfile());
        area.setEditable(false);
        panel.add(new JScrollPane(area), BorderLayout.CENTER);
        return panel;
    }

    private void aksiProsesLaporan() {
        int row = tblLaporan.getSelectedRow();
        if (row < 0 || row >= cacheLaporan.size()) {
            pesan("Pilih laporan terlebih dahulu.");
            return;
        }
        String res = admin.prosesLaporan(cacheLaporan.get(row).getIdLaporan());
        pesan("OK".equals(res) ? "Laporan ditandai 'diproses'." : res);
        muatSemuaData();
    }

    private void aksiSelesaikanLaporan() {
        int row = tblLaporan.getSelectedRow();
        if (row < 0 || row >= cacheLaporan.size()) {
            pesan("Pilih laporan terlebih dahulu.");
            return;
        }
        Laporan lap = cacheLaporan.get(row);
        JTextField txtTindakan = new JTextField();
        JCheckBox chkNonaktif = new JCheckBox("Sekaligus nonaktifkan akun/buku terlapor");
        JPanel form = new JPanel(new GridLayout(3, 1, 4, 4));
        form.add(new JLabel("Catatan tindakan Admin:"));
        form.add(txtTindakan);
        form.add(chkNonaktif);

        if (JOptionPane.showConfirmDialog(this, form,
                "Selesaikan Laporan #" + lap.getIdLaporan(),
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        String res = admin.selesaikanLaporan(lap.getIdLaporan(), txtTindakan.getText(),
                chkNonaktif.isSelected());
        pesan("OK".equals(res) ? "Laporan diselesaikan." : res);
        muatSemuaData();
    }

    private void aksiNonaktifkanUser() {
        int row = tblUser.getSelectedRow();
        if (row < 0 || row >= cacheUser.size()) {
            pesan("Pilih akun mahasiswa terlebih dahulu.");
            return;
        }
        Mahasiswa target = cacheUser.get(row);
        int konf = JOptionPane.showConfirmDialog(this,
                "Nonaktifkan akun @" + target.getUsername() + "?",
                "Konfirmasi Penonaktifan", JOptionPane.YES_NO_OPTION);
        if (konf != JOptionPane.YES_OPTION) return;

        String res = admin.deleteUser(target.getUsername());
        pesan("OK".equals(res) ? "Akun dinonaktifkan." : res);
        muatSemuaData();
    }

    private void aksiHapusBuku() {
        int row = tblBuku.getSelectedRow();
        if (row < 0 || row >= cacheBuku.size()) {
            pesan("Pilih buku terlebih dahulu.");
            return;
        }
        Buku target = cacheBuku.get(row);
        int konf = JOptionPane.showConfirmDialog(this,
                "Soft-delete buku #" + target.getIdBuku() + " (" + target.getJudul() + ")?",
                "Konfirmasi Hapus Buku", JOptionPane.YES_NO_OPTION);
        if (konf != JOptionPane.YES_OPTION) return;

        String res = admin.hapusBuku(target.getIdBuku());
        pesan("OK".equals(res) ? "Buku ditandai 'dihapus'." : res);
        muatSemuaData();
    }

    private void muatSemuaData() {
        cacheLaporan = Laporan.daftarSemuaLaporan();
        modelLaporan.setRowCount(0);
        for (Laporan l : cacheLaporan) {
            String target = "buku".equals(l.getJenisTerlapor())
                    ? (l.getBukuTerlapor() == null ? "-" : "#" + l.getBukuTerlapor().getIdBuku() + " " + l.getBukuTerlapor().getJudul())
                    : "@" + l.getUsernameTerlapor();
            modelLaporan.addRow(new Object[]{
                l.getIdLaporan(), l.getPelapor().getUsername(), l.getJenisTerlapor(),
                target, l.getAlasan(), l.getStatus(), l.getTindakan(), l.getTanggalLapor()
            });
        }

        cacheUser = admin.daftarSemuaMahasiswa();
        modelUser.setRowCount(0);
        for (Mahasiswa m : cacheUser) {
            modelUser.addRow(new Object[]{
                m.getUsername(), m.getName(), m.getNim(), m.getPhoneNumber(),
                m.getEmail(), m.getStatusAkun()
            });
        }

        cacheBuku = admin.daftarSemuaBuku();
        modelBuku.setRowCount(0);
        for (Buku b : cacheBuku) {
            modelBuku.addRow(new Object[]{
                b.getIdBuku(), b.getJudul(), b.getMataKuliah(), b.getModePenawaran(),
                String.format("Rp%,.0f", b.getHarga()), b.getPemilik().getUsername(), b.getStatus()
            });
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
