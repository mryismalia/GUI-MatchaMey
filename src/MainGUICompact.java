import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;

public class MainGUICompact extends JFrame {

    private static final String DB_URL = "jdbc:postgresql://localhost:5432/matcha_mey";
    private static final String DB_USER = "postgres";
    private static final String DB_PASS = "*******";

    private JComboBox<String> menuCombo;
    private JTextField jumlahField, bayarField;
    private JTextArea outputArea, riwayatArea;

    private ArrayList<String> daftarMenu = new ArrayList<>();
    private ArrayList<Integer> daftarHarga = new ArrayList<>();
    private ArrayList<String> riwayatPesanan = new ArrayList<>();

    public MainGUICompact() {
        setTitle("Matcha Mey GUI");
        setSize(520, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(5,5));
        mainPanel.setBackground(new Color(255,228,236));
        setContentPane(mainPanel);

        // ===== PANEL INPUT =====
        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new BoxLayout(inputPanel, BoxLayout.Y_AXIS));
        inputPanel.setBackground(new Color(255,228,236));
        mainPanel.add(inputPanel, BorderLayout.NORTH);

        menuCombo = new JComboBox<>();
        jumlahField = new JTextField("1");
        bayarField = new JTextField();

        JPanel form = new JPanel(new GridLayout(3,2,10,10));
        form.setBorder(BorderFactory.createEmptyBorder(10,20,10,20));
        form.setBackground(new Color(255,228,236));
        form.add(new JLabel("Pilih Menu"));
        form.add(menuCombo);
        form.add(new JLabel("Jumlah"));
        form.add(jumlahField);
        form.add(new JLabel("Uang Bayar"));
        form.add(bayarField);

        inputPanel.add(form);

        // ===== TOMBOL TRANSAKSI =====
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        actionPanel.setBackground(new Color(255,228,236));

        JButton prosesBtn = new JButton("Proses Pesanan");
        prosesBtn.setPreferredSize(new Dimension(180,35));
        prosesBtn.setBackground(new Color(255,143,177));
        prosesBtn.setForeground(Color.WHITE);
        prosesBtn.addActionListener(e -> prosesPesanan());
        actionPanel.add(prosesBtn);
        inputPanel.add(Box.createVerticalStrut(10));
        inputPanel.add(actionPanel);

        // ===== TOMBOL DATA =====
        JPanel dataPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        dataPanel.setBackground(new Color(255,228,236));

        JButton reviewBtn = new JButton("Review Data");
        reviewBtn.setPreferredSize(new Dimension(150,30));
        reviewBtn.addActionListener(e -> loadRiwayatDariDatabase());

        JButton deleteBtn = new JButton("Hapus Pesanan");
        deleteBtn.setPreferredSize(new Dimension(150,30));
        deleteBtn.setBackground(new Color(220,100,100));
        deleteBtn.setForeground(Color.WHITE);
        deleteBtn.addActionListener(e -> hapusPesananById());

        dataPanel.add(reviewBtn);
        dataPanel.add(deleteBtn);
        inputPanel.add(Box.createVerticalStrut(5));
        inputPanel.add(dataPanel);

        // ===== PANEL OUTPUT =====
        JPanel outputPanel = new JPanel(new GridLayout(2,1,5,5));
        outputPanel.setBackground(new Color(255,228,236));
        mainPanel.add(outputPanel, BorderLayout.CENTER);

        outputArea = new JTextArea();
        outputArea.setBorder(BorderFactory.createTitledBorder("Struk"));
        outputArea.setEditable(false);

        riwayatArea = new JTextArea();
        riwayatArea.setBorder(BorderFactory.createTitledBorder("Riwayat Pesanan"));
        riwayatArea.setEditable(false);

        outputPanel.add(new JScrollPane(outputArea));
        outputPanel.add(new JScrollPane(riwayatArea));

        // ===== LOAD DATA AWAL =====
        loadMenuDariDB();
        loadRiwayatDariDatabase();
    }

    // ===== DATABASE =====
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    // ===== LOAD MENU =====
    private void loadMenuDariDB() {
        try {
            String sql = "SELECT nama_menu, harga FROM menu ORDER BY id_menu";
            try (Connection c = getConnection();
                 Statement s = c.createStatement();
                 ResultSet r = s.executeQuery(sql)) {

                daftarMenu.clear();
                daftarHarga.clear();
                menuCombo.removeAllItems();

                while (r.next()) {
                    daftarMenu.add(r.getString("nama_menu"));
                    daftarHarga.add(r.getInt("harga"));
                    menuCombo.addItem(r.getString("nama_menu"));
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal load menu");
        }
    }

    // ===== PROSES PESANAN =====
    private void prosesPesanan() {
        try {
            int index = menuCombo.getSelectedIndex();
            String menu = daftarMenu.get(index);
            int harga = daftarHarga.get(index);
            int jumlah = Integer.parseInt(jumlahField.getText());
            int bayar = Integer.parseInt(bayarField.getText());

            int subtotal = harga * jumlah;
            int diskon = (subtotal >= 100000) ? subtotal * 20 / 100 :
                         (subtotal >= 50000) ? subtotal * 10 / 100 : 0;
            int total = subtotal - diskon;

            if (bayar < total) {
                outputArea.setText("Uang tidak cukup!");
                return;
            }

            int kembalian = bayar - total;

            outputArea.setText(
                "===== STRUK =====\n" +
                menu + " x" + jumlah + "\n" +
                "Subtotal : Rp " + subtotal + "\n" +
                "Diskon   : Rp " + diskon + "\n" +
                "Total    : Rp " + total + "\n" +
                "Bayar    : Rp " + bayar + "\n" +
                "Kembali  : Rp " + kembalian
            );

            String sql = """
                INSERT INTO pesanan
                (nama_menu, jumlah, subtotal, diskon, total, bayar, kembalian)
                VALUES (?,?,?,?,?,?,?)
            """;

            try (Connection c = getConnection();
                 PreparedStatement p = c.prepareStatement(sql)) {

                p.setString(1, menu);
                p.setInt(2, jumlah);
                p.setInt(3, subtotal);
                p.setInt(4, diskon);
                p.setInt(5, total);
                p.setInt(6, bayar);
                p.setInt(7, kembalian);
                p.executeUpdate();
            }

            loadRiwayatDariDatabase();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Input tidak valid");
        }
    }

    // ===== REVIEW DATA =====
    private void loadRiwayatDariDatabase() {
        try {
            String sql = "SELECT id_pesanan, nama_menu, jumlah, total FROM pesanan ORDER BY tanggal";
            try (Connection c = getConnection();
                 Statement s = c.createStatement();
                 ResultSet r = s.executeQuery(sql)) {

                riwayatPesanan.clear();
                while (r.next()) {
                    riwayatPesanan.add(
                        r.getInt("id_pesanan") + " | " +
                        r.getString("nama_menu") +
                        " x" + r.getInt("jumlah") +
                        " (Rp " + r.getInt("total") + ")"
                    );
                }
                tampilkanRiwayat();
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal review data");
        }
    }

    // ===== DELETE PESANAN =====
    private void hapusPesananById() {
        try {
            String idStr = JOptionPane.showInputDialog(this, "Masukkan ID Pesanan:");
            int id = Integer.parseInt(idStr);

            String sql = "DELETE FROM pesanan WHERE id_pesanan = ?";
            try (Connection c = getConnection();
                 PreparedStatement p = c.prepareStatement(sql)) {

                p.setInt(1, id);
                p.executeUpdate();
            }

            loadRiwayatDariDatabase();
            JOptionPane.showMessageDialog(this, "Pesanan dihapus");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal hapus pesanan");
        }
    }

    private void tampilkanRiwayat() {
        StringBuilder sb = new StringBuilder();
        for (String r : riwayatPesanan) sb.append(r).append("\n");
        riwayatArea.setText(sb.toString());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainGUICompact().setVisible(true));
    }
}
