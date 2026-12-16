import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * DashboardPanel.java
 * Halaman utama WarungPintar dengan Sidebar Hijau Tua di kiri dan 4 modul utama:
 * 1. Kasir (Point of Sale)
 * 2. Riwayat Transaksi
 * 3. Manajemen Stok (Tambah/Edit Produk + Upload Foto, Restock, Log)
 * 4. Laporan Keuangan (Laba Kotor, Laba Bersih, Grafik Graphics2D, Metode Bayar)
 */
public class DashboardPanel extends JPanel {

    public interface LogoutListener {
        void onLogout();
    }

    private final DatabaseManager db;
    private final Models.User currentUser;
    private final LogoutListener logoutListener;

    private final CardLayout contentCards = new CardLayout();
    private final JPanel contentArea = new JPanel(contentCards);

    private UITheme.PillButton navKasir, navRiwayat, navStok, navLaporan;

    // =================== STATE MODUL KASIR ===================
    private final List<Models.CartItem> cart = new ArrayList<>();
    private String selectedCategory = "Semua";
    private JTextField txtSearchKasir;
    private JPanel productGridPanel;
    private JPanel cartItemsPanel;
    private JCheckBox chkPpn;
    private JLabel lblSubtotalVal, lblPpnVal, lblTotalVal, lblKembalianVal;
    private String selectedPayment = "Cash";
    private UITheme.PillButton btnPayCash, btnPayQris, btnPayBank;
    private JPanel cashInputWrapper;
    private JTextField txtCashInput;

    // =================== STATE MODUL RIWAYAT ===================
    private String riwayatFilter = "Semua";
    private JTextField txtSearchRiwayat;
    private JLabel lblRiwayatCount, lblRiwayatOmzet;
    private JPanel riwayatListPanel;

    // =================== STATE MODUL STOK ===================
    private boolean showLogTab = false;
    private JPanel stokContentList;
    private JLabel lblLowStockAlert;

    // =================== STATE MODUL LAPORAN ===================
    private String reportPeriod = "Semua";
    private JLabel lblRepOmzet, lblRepLaba, lblRepTransaksi, lblRepAvg;
    private UITheme.SalesChartPanel salesChartPanel;
    private JPanel paymentBreakdownPanel;

    public DashboardPanel(DatabaseManager db, Models.User user, LogoutListener logoutListener) {
        this.db = db;
        this.currentUser = user;
        this.logoutListener = logoutListener;

        setLayout(new BorderLayout());
        setBackground(UITheme.BG_CREAM);

        add(buildSidebar(), BorderLayout.WEST);

        contentArea.setBackground(UITheme.BG_CREAM);
        contentArea.add(buildKasirView(), "KASIR");
        contentArea.add(buildRiwayatView(), "RIWAYAT");
        contentArea.add(buildStokView(), "STOK");
        contentArea.add(buildLaporanView(), "LAPORAN");

        add(contentArea, BorderLayout.CENTER);
        switchTab("KASIR");
    }

    // =========================================================================
    // SIDEBAR NAVIGASI KIRI (SESUAI REFERENSI GAMBAR 2-5)
    // =========================================================================
    private JPanel buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(UITheme.SIDEBAR_DARK);
        side.setPreferredSize(new Dimension(225, 720));
        side.setBorder(new EmptyBorder(20, 16, 20, 16));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        // Brand Header di Sidebar
        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel w1 = new JLabel("Warung");
        w1.setFont(new Font("SansSerif", Font.BOLD, 20));
        w1.setForeground(Color.WHITE);
        JLabel w2 = new JLabel("Pintar");
        w2.setFont(new Font("SansSerif", Font.BOLD, 20));
        w2.setForeground(UITheme.ACCENT_ORANGE);
        brandRow.add(w1);
        brandRow.add(w2);
        top.add(brandRow);
        top.add(Box.createVerticalStrut(10));

        // Badge @username & Status Sinkronisasi
        UITheme.PillButton userBadge = new UITheme.PillButton("@" + currentUser.username, Color.WHITE, UITheme.SIDEBAR_DARK, null, 16);
        userBadge.setFont(UITheme.FONT_SMALL);
        userBadge.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(userBadge);
        top.add(Box.createVerticalStrut(6));

        UITheme.PillButton syncBadge = new UITheme.PillButton("Tersinkron · Lokal Aktif", UITheme.SOFT_MINT, UITheme.PRIMARY_GREEN, null, 14);
        syncBadge.setFont(UITheme.FONT_SMALL);
        syncBadge.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(syncBadge);
        top.add(Box.createVerticalStrut(24));

        // Tombol Menu Navigasi
        navKasir = createNavButton("  Kasir");
        navRiwayat = createNavButton("  Riwayat");
        navStok = createNavButton("  Stok");
        navLaporan = createNavButton("  Laporan");

        navKasir.addActionListener(e -> switchTab("KASIR"));
        navRiwayat.addActionListener(e -> switchTab("RIWAYAT"));
        navStok.addActionListener(e -> switchTab("STOK"));
        navLaporan.addActionListener(e -> switchTab("LAPORAN"));

        top.add(navKasir);
        top.add(Box.createVerticalStrut(8));
        top.add(navRiwayat);
        top.add(Box.createVerticalStrut(8));
        top.add(navStok);
        top.add(Box.createVerticalStrut(8));
        top.add(navLaporan);

        side.add(top, BorderLayout.NORTH);

        // Tombol Keluar Akun di bagian bawah Sidebar
        UITheme.PillButton btnLogout = new UITheme.PillButton("Keluar Akun", new Color(14, 42, 28), Color.WHITE, new Color(40, 85, 60), 20);
        btnLogout.setPreferredSize(new Dimension(190, 40));
        btnLogout.addActionListener(e -> logoutListener.onLogout());
        side.add(btnLogout, BorderLayout.SOUTH);

        return side;
    }

    private UITheme.PillButton createNavButton(String text) {
        UITheme.PillButton btn = new UITheme.PillButton(text, UITheme.SIDEBAR_DARK, Color.WHITE, null, 20);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(195, 42));
        btn.setPreferredSize(new Dimension(195, 42));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        return btn;
    }

    private void switchTab(String name) {
        navKasir.setColors(UITheme.SIDEBAR_DARK, Color.WHITE, null);
        navRiwayat.setColors(UITheme.SIDEBAR_DARK, Color.WHITE, null);
        navStok.setColors(UITheme.SIDEBAR_DARK, Color.WHITE, null);
        navLaporan.setColors(UITheme.SIDEBAR_DARK, Color.WHITE, null);

        if (name.equals("KASIR")) {
            navKasir.setColors(UITheme.PRIMARY_GREEN, Color.WHITE, null);
            refreshProductGrid();
            refreshCartUI();
        } else if (name.equals("RIWAYAT")) {
            navRiwayat.setColors(UITheme.PRIMARY_GREEN, Color.WHITE, null);
            refreshRiwayatUI();
        } else if (name.equals("STOK")) {
            navStok.setColors(UITheme.PRIMARY_GREEN, Color.WHITE, null);
            refreshStokUI();
        } else if (name.equals("LAPORAN")) {
            navLaporan.setColors(UITheme.PRIMARY_GREEN, Color.WHITE, null);
            refreshLaporanUI();
        }
        contentCards.show(contentArea, name);
    }

    // =========================================================================
    // MODUL 1: KASIR (POINT OF SALE - SESUAI REFERENSI GAMBAR 2)
    // =========================================================================
    private JPanel buildKasirView() {
        JPanel root = new JPanel(new BorderLayout(16, 0));
        root.setBackground(UITheme.BG_CREAM);
        root.setBorder(new EmptyBorder(18, 18, 18, 18));

        // --- KOLOM TENGAH: PENCARIAN, KATEGORI, GRID PRODUK ---
        JPanel leftArea = new JPanel(new BorderLayout(0, 12));
        leftArea.setOpaque(false);

        JPanel topControls = new JPanel();
        topControls.setLayout(new BoxLayout(topControls, BoxLayout.Y_AXIS));
        topControls.setOpaque(false);

        // Search Bar
        txtSearchKasir = new JTextField();
        txtSearchKasir.setFont(UITheme.FONT_BODY);
        txtSearchKasir.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UITheme.BORDER_LIGHT, 1, true),
            new EmptyBorder(10, 14, 10, 14)
        ));
        txtSearchKasir.setToolTipText("Cari nama barang di warung...");
        txtSearchKasir.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshProductGrid(); }
            public void removeUpdate(DocumentEvent e) { refreshProductGrid(); }
            public void changedUpdate(DocumentEvent e) { refreshProductGrid(); }
        });

        JPanel searchWrap = new JPanel(new BorderLayout(8, 0));
        searchWrap.setOpaque(false);
        JLabel lblSearchHint = new JLabel("Cari Barang:");
        lblSearchHint.setFont(UITheme.FONT_BOLD);
        lblSearchHint.setForeground(UITheme.TEXT_DARK);
        searchWrap.add(lblSearchHint, BorderLayout.WEST);
        searchWrap.add(txtSearchKasir, BorderLayout.CENTER);
        topControls.add(searchWrap);
        topControls.add(Box.createVerticalStrut(10));

        // Filter Kategori Pills
        JPanel catBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        catBar.setOpaque(false);
        String[] categories = {"Semua", "Makanan", "Minuman", "Dapur", "Lainnya"};
        List<UITheme.PillButton> catButtons = new ArrayList<>();
        for (String cat : categories) {
            boolean active = cat.equals(selectedCategory);
            UITheme.PillButton btn = new UITheme.PillButton(
                cat,
                active ? UITheme.PRIMARY_GREEN : Color.WHITE,
                active ? Color.WHITE : UITheme.TEXT_DARK,
                active ? null : UITheme.BORDER_LIGHT,
                20
            );
            btn.addActionListener(e -> {
                selectedCategory = cat;
                for (UITheme.PillButton b : catButtons) {
                    boolean isSel = b.getText().equals(selectedCategory);
                    b.setColors(isSel ? UITheme.PRIMARY_GREEN : Color.WHITE,
                                isSel ? Color.WHITE : UITheme.TEXT_DARK,
                                isSel ? null : UITheme.BORDER_LIGHT);
                }
                refreshProductGrid();
            });
            catButtons.add(btn);
            catBar.add(btn);
        }
        topControls.add(catBar);
        leftArea.add(topControls, BorderLayout.NORTH);

        // Grid Produk
        productGridPanel = new JPanel(new GridLayout(0, 3, 12, 12));
        productGridPanel.setBackground(UITheme.BG_CREAM);

        JPanel gridHolder = new JPanel(new BorderLayout());
        gridHolder.setBackground(UITheme.BG_CREAM);
        gridHolder.add(productGridPanel, BorderLayout.NORTH);

        JScrollPane productScroll = new JScrollPane(gridHolder);
        productScroll.setBorder(null);
        productScroll.getViewport().setBackground(UITheme.BG_CREAM);
        productScroll.getVerticalScrollBar().setUnitIncrement(16);
        leftArea.add(productScroll, BorderLayout.CENTER);

        root.add(leftArea, BorderLayout.CENTER);

        // --- KOLOM KANAN: KERANJANG & PEMBAYARAN ---
        UITheme.RoundedPanel rightCard = new UITheme.RoundedPanel(22, Color.WHITE, UITheme.BORDER_LIGHT);
        rightCard.setLayout(new BorderLayout(0, 10));
        rightCard.setPreferredSize(new Dimension(340, 680));
        rightCard.setBorder(new EmptyBorder(18, 18, 18, 18));

        JLabel cartTitle = new JLabel("Keranjang & Pembayaran");
        cartTitle.setFont(UITheme.FONT_H2);
        cartTitle.setForeground(UITheme.TEXT_DARK);
        rightCard.add(cartTitle, BorderLayout.NORTH);

        cartItemsPanel = new JPanel();
        cartItemsPanel.setLayout(new BoxLayout(cartItemsPanel, BoxLayout.Y_AXIS));
        cartItemsPanel.setBackground(Color.WHITE);

        JScrollPane cartScroll = new JScrollPane(cartItemsPanel);
        cartScroll.setBorder(null);
        cartScroll.getViewport().setBackground(Color.WHITE);
        rightCard.add(cartScroll, BorderLayout.CENTER);

        // Bagian Bawah Keranjang (PPN, Total, Metode Bayar, Kembalian, Tombol Bayar)
        JPanel checkoutBox = new JPanel();
        checkoutBox.setLayout(new BoxLayout(checkoutBox, BoxLayout.Y_AXIS));
        checkoutBox.setOpaque(false);

        // Toggle PPN 11%
        chkPpn = new JCheckBox("Aktifkan PPN 11%");
        chkPpn.setFont(UITheme.FONT_BOLD);
        chkPpn.setForeground(UITheme.TEXT_DARK);
        chkPpn.setOpaque(false);
        chkPpn.setAlignmentX(Component.LEFT_ALIGNMENT);
        chkPpn.addActionListener(e -> recalculateTotals());
        checkoutBox.add(chkPpn);
        checkoutBox.add(Box.createVerticalStrut(6));

        lblSubtotalVal = addSummaryRow(checkoutBox, "Subtotal", "Rp0", UITheme.FONT_BODY, UITheme.TEXT_MUTED);
        lblPpnVal = addSummaryRow(checkoutBox, "PPN (11%)", "Rp0", UITheme.FONT_BODY, UITheme.TEXT_MUTED);
        checkoutBox.add(Box.createVerticalStrut(4));
        lblTotalVal = addSummaryRow(checkoutBox, "Total", "Rp0", new Font("SansSerif", Font.BOLD, 18), UITheme.TEXT_DARK);
        checkoutBox.add(Box.createVerticalStrut(10));

        // Pilihan Metode Pembayaran: Cash, QRIS, Bank
        UITheme.RoundedPanel payTabs = new UITheme.RoundedPanel(18, UITheme.PILL_GRAY, null);
        payTabs.setLayout(new GridLayout(1, 3, 4, 0));
        payTabs.setBorder(new EmptyBorder(3, 3, 3, 3));
        payTabs.setMaximumSize(new Dimension(310, 38));
        payTabs.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnPayCash = new UITheme.PillButton("Cash", UITheme.PRIMARY_GREEN, Color.WHITE, null, 16);
        btnPayQris = new UITheme.PillButton("QRIS", UITheme.PILL_GRAY, UITheme.TEXT_DARK, null, 16);
        btnPayBank = new UITheme.PillButton("Bank", UITheme.PILL_GRAY, UITheme.TEXT_DARK, null, 16);

        btnPayCash.addActionListener(e -> setPaymentMethod("Cash"));
        btnPayQris.addActionListener(e -> setPaymentMethod("QRIS"));
        btnPayBank.addActionListener(e -> setPaymentMethod("Bank"));

        payTabs.add(btnPayCash);
        payTabs.add(btnPayQris);
        payTabs.add(btnPayBank);
        checkoutBox.add(payTabs);
        checkoutBox.add(Box.createVerticalStrut(10));

        // Area Input Tunai (Hanya aktif saat metode = Cash)
        cashInputWrapper = new JPanel();
        cashInputWrapper.setLayout(new BoxLayout(cashInputWrapper, BoxLayout.Y_AXIS));
        cashInputWrapper.setOpaque(false);
        cashInputWrapper.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel quickCash = new JPanel(new GridLayout(1, 3, 6, 0));
        quickCash.setOpaque(false);
        quickCash.setMaximumSize(new Dimension(310, 32));
        quickCash.setAlignmentX(Component.LEFT_ALIGNMENT);

        UITheme.PillButton btnUangPas = new UITheme.PillButton("Uang Pas", Color.WHITE, UITheme.TEXT_DARK, UITheme.BORDER_LIGHT, 14);
        UITheme.PillButton btn50k = new UITheme.PillButton("50.000", Color.WHITE, UITheme.TEXT_DARK, UITheme.BORDER_LIGHT, 14);
        UITheme.PillButton btn100k = new UITheme.PillButton("100.000", Color.WHITE, UITheme.TEXT_DARK, UITheme.BORDER_LIGHT, 14);

        btnUangPas.setFont(UITheme.FONT_SMALL);
        btn50k.setFont(UITheme.FONT_SMALL);
        btn100k.setFont(UITheme.FONT_SMALL);

        btnUangPas.addActionListener(e -> {
            txtCashInput.setText(String.valueOf(Math.round(calculateGrandTotal())));
            recalculateTotals();
        });
        btn50k.addActionListener(e -> {
            txtCashInput.setText("50000");
            recalculateTotals();
        });
        btn100k.addActionListener(e -> {
            txtCashInput.setText("100000");
            recalculateTotals();
        });

        quickCash.add(btnUangPas);
        quickCash.add(btn50k);
        quickCash.add(btn100k);
        cashInputWrapper.add(quickCash);
        cashInputWrapper.add(Box.createVerticalStrut(8));

        txtCashInput = new JTextField();
        txtCashInput.setFont(UITheme.FONT_BODY);
        txtCashInput.setMaximumSize(new Dimension(310, 36));
        txtCashInput.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtCashInput.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UITheme.BORDER_LIGHT, 1, true),
            new EmptyBorder(6, 10, 6, 10)
        ));
        txtCashInput.setToolTipText("Masukkan nominal uang tunai dari pembeli");
        txtCashInput.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { recalculateTotals(); }
            public void removeUpdate(DocumentEvent e) { recalculateTotals(); }
            public void changedUpdate(DocumentEvent e) { recalculateTotals(); }
        });
        cashInputWrapper.add(txtCashInput);
        cashInputWrapper.add(Box.createVerticalStrut(6));

        lblKembalianVal = addSummaryRow(cashInputWrapper, "Kembalian", "Rp0", UITheme.FONT_H3, UITheme.PRIMARY_GREEN);
        checkoutBox.add(cashInputWrapper);
        checkoutBox.add(Box.createVerticalStrut(10));

        // Tombol Bayar
        UITheme.PillButton btnBayar = new UITheme.PillButton("Bayar & Cetak Struk", UITheme.PRIMARY_GREEN, Color.WHITE, null, 18);
        btnBayar.setMaximumSize(new Dimension(310, 44));
        btnBayar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnBayar.addActionListener(e -> processCheckout());
        checkoutBox.add(btnBayar);

        rightCard.add(checkoutBox, BorderLayout.SOUTH);
        root.add(rightCard, BorderLayout.EAST);

        return root;
    }

    private JLabel addSummaryRow(JPanel parent, String title, String initialVal, Font font, Color valColor) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(310, 24));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lTitle = new JLabel(title);
        lTitle.setFont(font);
        lTitle.setForeground(UITheme.TEXT_DARK);

        JLabel lVal = new JLabel(initialVal);
        lVal.setFont(font);
        lVal.setForeground(valColor);

        row.add(lTitle, BorderLayout.WEST);
        row.add(lVal, BorderLayout.EAST);
        parent.add(row);
        return lVal;
    }

    private void setPaymentMethod(String method) {
        this.selectedPayment = method;
        btnPayCash.setColors(method.equals("Cash") ? UITheme.PRIMARY_GREEN : UITheme.PILL_GRAY,
                             method.equals("Cash") ? Color.WHITE : UITheme.TEXT_DARK, null);
        btnPayQris.setColors(method.equals("QRIS") ? UITheme.PRIMARY_GREEN : UITheme.PILL_GRAY,
                             method.equals("QRIS") ? Color.WHITE : UITheme.TEXT_DARK, null);
        btnPayBank.setColors(method.equals("Bank") ? UITheme.PRIMARY_GREEN : UITheme.PILL_GRAY,
                             method.equals("Bank") ? Color.WHITE : UITheme.TEXT_DARK, null);

        cashInputWrapper.setVisible(method.equals("Cash"));
        revalidate();
        repaint();
    }

    private void refreshProductGrid() {
        productGridPanel.removeAll();
        String query = txtSearchKasir.getText().trim().toLowerCase();

        for (Models.Product p : db.getProducts()) {
            boolean matchCat = selectedCategory.equals("Semua") || p.category.equalsIgnoreCase(selectedCategory);
            boolean matchSearch = query.isEmpty() || p.name.toLowerCase().contains(query);
            if (!matchCat || !matchSearch) continue;

            UITheme.RoundedPanel card = new UITheme.RoundedPanel(18, Color.WHITE, UITheme.BORDER_LIGHT);
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBorder(new EmptyBorder(10, 10, 10, 10));
            card.setCursor(new Cursor(Cursor.HAND_CURSOR));

            // Kotak Foto Produk
            UITheme.RoundedPanel imgBox = new UITheme.RoundedPanel(14, new Color(243, 244, 240), null);
            imgBox.setLayout(new GridBagLayout());
            imgBox.setPreferredSize(new Dimension(140, 82));
            imgBox.setMaximumSize(new Dimension(220, 82));
            imgBox.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel lblImg = new JLabel(UITheme.loadProductIcon(p, 64, 64));
            imgBox.add(lblImg);

            JLabel lblName = new JLabel(p.name);
            lblName.setFont(UITheme.FONT_BOLD);
            lblName.setForeground(UITheme.TEXT_DARK);
            lblName.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel lblPrice = new JLabel(UITheme.formatRp(p.sellPrice) + " · stok " + p.stock);
            lblPrice.setFont(UITheme.FONT_SMALL);
            lblPrice.setForeground(UITheme.TEXT_MUTED);
            lblPrice.setAlignmentX(Component.LEFT_ALIGNMENT);

            card.add(imgBox);
            card.add(Box.createVerticalStrut(8));
            card.add(lblName);
            card.add(Box.createVerticalStrut(2));
            card.add(lblPrice);

            if (p.stock <= 5) {
                card.add(Box.createVerticalStrut(4));
                String statusTxt = (p.stock == 0) ? "Habis" : "Menipis";
                UITheme.PillButton badge = new UITheme.PillButton(statusTxt, UITheme.WARN_BG, UITheme.WARN_TEXT, null, 10);
                badge.setFont(new Font("SansSerif", Font.BOLD, 10));
                badge.setBorder(new EmptyBorder(2, 8, 2, 8));
                badge.setAlignmentX(Component.LEFT_ALIGNMENT);
                card.add(badge);
            }

            card.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    addToCart(p);
                }
            });

            productGridPanel.add(card);
        }

        productGridPanel.revalidate();
        productGridPanel.repaint();
    }

    private void addToCart(Models.Product p) {
        if (p.stock <= 0) {
            JOptionPane.showMessageDialog(this, "Stok produk '" + p.name + "' sudah habis!", "Stok Habis", JOptionPane.WARNING_MESSAGE);
            return;
        }
        for (Models.CartItem item : cart) {
            if (item.product.id.equals(p.id)) {
                if (item.quantity + 1 > p.stock) {
                    JOptionPane.showMessageDialog(this, "Jumlah melebihi stok tersedia (" + p.stock + ").", "Batas Stok", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                item.quantity++;
                refreshCartUI();
                return;
            }
        }
        cart.add(new Models.CartItem(p, 1));
        refreshCartUI();
    }

    private void refreshCartUI() {
        cartItemsPanel.removeAll();
        if (cart.isEmpty()) {
            JLabel emptyTitle = new JLabel("Keranjang masih kosong");
            emptyTitle.setFont(UITheme.FONT_BOLD);
            emptyTitle.setForeground(UITheme.TEXT_DARK);
            emptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel emptySub = new JLabel("Ketuk barang untuk mulai menghitung.");
            emptySub.setFont(UITheme.FONT_SMALL);
            emptySub.setForeground(UITheme.TEXT_MUTED);
            emptySub.setAlignmentX(Component.CENTER_ALIGNMENT);

            cartItemsPanel.add(Box.createVerticalStrut(40));
            cartItemsPanel.add(emptyTitle);
            cartItemsPanel.add(Box.createVerticalStrut(4));
            cartItemsPanel.add(emptySub);
        } else {
            for (Models.CartItem item : new ArrayList<>(cart)) {
                UITheme.RoundedPanel row = new UITheme.RoundedPanel(14, UITheme.BG_CREAM, UITheme.BORDER_LIGHT);
                row.setLayout(new BorderLayout(8, 0));
                row.setBorder(new EmptyBorder(8, 10, 8, 10));
                row.setMaximumSize(new Dimension(310, 56));

                JPanel info = new JPanel(new GridLayout(2, 1));
                info.setOpaque(false);
                JLabel n = new JLabel(item.product.name);
                n.setFont(UITheme.FONT_BOLD);
                JLabel sub = new JLabel(UITheme.formatRp(item.getSubtotal()));
                sub.setFont(UITheme.FONT_SMALL);
                sub.setForeground(UITheme.PRIMARY_GREEN);
                info.add(n);
                info.add(sub);

                JPanel qtyCtrl = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 4));
                qtyCtrl.setOpaque(false);
                UITheme.PillButton btnMin = new UITheme.PillButton("-", Color.WHITE, UITheme.TEXT_DARK, UITheme.BORDER_LIGHT, 10);
                btnMin.setBorder(new EmptyBorder(2, 8, 2, 8));
                JLabel lblQty = new JLabel(String.valueOf(item.quantity));
                lblQty.setFont(UITheme.FONT_BOLD);
                UITheme.PillButton btnPlus = new UITheme.PillButton("+", UITheme.PRIMARY_GREEN, Color.WHITE, null, 10);
                btnPlus.setBorder(new EmptyBorder(2, 8, 2, 8));

                btnMin.addActionListener(e -> {
                    item.quantity--;
                    if (item.quantity <= 0) cart.remove(item);
                    refreshCartUI();
                });
                btnPlus.addActionListener(e -> {
                    if (item.quantity + 1 <= item.product.stock) {
                        item.quantity++;
                        refreshCartUI();
                    }
                });

                qtyCtrl.add(btnMin);
                qtyCtrl.add(lblQty);
                qtyCtrl.add(btnPlus);

                row.add(info, BorderLayout.CENTER);
                row.add(qtyCtrl, BorderLayout.EAST);
                cartItemsPanel.add(row);
                cartItemsPanel.add(Box.createVerticalStrut(6));
            }
        }
        recalculateTotals();
        cartItemsPanel.revalidate();
        cartItemsPanel.repaint();
    }

    private double calculateSubtotal() {
        double sum = 0;
        for (Models.CartItem item : cart) sum += item.getSubtotal();
        return sum;
    }

    private double calculateGrandTotal() {
        double sub = calculateSubtotal();
        double ppn = chkPpn.isSelected() ? (sub * 0.11) : 0;
        return sub + ppn;
    }

    private void recalculateTotals() {
        double sub = calculateSubtotal();
        double ppn = chkPpn.isSelected() ? (sub * 0.11) : 0;
        double grand = sub + ppn;

        lblSubtotalVal.setText(UITheme.formatRp(sub));
        lblPpnVal.setText(UITheme.formatRp(ppn));
        lblTotalVal.setText(UITheme.formatRp(grand));

        if (selectedPayment.equals("Cash")) {
            try {
                String raw = txtCashInput.getText().replace(".", "").replace(",", "").trim();
                double paid = raw.isEmpty() ? 0 : Double.parseDouble(raw);
                double change = paid - grand;
                if (change >= 0) {
                    lblKembalianVal.setText(UITheme.formatRp(change));
                    lblKembalianVal.setForeground(UITheme.PRIMARY_GREEN);
                } else {
                    lblKembalianVal.setText("Kurang " + UITheme.formatRp(Math.abs(change)));
                    lblKembalianVal.setForeground(UITheme.DANGER_RED);
                }
            } catch (NumberFormatException ex) {
                lblKembalianVal.setText("Input tidak valid");
                lblKembalianVal.setForeground(UITheme.DANGER_RED);
            }
        }
    }

    private void processCheckout() {
        if (cart.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Keranjang belanja masih kosong!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double sub = calculateSubtotal();
        boolean ppnOn = chkPpn.isSelected();
        double ppn = ppnOn ? (sub * 0.11) : 0;
        double grand = sub + ppn;
        double cashPaid = grand;
        double change = 0;

        if (selectedPayment.equals("Cash")) {
            try {
                String raw = txtCashInput.getText().replace(".", "").replace(",", "").trim();
                cashPaid = raw.isEmpty() ? 0 : Double.parseDouble(raw);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Masukkan nominal uang tunai yang valid!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (cashPaid < grand) {
                JOptionPane.showMessageDialog(this, "Uang tunai dari pembeli kurang dari total tagihan!", "Pembayaran Kurang", JOptionPane.WARNING_MESSAGE);
                return;
            }
            change = cashPaid - grand;
        }

        // Kurangi stok produk & susun ringkasan nota
        double totalModal = 0;
        StringBuilder itemsStr = new StringBuilder();
        String now = DatabaseManager.nowString();

        for (int i = 0; i < cart.size(); i++) {
            Models.CartItem ci = cart.get(i);
            ci.product.stock -= ci.quantity;
            totalModal += ci.getTotalModal();
            if (i > 0) itemsStr.append(", ");
            itemsStr.append(ci.product.name).append(" x").append(ci.quantity);

            db.addStockLog(new Models.StockLog(now, ci.product.name, "KELUAR", ci.quantity, "Penjualan Kasir"));
        }
        db.saveProducts();

        // Laba Bersih = Pendapatan Penjualan (sebelum PPN) - Total Modal
        double netProfit = sub - totalModal;
        String notaId = String.valueOf(System.currentTimeMillis()).substring(3);

        Models.Transaction trx = new Models.Transaction(
            notaId, now, currentUser.username, itemsStr.toString(),
            sub, ppnOn, ppn, grand, totalModal, netProfit,
            selectedPayment, cashPaid, change
        );
        db.addTransaction(trx);

        // Tampilkan Dialog Struk Belanja
        List<Models.CartItem> receiptSnapshot = new ArrayList<>(cart);
        Window owner = SwingUtilities.getWindowAncestor(this);
        ReceiptDialog receiptDialog = new ReceiptDialog(owner, trx, receiptSnapshot);
        receiptDialog.setVisible(true);

        // Reset keranjang setelah transaksi selesai
        cart.clear();
        txtCashInput.setText("");
        refreshProductGrid();
        refreshCartUI();
    }

    // =========================================================================
    // MODUL 2: RIWAYAT TRANSAKSI (SESUAI REFERENSI GAMBAR 4)
    // =========================================================================
    private JPanel buildRiwayatView() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(UITheme.BG_CREAM);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("Riwayat Transaksi");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(title);
        header.add(Box.createVerticalStrut(12));

        txtSearchRiwayat = new JTextField();
        txtSearchRiwayat.setFont(UITheme.FONT_BODY);
        txtSearchRiwayat.setMaximumSize(new Dimension(2000, 40));
        txtSearchRiwayat.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtSearchRiwayat.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UITheme.BORDER_LIGHT, 1, true),
            new EmptyBorder(8, 14, 8, 14)
        ));
        txtSearchRiwayat.setToolTipText("Cari nomor nota atau nama barang...");
        txtSearchRiwayat.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshRiwayatUI(); }
            public void removeUpdate(DocumentEvent e) { refreshRiwayatUI(); }
            public void changedUpdate(DocumentEvent e) { refreshRiwayatUI(); }
        });
        header.add(txtSearchRiwayat);
        header.add(Box.createVerticalStrut(10));

        // Filter metode pembayaran
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterRow.setOpaque(false);
        filterRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        String[] methods = {"Semua", "Cash", "QRIS", "Bank"};
        List<UITheme.PillButton> mButtons = new ArrayList<>();
        for (String m : methods) {
            boolean act = m.equals(riwayatFilter);
            UITheme.PillButton b = new UITheme.PillButton(
                m, act ? UITheme.PRIMARY_GREEN : Color.WHITE,
                act ? Color.WHITE : UITheme.TEXT_DARK,
                act ? null : UITheme.BORDER_LIGHT, 18
            );
            b.addActionListener(e -> {
                riwayatFilter = m;
                for (UITheme.PillButton btn : mButtons) {
                    boolean sel = btn.getText().equals(riwayatFilter);
                    btn.setColors(sel ? UITheme.PRIMARY_GREEN : Color.WHITE,
                                  sel ? Color.WHITE : UITheme.TEXT_DARK,
                                  sel ? null : UITheme.BORDER_LIGHT);
                }
                refreshRiwayatUI();
            });
            mButtons.add(b);
            filterRow.add(b);
        }
        header.add(filterRow);
        header.add(Box.createVerticalStrut(12));

        // Kartu Ringkasan Transaksi & Omzet
        JPanel statsRow = new JPanel(new GridLayout(1, 2, 12, 0));
        statsRow.setOpaque(false);
        statsRow.setMaximumSize(new Dimension(520, 76));
        statsRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        UITheme.RoundedPanel cardCount = new UITheme.RoundedPanel(18, Color.WHITE, UITheme.BORDER_LIGHT);
        cardCount.setLayout(new GridLayout(2, 1));
        cardCount.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel l1 = new JLabel("Total Transaksi");
        l1.setFont(UITheme.FONT_SMALL);
        l1.setForeground(UITheme.TEXT_MUTED);
        lblRiwayatCount = new JLabel("0");
        lblRiwayatCount.setFont(UITheme.FONT_TITLE);
        cardCount.add(l1);
        cardCount.add(lblRiwayatCount);

        UITheme.RoundedPanel cardOmzet = new UITheme.RoundedPanel(18, UITheme.SOFT_MINT, new Color(185, 225, 195));
        cardOmzet.setLayout(new GridLayout(2, 1));
        cardOmzet.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel l2 = new JLabel("Total Omzet");
        l2.setFont(UITheme.FONT_SMALL);
        l2.setForeground(UITheme.PRIMARY_GREEN);
        lblRiwayatOmzet = new JLabel("Rp0");
        lblRiwayatOmzet.setFont(UITheme.FONT_TITLE);
        lblRiwayatOmzet.setForeground(UITheme.SIDEBAR_DARK);
        cardOmzet.add(l2);
        cardOmzet.add(lblRiwayatOmzet);

        statsRow.add(cardCount);
        statsRow.add(cardOmzet);
        header.add(statsRow);

        root.add(header, BorderLayout.NORTH);

        riwayatListPanel = new JPanel();
        riwayatListPanel.setLayout(new BoxLayout(riwayatListPanel, BoxLayout.Y_AXIS));
        riwayatListPanel.setBackground(UITheme.BG_CREAM);

        JScrollPane scroll = new JScrollPane(riwayatListPanel);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UITheme.BG_CREAM);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(scroll, BorderLayout.CENTER);

        return root;
    }

    private void refreshRiwayatUI() {
        riwayatListPanel.removeAll();
        String q = txtSearchRiwayat.getText().trim().toLowerCase();
        int count = 0;
        double omzet = 0;

        for (Models.Transaction t : db.getTransactions()) {
            boolean matchMethod = riwayatFilter.equals("Semua") || t.paymentMethod.equalsIgnoreCase(riwayatFilter);
            boolean matchSearch = q.isEmpty() || t.notaId.toLowerCase().contains(q) || t.itemsSummary.toLowerCase().contains(q);
            if (!matchMethod || !matchSearch) continue;

            count++;
            omzet += t.grandTotal;

            UITheme.RoundedPanel card = new UITheme.RoundedPanel(18, Color.WHITE, UITheme.BORDER_LIGHT);
            card.setLayout(new BorderLayout(12, 0));
            card.setBorder(new EmptyBorder(14, 18, 14, 18));
            card.setMaximumSize(new Dimension(2000, 105));

            JPanel leftInfo = new JPanel();
            leftInfo.setLayout(new BoxLayout(leftInfo, BoxLayout.Y_AXIS));
            leftInfo.setOpaque(false);

            JLabel lblNota = new JLabel("Nota " + t.notaId);
            lblNota.setFont(UITheme.FONT_H2);
            JLabel lblDate = new JLabel(t.dateTime + " · Kasir: @" + t.cashier);
            lblDate.setFont(UITheme.FONT_SMALL);
            lblDate.setForeground(UITheme.TEXT_MUTED);
            JLabel lblItems = new JLabel(t.itemsSummary);
            lblItems.setFont(UITheme.FONT_BODY);
            lblItems.setForeground(UITheme.TEXT_MUTED);
            JLabel lblTotal = new JLabel(UITheme.formatRp(t.grandTotal) + (t.ppnApplied ? " (Termasuk PPN 11%)" : ""));
            lblTotal.setFont(UITheme.FONT_H2);
            lblTotal.setForeground(UITheme.TEXT_DARK);

            leftInfo.add(lblNota);
            leftInfo.add(lblDate);
            leftInfo.add(Box.createVerticalStrut(2));
            leftInfo.add(lblItems);
            leftInfo.add(Box.createVerticalStrut(4));
            leftInfo.add(lblTotal);

            JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 18));
            rightActions.setOpaque(false);
            UITheme.PillButton payBadge = new UITheme.PillButton(t.paymentMethod, UITheme.SOFT_MINT, UITheme.PRIMARY_GREEN, null, 14);
            payBadge.setFont(UITheme.FONT_SMALL);

            UITheme.PillButton btnStruk = new UITheme.PillButton("Lihat Struk", Color.WHITE, UITheme.TEXT_DARK, UITheme.BORDER_LIGHT, 16);
            btnStruk.addActionListener(e -> {
                Window owner = SwingUtilities.getWindowAncestor(this);
                new ReceiptDialog(owner, t, null).setVisible(true);
            });

            rightActions.add(payBadge);
            rightActions.add(btnStruk);

            card.add(leftInfo, BorderLayout.CENTER);
            card.add(rightActions, BorderLayout.EAST);

            riwayatListPanel.add(card);
            riwayatListPanel.add(Box.createVerticalStrut(10));
        }

        lblRiwayatCount.setText(String.valueOf(count));
        lblRiwayatOmzet.setText(UITheme.formatRp(omzet));
        riwayatListPanel.revalidate();
        riwayatListPanel.repaint();
    }

    // =========================================================================
    // MODUL 3: MANAJEMEN STOK (SESUAI REFERENSI GAMBAR 3)
    // =========================================================================
    private JPanel buildStokView() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(UITheme.BG_CREAM);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JLabel title = new JLabel("Manajemen Stok");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(title);
        top.add(Box.createVerticalStrut(12));

        // Tab Switcher: Daftar Stok | Log Pergerakan
        UITheme.RoundedPanel tabBar = new UITheme.RoundedPanel(20, UITheme.PILL_GRAY, null);
        tabBar.setLayout(new GridLayout(1, 2, 4, 0));
        tabBar.setBorder(new EmptyBorder(3, 3, 3, 3));
        tabBar.setMaximumSize(new Dimension(2000, 42));
        tabBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        UITheme.PillButton btnDaftar = new UITheme.PillButton("Daftar Stok", UITheme.PRIMARY_GREEN, Color.WHITE, null, 18);
        UITheme.PillButton btnLog = new UITheme.PillButton("Log Pergerakan", UITheme.PILL_GRAY, UITheme.TEXT_DARK, null, 18);

        btnDaftar.addActionListener(e -> {
            showLogTab = false;
            btnDaftar.setColors(UITheme.PRIMARY_GREEN, Color.WHITE, null);
            btnLog.setColors(UITheme.PILL_GRAY, UITheme.TEXT_DARK, null);
            refreshStokUI();
        });
        btnLog.addActionListener(e -> {
            showLogTab = true;
            btnLog.setColors(UITheme.PRIMARY_GREEN, Color.WHITE, null);
            btnDaftar.setColors(UITheme.PILL_GRAY, UITheme.TEXT_DARK, null);
            refreshStokUI();
        });

        tabBar.add(btnDaftar);
        tabBar.add(btnLog);
        top.add(tabBar);
        top.add(Box.createVerticalStrut(12));

        // Baris Tombol Aksi: + Tambah Produk | Barang Masuk / Keluar (Restock)
        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        UITheme.PillButton btnAddProduct = new UITheme.PillButton("+ Tambah Produk", UITheme.PRIMARY_GREEN, Color.WHITE, null, 18);
        UITheme.PillButton btnRestock = new UITheme.PillButton("Barang Masuk / Restock", Color.WHITE, UITheme.TEXT_DARK, UITheme.BORDER_LIGHT, 18);

        btnAddProduct.addActionListener(e -> showProductFormDialog(null));
        btnRestock.addActionListener(e -> showRestockDialog());

        actionRow.add(btnAddProduct);
        actionRow.add(btnRestock);
        top.add(actionRow);
        top.add(Box.createVerticalStrut(12));

        // Banner Peringatan Stok Menipis
        UITheme.RoundedPanel warnBanner = new UITheme.RoundedPanel(16, UITheme.WARN_BG, new Color(240, 215, 140));
        warnBanner.setLayout(new FlowLayout(FlowLayout.LEFT, 14, 10));
        warnBanner.setMaximumSize(new Dimension(2000, 44));
        warnBanner.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblLowStockAlert = new JLabel("Semua stok barang dalam kondisi aman.");
        lblLowStockAlert.setFont(UITheme.FONT_BOLD);
        lblLowStockAlert.setForeground(UITheme.WARN_TEXT);
        warnBanner.add(lblLowStockAlert);
        top.add(warnBanner);

        root.add(top, BorderLayout.NORTH);

        stokContentList = new JPanel();
        stokContentList.setLayout(new BoxLayout(stokContentList, BoxLayout.Y_AXIS));
        stokContentList.setBackground(UITheme.BG_CREAM);

        JScrollPane scroll = new JScrollPane(stokContentList);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UITheme.BG_CREAM);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(scroll, BorderLayout.CENTER);

        return root;
    }

    private void refreshStokUI() {
        stokContentList.removeAll();

        int lowCount = 0;
        for (Models.Product p : db.getProducts()) {
            if (p.stock <= 5) lowCount++;
        }
        if (lowCount > 0) {
            lblLowStockAlert.setText("Peringatan: " + lowCount + " barang stoknya tinggal sedikit atau sudah habis.");
        } else {
            lblLowStockAlert.setText("Semua stok produk dalam keadaan aman (> 5 unit).");
        }

        if (!showLogTab) {
            // TAMPILAN DAFTAR STOK PRODUK
            for (Models.Product p : new ArrayList<>(db.getProducts())) {
                UITheme.RoundedPanel row = new UITheme.RoundedPanel(18, Color.WHITE, UITheme.BORDER_LIGHT);
                row.setLayout(new BorderLayout(14, 0));
                row.setBorder(new EmptyBorder(12, 16, 12, 16));
                row.setMaximumSize(new Dimension(2000, 92));

                // Foto Produk
                JLabel img = new JLabel(UITheme.loadProductIcon(p, 58, 58));
                row.add(img, BorderLayout.WEST);

                // Info Harga Jual, Harga Beli (Modal), dan Stok
                JPanel info = new JPanel();
                info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
                info.setOpaque(false);

                JLabel nameCat = new JLabel(p.name + "  ·  " + p.category);
                nameCat.setFont(UITheme.FONT_H3);
                nameCat.setForeground(UITheme.TEXT_DARK);

                JLabel priceStock = new JLabel("Jual " + UITheme.formatRp(p.sellPrice) +
                    "  ·  Modal " + UITheme.formatRp(p.buyPrice) +
                    "  ·  Stok " + p.stock);
                priceStock.setFont(UITheme.FONT_SMALL);
                priceStock.setForeground(UITheme.TEXT_MUTED);

                String statusText = (p.stock == 0) ? "Habis" : (p.stock <= 5 ? "Menipis" : "Aman");
                Color badgeBg = (p.stock <= 5) ? UITheme.WARN_BG : UITheme.SOFT_MINT;
                Color badgeFg = (p.stock <= 5) ? UITheme.WARN_TEXT : UITheme.PRIMARY_GREEN;

                UITheme.PillButton statusPill = new UITheme.PillButton(statusText, badgeBg, badgeFg, null, 10);
                statusPill.setFont(new Font("SansSerif", Font.BOLD, 10));
                statusPill.setBorder(new EmptyBorder(2, 10, 2, 10));

                JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
                badgeWrap.setOpaque(false);
                badgeWrap.add(statusPill);

                info.add(nameCat);
                info.add(Box.createVerticalStrut(2));
                info.add(priceStock);
                info.add(badgeWrap);
                row.add(info, BorderLayout.CENTER);

                // Tombol Edit & Hapus
                JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 16));
                btns.setOpaque(false);
                UITheme.PillButton btnEdit = new UITheme.PillButton("Edit", Color.WHITE, UITheme.TEXT_DARK, UITheme.BORDER_LIGHT, 16);
                UITheme.PillButton btnDel = new UITheme.PillButton("Hapus", Color.WHITE, UITheme.DANGER_RED, new Color(245, 205, 205), 16);

                btnEdit.addActionListener(e -> showProductFormDialog(p));
                btnDel.addActionListener(e -> {
                    int ok = JOptionPane.showConfirmDialog(this, "Hapus produk '" + p.name + "'?", "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);
                    if (ok == JOptionPane.YES_OPTION) {
                        db.deleteProduct(p);
                        refreshStokUI();
                    }
                });

                btns.add(btnEdit);
                btns.add(btnDel);
                row.add(btns, BorderLayout.EAST);

                stokContentList.add(row);
                stokContentList.add(Box.createVerticalStrut(10));
            }
        } else {
            // TAMPILAN LOG PERGERAKAN STOK
            if (db.getStockLogs().isEmpty()) {
                JLabel empty = new JLabel("Belum ada catatan pergerakan stok.");
                empty.setFont(UITheme.FONT_BODY);
                empty.setForeground(UITheme.TEXT_MUTED);
                stokContentList.add(empty);
            } else {
                for (Models.StockLog log : db.getStockLogs()) {
                    UITheme.RoundedPanel row = new UITheme.RoundedPanel(14, Color.WHITE, UITheme.BORDER_LIGHT);
                    row.setLayout(new BorderLayout());
                    row.setBorder(new EmptyBorder(10, 16, 10, 16));
                    row.setMaximumSize(new Dimension(2000, 62));

                    JLabel left = new JLabel(log.productName + " (" + log.note + ") — " + log.dateTime);
                    left.setFont(UITheme.FONT_BODY);

                    boolean isIn = log.type.equalsIgnoreCase("MASUK");
                    JLabel right = new JLabel((isIn ? "+" : "-") + log.quantity + " (" + log.type + ")");
                    right.setFont(UITheme.FONT_BOLD);
                    right.setForeground(isIn ? UITheme.PRIMARY_GREEN : UITheme.DANGER_RED);

                    row.add(left, BorderLayout.WEST);
                    row.add(right, BorderLayout.EAST);
                    stokContentList.add(row);
                    stokContentList.add(Box.createVerticalStrut(8));
                }
            }
        }

        stokContentList.revalidate();
        stokContentList.repaint();
    }

    /**
     * Dialog Tambah / Edit Produk lengkap dengan Upload Foto menggunakan JFileChooser.
     */
    private void showProductFormDialog(Models.Product existing) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, existing == null ? "Tambah Produk Baru" : "Edit Produk", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(440, 490);
        dialog.setLocationRelativeTo(owner);
        dialog.setLayout(new BorderLayout());

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(20, 24, 20, 24));

        JTextField tfName = new JTextField(existing != null ? existing.name : "");
        JComboBox<String> cbCat = new JComboBox<>(new String[]{"Makanan", "Minuman", "Dapur", "Lainnya"});
        if (existing != null) cbCat.setSelectedItem(existing.category);
        JTextField tfBuy = new JTextField(existing != null ? String.valueOf((long) existing.buyPrice) : "");
        JTextField tfSell = new JTextField(existing != null ? String.valueOf((long) existing.sellPrice) : "");
        JTextField tfStock = new JTextField(existing != null ? String.valueOf(existing.stock) : "");

        final String[] selectedImagePath = { existing != null ? existing.imagePath : "-" };
        JLabel lblImgPreview = new JLabel(existing != null ? UITheme.loadProductIcon(existing, 64, 64) : null);
        JLabel lblFileName = new JLabel(selectedImagePath[0].equals("-") ? "Belum ada foto dipilih" : new File(selectedImagePath[0]).getName());
        lblFileName.setFont(UITheme.FONT_SMALL);
        lblFileName.setForeground(UITheme.TEXT_MUTED);

        UITheme.PillButton btnUpload = new UITheme.PillButton("Pilih Foto Produk...", UITheme.SOFT_MINT, UITheme.PRIMARY_GREEN, null, 14);
        btnUpload.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setDialogTitle("Pilih Foto Produk (JPG / PNG)");
            fc.setFileFilter(new FileNameExtensionFilter("Gambar Produk (JPG, PNG)", "jpg", "jpeg", "png"));
            if (fc.showOpenDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                File chosen = fc.getSelectedFile();
                selectedImagePath[0] = db.copyProductImage(chosen);
                lblFileName.setText(chosen.getName());
                ImageIcon icon = new ImageIcon(new ImageIcon(selectedImagePath[0]).getImage().getScaledInstance(64, 64, Image.SCALE_SMOOTH));
                lblImgPreview.setIcon(icon);
            }
        });

        addFormField(form, "Nama Produk", tfName);
        addFormField(form, "Kategori", cbCat);
        addFormField(form, "Harga Beli / Modal (Rp)", tfBuy);
        addFormField(form, "Harga Jual (Rp)", tfSell);
        addFormField(form, "Jumlah Stok Awal", tfStock);

        JPanel photoRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        photoRow.setOpaque(false);
        photoRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        photoRow.add(btnUpload);
        photoRow.add(lblImgPreview);
        photoRow.add(lblFileName);
        form.add(photoRow);
        form.add(Box.createVerticalStrut(14));

        UITheme.PillButton btnSave = new UITheme.PillButton("Simpan Produk", UITheme.PRIMARY_GREEN, Color.WHITE, null, 18);
        btnSave.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnSave.addActionListener(e -> {
            try {
                String name = tfName.getText().trim();
                String cat = (String) cbCat.getSelectedItem();
                double buy = Double.parseDouble(tfBuy.getText().trim());
                double sell = Double.parseDouble(tfSell.getText().trim());
                int stock = Integer.parseInt(tfStock.getText().trim());

                if (name.isEmpty() || buy < 0 || sell < 0 || stock < 0) {
                    JOptionPane.showMessageDialog(dialog, "Pastikan semua data produk terisi dengan benar!", "Validasi", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                if (existing == null) {
                    String id = "PRD-" + System.currentTimeMillis();
                    db.addProduct(new Models.Product(id, name, cat, buy, sell, stock, selectedImagePath[0]));
                } else {
                    existing.name = name;
                    existing.category = cat;
                    existing.buyPrice = buy;
                    existing.sellPrice = sell;
                    existing.stock = stock;
                    existing.imagePath = selectedImagePath[0];
                    db.saveProducts();
                }
                refreshStokUI();
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Harga Modal, Harga Jual, dan Stok harus berupa angka!", "Format Salah", JOptionPane.ERROR_MESSAGE);
            }
        });
        form.add(btnSave);

        dialog.add(form, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void addFormField(JPanel panel, String label, JComponent field) {
        JLabel l = new JLabel(label);
        l.setFont(UITheme.FONT_SMALL);
        l.setForeground(UITheme.TEXT_MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(380, 34));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(l);
        panel.add(Box.createVerticalStrut(3));
        panel.add(field);
        panel.add(Box.createVerticalStrut(8));
    }

    /**
     * Dialog Restock (Menambah jumlah stok pada barang yang sudah ada).
     */
    private void showRestockDialog() {
        if (db.getProducts().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Belum ada produk di daftar stok.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Barang Masuk / Restock", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(380, 260);
        dialog.setLocationRelativeTo(owner);

        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(20, 22, 20, 22));

        String[] names = new String[db.getProducts().size()];
        for (int i = 0; i < db.getProducts().size(); i++) {
            Models.Product prod = db.getProducts().get(i);
            names[i] = prod.name + " (Stok saat ini: " + prod.stock + ")";
        }
        JComboBox<String> cbProd = new JComboBox<>(names);
        JTextField tfAddQty = new JTextField("10");

        addFormField(p, "Pilih Produk", cbProd);
        addFormField(p, "Jumlah Tambahan Stok (Restock)", tfAddQty);

        UITheme.PillButton btnConfirm = new UITheme.PillButton("Tambah Stok", UITheme.PRIMARY_GREEN, Color.WHITE, null, 18);
        btnConfirm.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnConfirm.addActionListener(e -> {
            try {
                int addQty = Integer.parseInt(tfAddQty.getText().trim());
                if (addQty <= 0) {
                    JOptionPane.showMessageDialog(dialog, "Jumlah restock harus lebih dari 0.");
                    return;
                }
                Models.Product chosen = db.getProducts().get(cbProd.getSelectedIndex());
                chosen.stock += addQty;
                db.saveProducts();
                db.addStockLog(new Models.StockLog(DatabaseManager.nowString(), chosen.name, "MASUK", addQty, "Restock barang masuk"));
                refreshStokUI();
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Masukkan angka yang valid!");
            }
        });
        p.add(Box.createVerticalStrut(6));
        p.add(btnConfirm);

        dialog.add(p);
        dialog.setVisible(true);
    }

    // =========================================================================
    // MODUL 4: LAPORAN KEUANGAN (SESUAI REFERENSI GAMBAR 5)
    // =========================================================================
    private JPanel buildLaporanView() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(UITheme.BG_CREAM);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JLabel title = new JLabel("Laporan Keuangan");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(title);
        top.add(Box.createVerticalStrut(10));

        // Filter Periode
        JPanel periodBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        periodBar.setOpaque(false);
        periodBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        String[] periods = {"Semua", "Hari ini", "Bulan ini"};
        List<UITheme.PillButton> pBtns = new ArrayList<>();
        for (String per : periods) {
            boolean act = per.equals(reportPeriod);
            UITheme.PillButton b = new UITheme.PillButton(
                per, act ? UITheme.PRIMARY_GREEN : Color.WHITE,
                act ? Color.WHITE : UITheme.TEXT_DARK,
                act ? null : UITheme.BORDER_LIGHT, 18
            );
            b.addActionListener(e -> {
                reportPeriod = per;
                for (UITheme.PillButton btn : pBtns) {
                    boolean sel = btn.getText().equals(reportPeriod);
                    btn.setColors(sel ? UITheme.PRIMARY_GREEN : Color.WHITE,
                                  sel ? Color.WHITE : UITheme.TEXT_DARK,
                                  sel ? null : UITheme.BORDER_LIGHT);
                }
                refreshLaporanUI();
            });
            pBtns.add(b);
            periodBar.add(b);
        }
        top.add(periodBar);
        top.add(Box.createVerticalStrut(14));

        // 4 Kartu KPI Utama: Omzet (Laba Kotor), Laba Bersih, Transaksi, Rata-rata per Nota
        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 12, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.setMaximumSize(new Dimension(2000, 82));
        kpiGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblRepOmzet = new JLabel("Rp0");
        lblRepLaba = new JLabel("Rp0");
        lblRepTransaksi = new JLabel("0");
        lblRepAvg = new JLabel("Rp0");

        kpiGrid.add(createKpiCard("Laba Kotor (Omzet)", lblRepOmzet, UITheme.SOFT_MINT, UITheme.SIDEBAR_DARK));
        kpiGrid.add(createKpiCard("Laba Bersih", lblRepLaba, Color.WHITE, UITheme.PRIMARY_GREEN));
        kpiGrid.add(createKpiCard("Jumlah Transaksi", lblRepTransaksi, Color.WHITE, UITheme.TEXT_DARK));
        kpiGrid.add(createKpiCard("Rata-rata per Nota", lblRepAvg, Color.WHITE, UITheme.TEXT_DARK));

        top.add(kpiGrid);
        root.add(top, BorderLayout.NORTH);

        // Area Tengah: Grafik Omzet & Laba (Kiri) + Rincian Metode Pembayaran (Kanan)
        JPanel midGrid = new JPanel(new BorderLayout(14, 0));
        midGrid.setOpaque(false);

        UITheme.RoundedPanel chartCard = new UITheme.RoundedPanel(20, Color.WHITE, UITheme.BORDER_LIGHT);
        chartCard.setLayout(new BorderLayout(0, 8));
        chartCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel chartHeader = new JPanel(new BorderLayout());
        chartHeader.setOpaque(false);
        JLabel chTitle = new JLabel("Grafik Omzet & Laba Bersih");
        chTitle.setFont(UITheme.FONT_H2);

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        legend.setOpaque(false);
        JLabel legOmzet = new JLabel("● Omzet (Laba Kotor)");
        legOmzet.setFont(UITheme.FONT_SMALL);
        legOmzet.setForeground(UITheme.PRIMARY_GREEN);
        JLabel legLaba = new JLabel("● Laba Bersih");
        legLaba.setFont(UITheme.FONT_SMALL);
        legLaba.setForeground(UITheme.ACCENT_ORANGE);
        legend.add(legOmzet);
        legend.add(legLaba);

        chartHeader.add(chTitle, BorderLayout.WEST);
        chartHeader.add(legend, BorderLayout.EAST);
        chartCard.add(chartHeader, BorderLayout.NORTH);

        salesChartPanel = new UITheme.SalesChartPanel();
        chartCard.add(salesChartPanel, BorderLayout.CENTER);
        midGrid.add(chartCard, BorderLayout.CENTER);

        // Panel Kanan: Metode Pembayaran
        UITheme.RoundedPanel payCard = new UITheme.RoundedPanel(20, Color.WHITE, UITheme.BORDER_LIGHT);
        payCard.setLayout(new BorderLayout(0, 12));
        payCard.setPreferredSize(new Dimension(285, 300));
        payCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel pmTitle = new JLabel("Metode Pembayaran");
        pmTitle.setFont(UITheme.FONT_H2);
        payCard.add(pmTitle, BorderLayout.NORTH);

        paymentBreakdownPanel = new JPanel();
        paymentBreakdownPanel.setLayout(new BoxLayout(paymentBreakdownPanel, BoxLayout.Y_AXIS));
        paymentBreakdownPanel.setOpaque(false);
        payCard.add(paymentBreakdownPanel, BorderLayout.CENTER);

        midGrid.add(payCard, BorderLayout.EAST);
        root.add(midGrid, BorderLayout.CENTER);

        return root;
    }

    private UITheme.RoundedPanel createKpiCard(String title, JLabel valLabel, Color bg, Color valColor) {
        UITheme.RoundedPanel card = new UITheme.RoundedPanel(18, bg, UITheme.BORDER_LIGHT);
        card.setLayout(new GridLayout(2, 1));
        card.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel lblT = new JLabel(title);
        lblT.setFont(UITheme.FONT_SMALL);
        lblT.setForeground(UITheme.TEXT_MUTED);

        valLabel.setFont(new Font("SansSerif", Font.BOLD, 19));
        valLabel.setForeground(valColor);

        card.add(lblT);
        card.add(valLabel);
        return card;
    }

    private void refreshLaporanUI() {
        String todayPrefix = new SimpleDateFormat("dd/MM/yyyy").format(new Date());
        String monthPrefix = new SimpleDateFormat("/MM/yyyy").format(new Date());

        double totalOmzet = 0;
        double totalLaba = 0;
        int trxCount = 0;

        double cashTotal = 0, qrisTotal = 0, bankTotal = 0;

        // Kelompokkan data berdasarkan tanggal untuk Grafik
        Map<String, Double> dailyOmzet = new LinkedHashMap<>();
        Map<String, Double> dailyLaba = new LinkedHashMap<>();

        List<Models.Transaction> list = db.getTransactions();
        // Iterasi dari transaksi terlama ke terbaru agar urutan tanggal di grafik kronologis
        for (int i = list.size() - 1; i >= 0; i--) {
            Models.Transaction t = list.get(i);
            boolean include = true;
            if (reportPeriod.equals("Hari ini") && !t.dateTime.startsWith(todayPrefix)) {
                include = false;
            } else if (reportPeriod.equals("Bulan ini") && !t.dateTime.contains(monthPrefix)) {
                include = false;
            }
            if (!include) continue;

            trxCount++;
            totalOmzet += t.grandTotal;
            totalLaba += t.netProfit;

            if (t.paymentMethod.equalsIgnoreCase("Cash")) cashTotal += t.grandTotal;
            else if (t.paymentMethod.equalsIgnoreCase("QRIS")) qrisTotal += t.grandTotal;
            else if (t.paymentMethod.equalsIgnoreCase("Bank")) bankTotal += t.grandTotal;

            String dayKey = (t.dateTime.length() >= 5) ? t.dateTime.substring(0, 5) : t.dateTime;
            dailyOmzet.put(dayKey, dailyOmzet.getOrDefault(dayKey, 0.0) + t.grandTotal);
            dailyLaba.put(dayKey, dailyLaba.getOrDefault(dayKey, 0.0) + t.netProfit);
        }

        double avg = (trxCount > 0) ? (totalOmzet / trxCount) : 0;

        lblRepOmzet.setText(UITheme.formatRp(totalOmzet));
        lblRepLaba.setText(UITheme.formatRp(totalLaba));
        lblRepTransaksi.setText(String.valueOf(trxCount));
        lblRepAvg.setText(UITheme.formatRp(avg));

        salesChartPanel.setChartData(
            new ArrayList<>(dailyOmzet.keySet()),
            new ArrayList<>(dailyOmzet.values()),
            new ArrayList<>(dailyLaba.values())
        );

        // Update Panel Rincian Metode Pembayaran
        paymentBreakdownPanel.removeAll();
        addPaymentBar("Cash (Tunai)", cashTotal, totalOmzet);
        addPaymentBar("QRIS", qrisTotal, totalOmzet);
        addPaymentBar("Transfer Bank", bankTotal, totalOmzet);
        paymentBreakdownPanel.revalidate();
        paymentBreakdownPanel.repaint();
    }

    private void addPaymentBar(String label, double amount, double grandTotal) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(260, 24));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel l = new JLabel(label);
        l.setFont(UITheme.FONT_BODY);
        JLabel r = new JLabel(UITheme.formatRp(amount));
        r.setFont(UITheme.FONT_BOLD);
        row.add(l, BorderLayout.WEST);
        row.add(r, BorderLayout.EAST);

        JProgressBar bar = new JProgressBar(0, 100);
        int pct = (grandTotal > 0) ? (int) Math.round((amount / grandTotal) * 100) : 0;
        bar.setValue(pct);
        bar.setForeground(UITheme.PRIMARY_GREEN);
        bar.setBackground(UITheme.PILL_GRAY);
        bar.setBorderPainted(false);
        bar.setMaximumSize(new Dimension(260, 8));
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);

        paymentBreakdownPanel.add(row);
        paymentBreakdownPanel.add(Box.createVerticalStrut(4));
        paymentBreakdownPanel.add(bar);
        paymentBreakdownPanel.add(Box.createVerticalStrut(14));
    }
}
