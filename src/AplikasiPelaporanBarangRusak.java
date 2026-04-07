import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class AplikasiPelaporanBarangRusak extends JFrame {
    // Data in-memory (diisi dari DB saat login)
    private static final List<Laporan> DATABASE_LAPORAN = new ArrayList<>();
    private static final Map<String, Teknisi> DATABASE_TEKNISI = new HashMap<>();

    private User currentUser;
    private JPanel mainPanel;
    private CardLayout cardLayout;

    // Color scheme
    private final Color PRIMARY_COLOR = new Color(30, 64, 175);
    private final Color SUCCESS_COLOR = new Color(34, 197, 94);
    private final Color WARNING_COLOR = new Color(234, 179, 8);
    private final Color DANGER_COLOR = new Color(239, 68, 68);
    private final Color BACKGROUND_COLOR = new Color(249, 250, 251);

    public AplikasiPelaporanBarangRusak() {
        setTitle("🔧 Sistem Pelaporan Barang Rusak");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null);

        mainPanel = new JPanel();
        cardLayout = new CardLayout();
        mainPanel.setLayout(cardLayout);

        tampilkanLogin();

        add(mainPanel);
        setVisible(true);
    }

    // ==================== HELPER CLASSES ====================
    static class User {
        int id;
        String username, password, role, nama;

        User(int id, String username, String password, String role, String nama) {
            this.id = id;
            this.username = username;
            this.password = password;
            this.role = role;
            this.nama = nama;
        }
    }

    static class Teknisi {
        String id, nama, spesialisasi;
        int jumlahPerbaikan;

        Teknisi(String id, String nama, String spesialisasi, int jumlahPerbaikan) {
            this.id = id;
            this.nama = nama;
            this.spesialisasi = spesialisasi;
            this.jumlahPerbaikan = jumlahPerbaikan;
        }
    }

    static class Laporan {
        String id, namaSiswa, jenisBarang, deskripsi, lokasi;
        String status; // PENDING, DISETUJUI, DITOLAK, DITERIMA, DIPROSES, SELESAI
        String teknisiId, catatanPerbaikan;
        Date tanggal;

        Laporan(String id, String namaSiswa, String jenisBarang, String deskripsi, String lokasi) {
            this.id = id;
            this.namaSiswa = namaSiswa;
            this.jenisBarang = jenisBarang;
            this.deskripsi = deskripsi;
            this.lokasi = lokasi;
            this.status = "PENDING";
            this.tanggal = new Date();
            this.catatanPerbaikan = "";
        }
    }

    // ==================== LOGIN PANEL ====================
    private void tampilkanLogin() {
        JPanel loginPanel = new JPanel(new GridBagLayout());
        loginPanel.setBackground(BACKGROUND_COLOR);

        // Main card
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                BorderFactory.createEmptyBorder(40, 40, 40, 40)));
        card.setPreferredSize(new Dimension(400, 450));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;

        // Icon/Logo
        JLabel iconLabel = new JLabel("🔧", JLabel.CENTER);
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 60));
        gbc.gridy = 0;
        card.add(iconLabel, gbc);

        JLabel judul = new JLabel("Sistem Pelaporan", JLabel.CENTER);
        judul.setFont(new Font("Segoe UI", Font.BOLD, 24));
        judul.setForeground(PRIMARY_COLOR);
        gbc.gridy = 1;
        card.add(judul, gbc);

        JLabel subjudul = new JLabel("Barang Rusak Sekolah", JLabel.CENTER);
        subjudul.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subjudul.setForeground(new Color(107, 114, 128));
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 10, 20, 10);
        card.add(subjudul, gbc);

        gbc.insets = new Insets(10, 10, 10, 10);

        JLabel labelUser = new JLabel("Username");
        labelUser.setFont(new Font("Segoe UI", Font.BOLD, 13));
        labelUser.setForeground(new Color(55, 65, 81));
        gbc.gridy = 3;
        card.add(labelUser, gbc);

        JTextField fieldUser = createStyledTextField();
        gbc.gridy = 4;
        card.add(fieldUser, gbc);

        JLabel labelPass = new JLabel("Password");
        labelPass.setFont(new Font("Segoe UI", Font.BOLD, 13));
        labelPass.setForeground(new Color(55, 65, 81));
        gbc.gridy = 5;
        card.add(labelPass, gbc);

        JPasswordField fieldPass = createStyledPasswordField();
        gbc.gridy = 6;
        card.add(fieldPass, gbc);

        JLabel errorLabel = new JLabel("", JLabel.CENTER);
        errorLabel.setForeground(DANGER_COLOR);
        errorLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        gbc.gridy = 7;
        card.add(errorLabel, gbc);

        JButton btnLogin = createPrimaryButton("Masuk");
        btnLogin.addActionListener(e -> {
            String username = fieldUser.getText().trim();
            String password = new String(fieldPass.getPassword());

            if (username.isEmpty() || password.isEmpty()) {
                errorLabel.setText("Username dan password wajib diisi!");
                return;
            }

            try {
                Connection conn = Config.configDB();
                String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, username);
                ps.setString(2, password);
                ResultSet rs = ps.executeQuery();

                if (rs.next()) {
                    currentUser = new User(
                            rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("password"),
                            rs.getString("role").toUpperCase(),
                            rs.getString("nama"));
                    errorLabel.setText("");
                    fieldUser.setText("");
                    fieldPass.setText("");

                    // Muat data dari DB dulu
                    loadDataFromDB();
                    loadDashboard();
                } else {
                    errorLabel.setText("Username atau password salah!");
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                errorLabel.setText("Database Error: " + ex.getMessage());
            }
        });

        gbc.gridy = 8;
        gbc.insets = new Insets(20, 10, 10, 10);
        card.add(btnLogin, gbc);

        loginPanel.add(card);
        mainPanel.add(loginPanel, "login");
    }

    private void loadDashboard() {
        // Hapus panel lama jika ada
        Component[] components = mainPanel.getComponents();
        for (Component comp : components) {
            if (!comp.equals(mainPanel.getComponent(0))) { // Keep login panel
                mainPanel.remove(comp);
            }
        }

        switch (currentUser.role) {
            case "SISWA":
                tampilkanDashboardSiswa();
                cardLayout.show(mainPanel, "dashboardSiswa");
                break;
            case "ADMIN":
                tampilkanDashboardAdmin();
                cardLayout.show(mainPanel, "dashboardAdmin");
                break;
            case "TEKNISI":
                tampilkanDashboardTeknisi();
                cardLayout.show(mainPanel, "dashboardTeknisi");
                break;
        }
    }

    private void loadDataFromDB() {
        try {
            Connection conn = Config.configDB();

            // Clear existing data
            DATABASE_LAPORAN.clear();
            DATABASE_TEKNISI.clear();

            // Load Laporan
            String sqlLaporan = "SELECT l.*, u.nama as nama_pelapor FROM laporan_barang l " +
                    "LEFT JOIN users u ON l.id_siswa = u.id";
            Statement stmt = conn.createStatement();
            ResultSet rsLap = stmt.executeQuery(sqlLaporan);
            while (rsLap.next()) {
                String id = "LPR" + String.format("%03d", rsLap.getInt("id"));
                String namaSiswa = rsLap.getString("nama_pelapor");
                if (namaSiswa == null)
                    namaSiswa = "User " + rsLap.getInt("id_siswa");

                Laporan lap = new Laporan(
                        id,
                        namaSiswa,
                        rsLap.getString("nama_barang"),
                        rsLap.getString("deskripsi"),
                        rsLap.getString("lokasi"));
                lap.status = rsLap.getString("status");
                lap.tanggal = rsLap.getTimestamp("tanggal_lapor");
                lap.catatanPerbaikan = rsLap.getString("catatan_teknisi");
                lap.teknisiId = (rsLap.getObject("id_teknisi") != null) ? String.valueOf(rsLap.getInt("id_teknisi"))
                        : null;

                DATABASE_LAPORAN.add(lap);
            }

            // Load Teknisi (dari tabel Petugas)
            String sqlTeknisi = "SELECT * FROM Petugas WHERE jabatan LIKE '%teknisi%' OR jabatan = 'Admin'";
            ResultSet rsTek = stmt.executeQuery(sqlTeknisi);
            while (rsTek.next()) {
                String id = String.valueOf(rsTek.getInt("id_petugas"));
                DATABASE_TEKNISI.put(id, new Teknisi(
                        id,
                        rsTek.getString("nama"),
                        rsTek.getString("jabatan"),
                        0 // Default perbaikan 0, bisa dihitung dari sql perbaikan jika mau
                ));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ==================== DASHBOARD SISWA ====================
    private void tampilkanDashboardSiswa() {
        JPanel dashboard = new JPanel(new BorderLayout());
        dashboard.setBackground(BACKGROUND_COLOR);

        // Header
        JPanel header = createHeader("Dashboard Siswa");
        dashboard.add(header, BorderLayout.NORTH);

        // Content
        JPanel content = new JPanel(new BorderLayout(20, 20));
        content.setBackground(BACKGROUND_COLOR);
        content.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Button panel
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        btnPanel.setBackground(BACKGROUND_COLOR);

        JButton btnBuatLaporan = createPrimaryButton("+ Buat Laporan Baru");
        btnBuatLaporan.addActionListener(e -> {
            tampilkanFormLaporanSiswa();
            cardLayout.show(mainPanel, "formLaporan");
        });

        JButton btnRefresh = createSecondaryButton("🔄 Refresh");
        btnRefresh.addActionListener(e -> {
            loadDashboard();
        });

        btnPanel.add(btnBuatLaporan);
        btnPanel.add(btnRefresh);

        content.add(btnPanel, BorderLayout.NORTH);

        // Table laporan
        JPanel tablePanel = createTableLaporanSiswa();
        content.add(tablePanel, BorderLayout.CENTER);

        dashboard.add(content, BorderLayout.CENTER);
        mainPanel.add(dashboard, "dashboardSiswa");
    }

    private JPanel createTableLaporanSiswa() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)));

        JLabel title = new JLabel("📋 Riwayat Laporan Saya");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 15, 0));
        panel.add(title, BorderLayout.NORTH);

        String[] columns = { "ID", "Tanggal", "Jenis Barang", "Lokasi", "Status" };
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        // Filter laporan milik siswa ini
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        for (Laporan lap : DATABASE_LAPORAN) {
            if (lap.namaSiswa.equals(currentUser.nama)) {
                model.addRow(new Object[] {
                        lap.id,
                        sdf.format(lap.tanggal),
                        lap.jenisBarang,
                        lap.lokasi,
                        lap.status
                });
            }
        }

        JTable table = new JTable(model);
        styleTable(table);

        // Custom renderer untuk kolom status dengan warna
        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                String status = value.toString();

                if (!isSelected) {
                    switch (status) {
                        case "PENDING":
                        case "DITOLAK":
                            c.setBackground(new Color(254, 226, 226)); // Red light
                            c.setForeground(new Color(185, 28, 28));
                            break;
                        case "DISETUJUI":
                        case "DITERIMA":
                        case "DIPROSES":
                            c.setBackground(new Color(254, 249, 195)); // Yellow light
                            c.setForeground(new Color(161, 98, 7));
                            break;
                        case "SELESAI":
                            c.setBackground(new Color(220, 252, 231)); // Green light
                            c.setForeground(new Color(21, 128, 61));
                            break;
                        default:
                            c.setBackground(Color.WHITE);
                            c.setForeground(Color.BLACK);
                    }
                }
                setHorizontalAlignment(CENTER);
                setFont(new Font("Segoe UI", Font.BOLD, 12));
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private void tampilkanFormLaporanSiswa() {
        JPanel formPanel = new JPanel(new BorderLayout());
        formPanel.setBackground(BACKGROUND_COLOR);

        // Header
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 15));
        header.setBackground(PRIMARY_COLOR);

        JButton btnBack = new JButton("← Kembali");
        btnBack.setForeground(Color.WHITE);
        btnBack.setBackground(PRIMARY_COLOR);
        btnBack.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnBack.setBorderPainted(false);
        btnBack.setFocusPainted(false);
        btnBack.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnBack.addActionListener(e -> cardLayout.show(mainPanel, "dashboardSiswa"));
        header.add(btnBack);

        JLabel headerTitle = new JLabel("Form Laporan Barang Rusak");
        headerTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        headerTitle.setForeground(Color.WHITE);
        header.add(headerTitle);

        formPanel.add(header, BorderLayout.NORTH);

        // Form content
        JPanel content = new JPanel(new GridBagLayout());
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                        BorderFactory.createEmptyBorder(30, 30, 30, 30))));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;

        JLabel title = new JLabel("Buat Laporan Baru");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(PRIMARY_COLOR);
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        content.add(title, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        content.add(createLabel("Nama Pelapor"), gbc);

        JTextField fieldNama = createStyledTextField();
        fieldNama.setText(currentUser.nama);
        fieldNama.setEditable(false);
        gbc.gridx = 1;
        content.add(fieldNama, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        content.add(createLabel("Jenis Barang"), gbc);

        String[] jenisBarang = { "Kursi", "Meja", "Komputer", "Proyektor", "AC", "Kipas Angin",
                "Pintu", "Jendela", "Papan Tulis", "Lampu", "Lainnya" };
        JComboBox<String> comboJenis = new JComboBox<>(jenisBarang);
        styleComboBox(comboJenis);
        gbc.gridx = 1;
        content.add(comboJenis, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        content.add(createLabel("Lokasi"), gbc);

        JTextField fieldLokasi = createStyledTextField();
        fieldLokasi.setToolTipText("Contoh: Ruang Kelas X-1, Lab Komputer");
        gbc.gridx = 1;
        content.add(fieldLokasi, gbc);

        gbc.gridx = 0;
        gbc.gridy = 4;
        content.add(createLabel("Deskripsi Kerusakan"), gbc);

        JTextArea areaDeskripsi = new JTextArea(5, 25);
        areaDeskripsi.setLineWrap(true);
        areaDeskripsi.setWrapStyleWord(true);
        areaDeskripsi.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        areaDeskripsi.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(209, 213, 219), 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        JScrollPane scrollDeskripsi = new JScrollPane(areaDeskripsi);
        gbc.gridx = 1;
        content.add(scrollDeskripsi, gbc);

        // Button panel
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnPanel.setBackground(Color.WHITE);

        JButton btnBatal = createDangerButton("Batal");
        btnBatal.addActionListener(e -> cardLayout.show(mainPanel, "dashboardSiswa"));

        JButton btnSimpan = createSuccessButton("Simpan Laporan");
        btnSimpan.addActionListener(e -> {
            String lokasi = fieldLokasi.getText().trim();
            String deskripsi = areaDeskripsi.getText().trim();
            String jenis = comboJenis.getSelectedItem().toString();

            if (lokasi.isEmpty() || deskripsi.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Lokasi dan deskripsi wajib diisi!",
                        "Peringatan",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                Connection conn = Config.configDB();
                String sql = "INSERT INTO laporan_barang (id_siswa, nama_barang, lokasi, deskripsi, status) VALUES (?, ?, ?, ?, 'PENDING')";
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setInt(1, currentUser.id);
                ps.setString(2, jenis);
                ps.setString(3, lokasi);
                ps.setString(4, deskripsi);
                ps.executeUpdate();

                ResultSet rs = ps.getGeneratedKeys();
                String idMsg = "";
                if (rs.next()) {
                    idMsg = "LPR" + String.format("%03d", rs.getInt(1));
                }

                JOptionPane.showMessageDialog(this,
                        "Laporan berhasil disimpan!\n\n" +
                                "ID Laporan: " + idMsg + "\n" +
                                "Status: PENDING (Menunggu validasi admin)",
                        "Berhasil",
                        JOptionPane.INFORMATION_MESSAGE);

                loadDataFromDB();
                loadDashboard();
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Gagal menyimpan laporan: " + ex.getMessage());
            }
        });

        btnPanel.add(btnBatal);
        btnPanel.add(btnSimpan);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 10, 10, 10);
        content.add(btnPanel, gbc);

        formPanel.add(content, BorderLayout.CENTER);
        mainPanel.add(formPanel, "formLaporan");
    }

    // ==================== DASHBOARD ADMIN ====================
    private void tampilkanDashboardAdmin() {
        JPanel dashboard = new JPanel(new BorderLayout());
        dashboard.setBackground(BACKGROUND_COLOR);

        // Header
        JPanel header = createHeader("Dashboard Admin");
        dashboard.add(header, BorderLayout.NORTH);

        // Content
        JPanel content = new JPanel(new BorderLayout(20, 20));
        content.setBackground(BACKGROUND_COLOR);
        content.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Stats cards
        JPanel statsPanel = new JPanel(new GridLayout(1, 4, 15, 0));
        statsPanel.setBackground(BACKGROUND_COLOR);

        long pending = DATABASE_LAPORAN.stream().filter(l -> l.status.equals("PENDING")).count();
        long proses = DATABASE_LAPORAN.stream().filter(l -> l.status.equals("DIPROSES") || l.status.equals("DITERIMA"))
                .count();
        long selesai = DATABASE_LAPORAN.stream().filter(l -> l.status.equals("SELESAI")).count();

        statsPanel
                .add(createStatCard("Total Laporan", String.valueOf(DATABASE_LAPORAN.size()), new Color(59, 130, 246)));
        statsPanel.add(createStatCard("Pending", String.valueOf(pending), new Color(239, 68, 68)));
        statsPanel.add(createStatCard("Proses", String.valueOf(proses), new Color(234, 179, 8)));
        statsPanel.add(createStatCard("Selesai", String.valueOf(selesai), new Color(34, 197, 94)));

        content.add(statsPanel, BorderLayout.NORTH);

        // Tabs
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 13));

        tabbedPane.addTab("📋 Validasi Laporan", createPanelValidasiLaporan());
        tabbedPane.addTab("👨‍🔧 Kelola Teknisi", createPanelKelolaTeknisi());
        tabbedPane.addTab("📊 Laporan & Statistik", createPanelLaporanAdmin());

        content.add(tabbedPane, BorderLayout.CENTER);

        dashboard.add(content, BorderLayout.CENTER);
        mainPanel.add(dashboard, "dashboardAdmin");
    }

    private JPanel createPanelValidasiLaporan() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Button panel
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnPanel.setBackground(BACKGROUND_COLOR);

        JButton btnRefresh = createSecondaryButton("🔄 Refresh");
        btnRefresh.addActionListener(e -> loadDashboard());
        btnPanel.add(btnRefresh);

        panel.add(btnPanel, BorderLayout.NORTH);

        // Table
        String[] columns = { "ID", "Tanggal", "Pelapor", "Jenis", "Lokasi", "Status", "Aksi" };
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 6;
            }
        };

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        for (Laporan lap : DATABASE_LAPORAN) {
            model.addRow(new Object[] {
                    lap.id,
                    sdf.format(lap.tanggal),
                    lap.namaSiswa,
                    lap.jenisBarang,
                    lap.lokasi,
                    lap.status,
                    "Aksi"
            });
        }

        JTable table = new JTable(model);
        styleTable(table);

        // Button column
        table.getColumn("Aksi").setCellRenderer(new ButtonRenderer());
        table.getColumn("Aksi").setCellEditor(new ButtonEditor(new JCheckBox(), table, this));

        JScrollPane scrollPane = new JScrollPane(table);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createPanelKelolaTeknisi() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel title = new JLabel("Daftar Teknisi");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        panel.add(title, BorderLayout.NORTH);

        // Table teknisi
        String[] columns = { "ID", "Nama", "Spesialisasi", "Jumlah Perbaikan" };
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Teknisi tek : DATABASE_TEKNISI.values()) {
            model.addRow(new Object[] {
                    tek.id,
                    tek.nama,
                    tek.spesialisasi,
                    tek.jumlahPerbaikan
            });
        }

        JTable table = new JTable(model);
        styleTable(table);

        JScrollPane scrollPane = new JScrollPane(table);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createPanelLaporanAdmin() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Control panel
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controlPanel.setBackground(BACKGROUND_COLOR);

        JLabel labelPeriode = new JLabel("Periode:");
        labelPeriode.setFont(new Font("Segoe UI", Font.BOLD, 13));
        controlPanel.add(labelPeriode);

        String[] periodeList = { "Hari Ini", "Minggu Ini", "Bulan Ini", "Tahun Ini", "Semua" };
        JComboBox<String> comboPeriode = new JComboBox<>(periodeList);
        styleComboBox(comboPeriode);
        controlPanel.add(comboPeriode);

        JButton btnDownload = createPrimaryButton("📥 Download Laporan");
        btnDownload.addActionListener(e -> {
            JOptionPane.showMessageDialog(this,
                    "Laporan periode: " + comboPeriode.getSelectedItem() + "\n" +
                            "File akan diunduh dalam format Excel/PDF",
                    "Download Laporan",
                    JOptionPane.INFORMATION_MESSAGE);
        });
        controlPanel.add(btnDownload);

        panel.add(controlPanel, BorderLayout.NORTH);

        // Stats content
        JPanel statsContent = new JPanel(new GridBagLayout());
        statsContent.setBackground(Color.WHITE);
        statsContent.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        // Teknisi paling produktif
        gbc.gridx = 0;
        gbc.gridy = 0;
        JLabel titleProduktif = new JLabel("🏆 Teknisi Paling Produktif");
        titleProduktif.setFont(new Font("Segoe UI", Font.BOLD, 16));
        statsContent.add(titleProduktif, gbc);

        Teknisi topTeknisi = DATABASE_TEKNISI.values().stream()
                .max(Comparator.comparingInt(t -> t.jumlahPerbaikan))
                .orElse(null);

        gbc.gridy = 1;
        if (topTeknisi != null) {
            JLabel infoTop = new JLabel(String.format(
                    "<html><b>%s</b><br>Spesialisasi: %s<br>Total Perbaikan: %d</html>",
                    topTeknisi.nama, topTeknisi.spesialisasi, topTeknisi.jumlahPerbaikan));
            infoTop.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            statsContent.add(infoTop, gbc);
        }

        // Rekap status
        gbc.gridy = 2;
        gbc.insets = new Insets(30, 10, 10, 10);
        JLabel titleRekap = new JLabel("📈 Rekap Status Perbaikan");
        titleRekap.setFont(new Font("Segoe UI", Font.BOLD, 16));
        statsContent.add(titleRekap, gbc);

        Map<String, Long> statusCount = new HashMap<>();
        for (Laporan lap : DATABASE_LAPORAN) {
            statusCount.put(lap.status, statusCount.getOrDefault(lap.status, 0L) + 1);
        }

        gbc.gridy = 3;
        gbc.insets = new Insets(10, 10, 10, 10);
        StringBuilder rekapText = new StringBuilder("<html>");
        for (Map.Entry<String, Long> entry : statusCount.entrySet()) {
            rekapText.append(String.format("<b>%s:</b> %d laporan<br>", entry.getKey(), entry.getValue()));
        }
        rekapText.append("</html>");

        JLabel rekapLabel = new JLabel(rekapText.toString());
        rekapLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        statsContent.add(rekapLabel, gbc);

        panel.add(statsContent, BorderLayout.CENTER);

        return panel;
    }

    // ==================== DASHBOARD TEKNISI ====================
    private void tampilkanDashboardTeknisi() {
        JPanel dashboard = new JPanel(new BorderLayout());
        dashboard.setBackground(BACKGROUND_COLOR);

        // Header
        JPanel header = createHeader("Dashboard Teknisi");
        dashboard.add(header, BorderLayout.NORTH);

        // Content
        JPanel content = new JPanel(new BorderLayout(20, 20));
        content.setBackground(BACKGROUND_COLOR);
        content.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Button panel
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnPanel.setBackground(BACKGROUND_COLOR);

        JButton btnRefresh = createSecondaryButton("🔄 Refresh");
        btnRefresh.addActionListener(e -> loadDashboard());
        btnPanel.add(btnRefresh);

        content.add(btnPanel, BorderLayout.NORTH);

        // Table
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(Color.WHITE);
        tablePanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)));

        JLabel title = new JLabel("🔧 Daftar Tugas Perbaikan");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 15, 0));
        tablePanel.add(title, BorderLayout.NORTH);

        String[] columns = { "ID", "Tanggal", "Jenis", "Lokasi", "Status", "Aksi" };
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 5;
            }
        };

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        for (Laporan lap : DATABASE_LAPORAN) {
            if (lap.status.equals("DISETUJUI") || lap.status.equals("DITERIMA") ||
                    lap.status.equals("DIPROSES") || lap.status.equals("SELESAI")) {
                if (lap.teknisiId == null || lap.teknisiId.equals(currentUser.username)) {
                    model.addRow(new Object[] {
                            lap.id,
                            sdf.format(lap.tanggal),
                            lap.jenisBarang,
                            lap.lokasi,
                            lap.status,
                            "Aksi"
                    });
                }
            }
        }

        JTable table = new JTable(model);
        styleTable(table);

        table.getColumn("Aksi").setCellRenderer(new ButtonRenderer());
        table.getColumn("Aksi").setCellEditor(new TeknisiButtonEditor(new JCheckBox(), table, this));

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        content.add(tablePanel, BorderLayout.CENTER);

        dashboard.add(content, BorderLayout.CENTER);
        mainPanel.add(dashboard, "dashboardTeknisi");
    }

    // ==================== HELPER METHODS ====================
    private JPanel createHeader(String titleText) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY_COLOR);
        header.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel title = new JLabel(titleText);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(Color.WHITE);

        JLabel userLabel = new JLabel("👤 " + currentUser.nama + " (" + currentUser.role + ")");
        userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        userLabel.setForeground(Color.WHITE);

        JButton btnLogout = new JButton("Keluar");
        btnLogout.setForeground(Color.WHITE);
        btnLogout.setBackground(DANGER_COLOR);
        btnLogout.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnLogout.setBorderPainted(false);
        btnLogout.setFocusPainted(false);
        btnLogout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnLogout.addActionListener(e -> {
            currentUser = null;
            cardLayout.show(mainPanel, "login");
        });

        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        leftPanel.setOpaque(false);
        leftPanel.add(title);
        leftPanel.add(userLabel);

        header.add(leftPanel, BorderLayout.WEST);
        header.add(btnLogout, BorderLayout.EAST);

        return header;
    }

    private JPanel createStatCard(String label, String value, Color color) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(229, 231, 235), 1),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));

        JLabel valueLabel = new JLabel(value, JLabel.CENTER);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        valueLabel.setForeground(color);

        JLabel labelLabel = new JLabel(label, JLabel.CENTER);
        labelLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        labelLabel.setForeground(new Color(107, 114, 128));

        card.add(valueLabel, BorderLayout.CENTER);
        card.add(labelLabel, BorderLayout.SOUTH);

        return card;
    }

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        label.setForeground(new Color(55, 65, 81));
        return label;
    }

    private JTextField createStyledTextField() {
        JTextField field = new JTextField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(209, 213, 219), 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        return field;
    }

    private JPasswordField createStyledPasswordField() {
        JPasswordField field = new JPasswordField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(209, 213, 219), 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        return field;
    }

    private void styleComboBox(JComboBox<?> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setBackground(Color.WHITE);
        combo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(209, 213, 219), 1),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)));
    }

    private void styleTable(JTable table) {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setRowHeight(35);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(Color.BLACK);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(249, 250, 251));
        table.getTableHeader().setForeground(new Color(55, 65, 81));
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(229, 231, 235)));
    }

    private JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(PRIMARY_COLOR);
        btn.setForeground(Color.WHITE);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(160, 38));
        return btn;
    }

    private JButton createSecondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(new Color(229, 231, 235));
        btn.setForeground(new Color(55, 65, 81));
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(120, 38));
        return btn;
    }

    private JButton createSuccessButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(SUCCESS_COLOR);
        btn.setForeground(Color.WHITE);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton createDangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(DANGER_COLOR);
        btn.setForeground(Color.WHITE);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ==================== BUTTON RENDERER & EDITOR ====================
    class ButtonRenderer extends JButton implements javax.swing.table.TableCellRenderer {
        public ButtonRenderer() {
            setOpaque(true);
        }

        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            setText("⚙️ Detail");
            setFont(new Font("Segoe UI", Font.BOLD, 11));
            setBackground(new Color(59, 130, 246));
            setForeground(Color.WHITE);
            setBorderPainted(false);
            setFocusPainted(false);
            return this;
        }
    }

    class ButtonEditor extends DefaultCellEditor {
        private JButton button;
        private String label;
        private boolean clicked;
        private JTable table;
        private JFrame parent;

        public ButtonEditor(JCheckBox checkBox, JTable table, JFrame parent) {
            super(checkBox);
            this.table = table;
            this.parent = parent;
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(e -> fireEditingStopped());
        }

        public Component getTableCellEditorComponent(JTable table, Object value,
                boolean isSelected, int row, int column) {
            label = "⚙️ Detail";
            button.setText(label);
            button.setFont(new Font("Segoe UI", Font.BOLD, 11));
            button.setBackground(new Color(59, 130, 246));
            button.setForeground(Color.WHITE);
            button.setBorderPainted(false);
            clicked = true;
            return button;
        }

        public Object getCellEditorValue() {
            if (clicked) {
                int row = table.getSelectedRow();
                String id = table.getValueAt(row, 0).toString();
                Laporan laporan = DATABASE_LAPORAN.stream()
                        .filter(l -> l.id.equals(id))
                        .findFirst()
                        .orElse(null);

                if (laporan != null) {
                    showAdminActionDialog(laporan);
                }
            }
            clicked = false;
            return label;
        }

        public boolean stopCellEditing() {
            clicked = false;
            return super.stopCellEditing();
        }
    }

    class TeknisiButtonEditor extends DefaultCellEditor {
        private JButton button;
        private String label;
        private boolean clicked;
        private JTable table;
        private JFrame parent;

        public TeknisiButtonEditor(JCheckBox checkBox, JTable table, JFrame parent) {
            super(checkBox);
            this.table = table;
            this.parent = parent;
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(e -> fireEditingStopped());
        }

        public Component getTableCellEditorComponent(JTable table, Object value,
                boolean isSelected, int row, int column) {
            label = "⚙️ Detail";
            button.setText(label);
            button.setFont(new Font("Segoe UI", Font.BOLD, 11));
            button.setBackground(new Color(59, 130, 246));
            button.setForeground(Color.WHITE);
            button.setBorderPainted(false);
            clicked = true;
            return button;
        }

        public Object getCellEditorValue() {
            if (clicked) {
                int row = table.getSelectedRow();
                String id = table.getValueAt(row, 0).toString();
                Laporan laporan = DATABASE_LAPORAN.stream()
                        .filter(l -> l.id.equals(id))
                        .findFirst()
                        .orElse(null);

                if (laporan != null) {
                    showTeknisiActionDialog(laporan);
                }
            }
            clicked = false;
            return label;
        }

        public boolean stopCellEditing() {
            clicked = false;
            return super.stopCellEditing();
        }
    }

    private void showAdminActionDialog(Laporan laporan) {
        JDialog dialog = new JDialog(this, "Detail Laporan - " + laporan.id, true);
        dialog.setSize(500, 450);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setBackground(Color.WHITE);

        // Info panel
        JPanel infoPanel = new JPanel(new GridLayout(6, 1, 5, 5));
        infoPanel.setBackground(Color.WHITE);
        infoPanel.setBorder(BorderFactory.createTitledBorder("Informasi Laporan"));

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        infoPanel.add(new JLabel("ID: " + laporan.id));
        infoPanel.add(new JLabel("Tanggal: " + sdf.format(laporan.tanggal)));
        infoPanel.add(new JLabel("Pelapor: " + laporan.namaSiswa));
        infoPanel.add(new JLabel("Jenis Barang: " + laporan.jenisBarang));
        infoPanel.add(new JLabel("Lokasi: " + laporan.lokasi));
        infoPanel.add(new JLabel("Deskripsi: " + laporan.deskripsi));

        panel.add(infoPanel, BorderLayout.NORTH);

        // Action panel
        JPanel actionPanel = new JPanel(new GridBagLayout());
        actionPanel.setBackground(Color.WHITE);
        actionPanel.setBorder(BorderFactory.createTitledBorder("Aksi"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;

        JLabel statusLabel = new JLabel("Status saat ini: " + laporan.status);
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        gbc.gridy = 0;
        actionPanel.add(statusLabel, gbc);

        if (laporan.status.equals("PENDING")) {
            JButton btnSetuju = createSuccessButton("✓ Setujui");
            btnSetuju.addActionListener(e -> {
                try {
                    Connection conn = Config.configDB();
                    String sql = "UPDATE laporan_barang SET status = 'DISETUJUI' WHERE id = ?";
                    PreparedStatement ps = conn.prepareStatement(sql);
                    ps.setInt(1, Integer.parseInt(laporan.id.replace("LPR", "")));
                    ps.executeUpdate();

                    laporan.status = "DISETUJUI";
                    JOptionPane.showMessageDialog(dialog, "Laporan disetujui!");
                    dialog.dispose();
                    loadDataFromDB(); // Refresh data dari DB
                    loadDashboard();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            });
            gbc.gridy = 1;
            actionPanel.add(btnSetuju, gbc);

            JButton btnTolak = createDangerButton("✗ Tolak");
            btnTolak.addActionListener(e -> {
                try {
                    Connection conn = Config.configDB();
                    String sql = "UPDATE laporan_barang SET status = 'DITOLAK' WHERE id = ?";
                    PreparedStatement ps = conn.prepareStatement(sql);
                    ps.setInt(1, Integer.parseInt(laporan.id.replace("LPR", "")));
                    ps.executeUpdate();

                    laporan.status = "DITOLAK";
                    JOptionPane.showMessageDialog(dialog, "Laporan ditolak!");
                    dialog.dispose();
                    loadDataFromDB();
                    loadDashboard();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            });
            gbc.gridy = 2;
            actionPanel.add(btnTolak, gbc);
        } else if (laporan.status.equals("DISETUJUI")) {
            JLabel labelTeknisi = new JLabel("Assign ke Teknisi:");
            gbc.gridy = 1;
            actionPanel.add(labelTeknisi, gbc);

            String[] teknisiList = DATABASE_TEKNISI.values().stream()
                    .map(t -> t.id + " - " + t.nama)
                    .toArray(String[]::new);
            JComboBox<String> comboTeknisi = new JComboBox<>(teknisiList);
            styleComboBox(comboTeknisi);
            gbc.gridy = 2;
            actionPanel.add(comboTeknisi, gbc);

            JButton btnAssign = createPrimaryButton("Assign");
            btnAssign.addActionListener(e -> {
                try {
                    String selected = comboTeknisi.getSelectedItem().toString();
                    String teknisiIdStr = selected.split(" - ")[0];
                    int teknisiId = Integer.parseInt(teknisiIdStr);

                    Connection conn = Config.configDB();
                    String sql = "UPDATE laporan_barang SET id_teknisi = ?, status = 'DIPROSES' WHERE id = ?";
                    PreparedStatement ps = conn.prepareStatement(sql);
                    ps.setInt(1, teknisiId);
                    ps.setInt(2, Integer.parseInt(laporan.id.replace("LPR", "")));
                    ps.executeUpdate();

                    laporan.teknisiId = String.valueOf(teknisiId);
                    laporan.status = "DIPROSES";
                    JOptionPane.showMessageDialog(dialog, "Berhasil assign ke teknisi!");
                    dialog.dispose();
                    loadDataFromDB();
                    loadDashboard();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            });
            gbc.gridy = 3;
            actionPanel.add(btnAssign, gbc);
        }

        panel.add(actionPanel, BorderLayout.CENTER);

        JButton btnTutup = createSecondaryButton("Tutup");
        btnTutup.addActionListener(e -> dialog.dispose());
        panel.add(btnTutup, BorderLayout.SOUTH);

        dialog.add(panel);
        dialog.setVisible(true);
    }

    private void showTeknisiActionDialog(Laporan laporan) {
        JDialog dialog = new JDialog(this, "Perbaikan - " + laporan.id, true);
        dialog.setSize(500, 500);
        dialog.setLocationRelativeTo(this);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setBackground(Color.WHITE);

        // Info panel
        JPanel infoPanel = new JPanel(new GridLayout(5, 1, 5, 5));
        infoPanel.setBackground(Color.WHITE);
        infoPanel.setBorder(BorderFactory.createTitledBorder("Informasi Tugas"));

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        infoPanel.add(new JLabel("ID: " + laporan.id));
        infoPanel.add(new JLabel("Jenis Barang: " + laporan.jenisBarang));
        infoPanel.add(new JLabel("Lokasi: " + laporan.lokasi));
        infoPanel.add(new JLabel("Deskripsi: " + laporan.deskripsi));
        infoPanel.add(new JLabel("Status: " + laporan.status));

        panel.add(infoPanel, BorderLayout.NORTH);

        // Action panel
        JPanel actionPanel = new JPanel(new GridBagLayout());
        actionPanel.setBackground(Color.WHITE);
        actionPanel.setBorder(BorderFactory.createTitledBorder("Update Status"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;

        if (laporan.status.equals("DISETUJUI")) {
            JButton btnTerima = createSuccessButton("Terima & Mulai Proses");
            btnTerima.addActionListener(e -> {
                try {
                    Connection conn = Config.configDB();
                    // Ambil id dari tabel users berdasarkan username saat ini
                    String sqlUser = "SELECT id FROM users WHERE username = ?";
                    PreparedStatement psUser = conn.prepareStatement(sqlUser);
                    psUser.setString(1, currentUser.username);
                    ResultSet rsUser = psUser.executeQuery();

                    if (rsUser.next()) {
                        int idTeknisi = rsUser.getInt("id");
                        String sql = "UPDATE laporan_barang SET id_teknisi = ?, status = 'DIPROSES' WHERE id = ?";
                        PreparedStatement ps = conn.prepareStatement(sql);
                        ps.setInt(1, idTeknisi);
                        ps.setInt(2, Integer.parseInt(laporan.id.replace("LPR", "")));
                        ps.executeUpdate();

                        laporan.teknisiId = String.valueOf(idTeknisi);
                        laporan.status = "DIPROSES";
                        JOptionPane.showMessageDialog(dialog, "Tugas diterima dan status diubah ke DIPROSES!");
                        dialog.dispose();
                        loadDataFromDB();
                        loadDashboard();
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
                }
            });
            gbc.gridy = 0;
            actionPanel.add(btnTerima, gbc);
        } else if (laporan.status.equals("DIPROSES")) {
            JLabel labelCatatan = new JLabel("Catatan Perbaikan:");
            gbc.gridy = 0;
            actionPanel.add(labelCatatan, gbc);

            JTextArea areaCatatan = new JTextArea(4, 30);
            areaCatatan.setLineWrap(true);
            areaCatatan.setWrapStyleWord(true);
            areaCatatan.setText(laporan.catatanPerbaikan);
            areaCatatan.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(209, 213, 219), 1),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));
            JScrollPane scroll = new JScrollPane(areaCatatan);
            gbc.gridy = 1;
            actionPanel.add(scroll, gbc);

            JButton btnSelesai = createSuccessButton("✓ Tandai Selesai");
            btnSelesai.addActionListener(e -> {
                try {
                    String catatan = areaCatatan.getText();
                    Connection conn = Config.configDB();
                    String sql = "UPDATE laporan_barang SET status = 'SELESAI', catatan_teknisi = ? WHERE id = ?";
                    PreparedStatement ps = conn.prepareStatement(sql);
                    ps.setString(1, catatan);
                    ps.setInt(2, Integer.parseInt(laporan.id.replace("LPR", "")));
                    ps.executeUpdate();

                    laporan.catatanPerbaikan = catatan;
                    laporan.status = "SELESAI";

                    // Update jumlah perbaikan teknisi di memory
                    Teknisi teknisi = DATABASE_TEKNISI.get(laporan.teknisiId);
                    if (teknisi != null) {
                        teknisi.jumlahPerbaikan++;
                    }

                    JOptionPane.showMessageDialog(dialog, "Perbaikan selesai!");
                    dialog.dispose();
                    loadDataFromDB();
                    loadDashboard();
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
                }
            });
            gbc.gridy = 2;
            actionPanel.add(btnSelesai, gbc);
        } else if (laporan.status.equals("SELESAI")) {
            JLabel selesaiLabel = new JLabel("✓ Perbaikan telah selesai");
            selesaiLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
            selesaiLabel.setForeground(SUCCESS_COLOR);
            gbc.gridy = 0;
            actionPanel.add(selesaiLabel, gbc);

            if (!laporan.catatanPerbaikan.isEmpty()) {
                JLabel labelCatatan = new JLabel("Catatan:");
                gbc.gridy = 1;
                actionPanel.add(labelCatatan, gbc);

                JTextArea areaCatatan = new JTextArea(laporan.catatanPerbaikan);
                areaCatatan.setEditable(false);
                areaCatatan.setLineWrap(true);
                areaCatatan.setWrapStyleWord(true);
                areaCatatan.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(209, 213, 219), 1),
                        BorderFactory.createEmptyBorder(8, 10, 8, 10)));
                JScrollPane scroll = new JScrollPane(areaCatatan);
                gbc.gridy = 2;
                actionPanel.add(scroll, gbc);
            }
        }

        panel.add(actionPanel, BorderLayout.CENTER);

        JButton btnTutup = createSecondaryButton("Tutup");
        btnTutup.addActionListener(e -> dialog.dispose());
        panel.add(btnTutup, BorderLayout.SOUTH);

        dialog.add(panel);
        dialog.setVisible(true);
    }

    // ==================== MAIN ====================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new AplikasiPelaporanBarangRusak();
        });
    }
}