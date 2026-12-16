import java.awt.*;
import java.awt.print.PrinterException;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * ReceiptDialog.java
 * Menampilkan preview struk belanja yang rapi dalam format struk kasir thermal,
 * lengkap dengan tombol Simpan ke file .txt dan Cetak ke Printer.
 */
public class ReceiptDialog extends JDialog {

    private final JTextArea receiptArea;
    private final Models.Transaction trx;

    public ReceiptDialog(Window owner, Models.Transaction trx, List<Models.CartItem> items) {
        super(owner, "Struk Pembayaran - Nota " + trx.notaId, ModalityType.APPLICATION_MODAL);
        this.trx = trx;

        setSize(390, 540);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(UITheme.BG_CREAM);

        // Header Dialog
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(UITheme.SIDEBAR_DARK);
        top.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel title = new JLabel("Preview Struk Belanja");
        title.setFont(UITheme.FONT_H2);
        title.setForeground(Color.WHITE);
        top.add(title, BorderLayout.WEST);
        add(top, BorderLayout.NORTH);

        // Area Teks Struk Monospace
        receiptArea = new JTextArea();
        receiptArea.setEditable(false);
        receiptArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        receiptArea.setBackground(Color.WHITE);
        receiptArea.setForeground(UITheme.TEXT_DARK);
        receiptArea.setBorder(new EmptyBorder(14, 16, 14, 16));
        receiptArea.setText(buildReceiptText(trx, items));

        JScrollPane scroll = new JScrollPane(receiptArea);
        scroll.setBorder(BorderFactory.createEmptyBorder(8, 14, 4, 14));
        scroll.setOpaque(false);
        scroll.getViewport().setBackground(Color.WHITE);
        add(scroll, BorderLayout.CENTER);

        // Panel Tombol Aksi (Simpan .txt, Print, Tutup)
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        btnPanel.setBackground(UITheme.BG_CREAM);

        UITheme.PillButton btnSaveTxt = new UITheme.PillButton("Simpan .TXT", Color.WHITE, UITheme.PRIMARY_GREEN, UITheme.PRIMARY_GREEN, 16);
        UITheme.PillButton btnPrint = new UITheme.PillButton("Cetak Struk", UITheme.PRIMARY_GREEN, Color.WHITE, null, 16);
        UITheme.PillButton btnClose = new UITheme.PillButton("Tutup", UITheme.PILL_GRAY, UITheme.TEXT_DARK, null, 16);

        btnSaveTxt.addActionListener(e -> saveToTxt());
        btnPrint.addActionListener(e -> printReceipt());
        btnClose.addActionListener(e -> dispose());

        btnPanel.add(btnSaveTxt);
        btnPanel.add(btnPrint);
        btnPanel.add(btnClose);
        add(btnPanel, BorderLayout.SOUTH);
    }

    private String buildReceiptText(Models.Transaction t, List<Models.CartItem> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append("             WARUNG PINTAR              \n");
        sb.append("     Solusi Kasir & Stok UMKM Cerdas    \n");
        sb.append("========================================\n");
        sb.append(String.format("No. Nota : %s\n", t.notaId));
        sb.append(String.format("Waktu    : %s\n", t.dateTime));
        sb.append(String.format("Kasir    : @%s\n", t.cashier));
        sb.append("----------------------------------------\n");

        if (items != null && !items.isEmpty()) {
            for (Models.CartItem ci : items) {
                sb.append(String.format("%-24s\n", ci.product.name));
                sb.append(String.format("  %d x %-14s %15s\n",
                    ci.quantity,
                    UITheme.formatRp(ci.product.sellPrice),
                    UITheme.formatRp(ci.getSubtotal())));
            }
        } else {
            // Jika dibuka ulang dari halaman Riwayat Transaksi
            String[] parts = t.itemsSummary.split(", ");
            for (String part : parts) {
                sb.append(" - ").append(part).append("\n");
            }
        }

        sb.append("----------------------------------------\n");
        sb.append(String.format("%-22s %17s\n", "Subtotal", UITheme.formatRp(t.subtotal)));
        if (t.ppnApplied) {
            sb.append(String.format("%-22s %17s\n", "PPN (11%)", UITheme.formatRp(t.ppnAmount)));
        } else {
            sb.append(String.format("%-22s %17s\n", "PPN (11%)", "Nonaktif"));
        }
        sb.append("----------------------------------------\n");
        sb.append(String.format("%-22s %17s\n", "TOTAL BAYAR", UITheme.formatRp(t.grandTotal)));
        sb.append(String.format("%-22s %17s\n", "Metode Bayar", t.paymentMethod));

        if (t.paymentMethod.equalsIgnoreCase("Cash")) {
            sb.append(String.format("%-22s %17s\n", "Tunai Diterima", UITheme.formatRp(t.cashPaid)));
            sb.append(String.format("%-22s %17s\n", "Kembalian", UITheme.formatRp(t.changeAmount)));
        }
        sb.append("========================================\n");
        sb.append("   Terima kasih telah berbelanja di     \n");
        sb.append("             WarungPintar!              \n");
        sb.append("========================================\n");
        return sb.toString();
    }

    private void saveToTxt() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Struk Belanja (.txt)");
        chooser.setSelectedFile(new File("Struk_" + trx.notaId + ".txt"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
                pw.print(receiptArea.getText());
                JOptionPane.showMessageDialog(this, "Struk berhasil disimpan ke:\n" + file.getAbsolutePath(),
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Gagal menyimpan struk: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void printReceipt() {
        try {
            boolean done = receiptArea.print();
            if (done) {
                JOptionPane.showMessageDialog(this, "Perintah cetak berhasil dikirim.", "Cetak Struk", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, "Gagal mencetak struk: " + ex.getMessage(), "Error Print", JOptionPane.ERROR_MESSAGE);
        }
    }
}
