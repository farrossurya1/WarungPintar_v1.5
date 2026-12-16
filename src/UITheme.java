import java.awt.*;
import java.awt.geom.*;
import java.io.File;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * UITheme.java
 * Mengatur palet warna, tipografi, komponen UI membulat (rounded),
 * pelukis vektor Logo WarungPintar, serta grafik laporan Graphics2D.
 */
public class UITheme {

    // =========================================================================
    // PALET WARNA REFERENSI WARUNGPINTAR
    // =========================================================================
    public static final Color SIDEBAR_DARK     = new Color(20, 59, 39);     // #143B27 Hijau Hutan Gelap
    public static final Color PRIMARY_GREEN    = new Color(30, 126, 78);    // #1E7E4E Hijau Utama
    public static final Color PRIMARY_HOVER    = new Color(24, 104, 64);    // #186840 Hijau Hover
    public static final Color SOFT_MINT        = new Color(226, 245, 230);  // #E2F5E6 Mint Lembut
    public static final Color ACCENT_ORANGE    = new Color(243, 146, 0);    // #F39200 Oranye Logo & Grafik Laba
    public static final Color BG_CREAM         = new Color(245, 246, 241);  // #F5F6F1 Latar Belakang Utama
    public static final Color CARD_WHITE       = Color.WHITE;
    public static final Color BORDER_LIGHT     = new Color(228, 231, 224);
    public static final Color PILL_GRAY        = new Color(238, 240, 235);
    public static final Color TEXT_DARK        = new Color(28, 36, 31);
    public static final Color TEXT_MUTED       = new Color(115, 125, 118);
    public static final Color WARN_BG          = new Color(254, 246, 216);
    public static final Color WARN_TEXT        = new Color(166, 112, 10);
    public static final Color DANGER_RED       = new Color(210, 55, 55);

    // =========================================================================
    // TIPOGRAFI
    // =========================================================================
    public static final Font FONT_TITLE   = new Font("SansSerif", Font.BOLD, 22);
    public static final Font FONT_H2      = new Font("SansSerif", Font.BOLD, 16);
    public static final Font FONT_H3      = new Font("SansSerif", Font.BOLD, 14);
    public static final Font FONT_BODY    = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BOLD    = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_SMALL   = new Font("SansSerif", Font.PLAIN, 11);

    // Formatter Rupiah Indonesia (Contoh: Rp12.000)
    public static String formatRp(double amount) {
        NumberFormat nf = NumberFormat.getInstance(new Locale("id", "ID"));
        nf.setMaximumFractionDigits(0);
        return "Rp" + nf.format(Math.round(amount));
    }

    // Memuat gambar produk atau membuat placeholder visual jika belum ada foto
    public static ImageIcon loadProductIcon(Models.Product p, int w, int h) {
        if (p != null && p.imagePath != null && !p.imagePath.equals("-")) {
            File f = new File(p.imagePath);
            if (f.exists()) {
                ImageIcon raw = new ImageIcon(p.imagePath);
                Image scaled = raw.getImage().getScaledInstance(w, h, Image.SCALE_SMOOTH);
                return new ImageIcon(scaled);
            }
        }
        // Buat ikon kategori bersih berbasis Graphics2D jika foto belum diunggah
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        String cat = (p != null && p.category != null) ? p.category : "Lainnya";
        Color bg = new Color(235, 243, 237);
        Color fg = PRIMARY_GREEN;
        String label = "BRG";

        if (cat.equalsIgnoreCase("Makanan")) {
            bg = new Color(255, 241, 224);
            fg = ACCENT_ORANGE;
            label = "MKN";
        } else if (cat.equalsIgnoreCase("Minuman")) {
            bg = new Color(224, 242, 254);
            fg = new Color(14, 116, 144);
            label = "MNM";
        } else if (cat.equalsIgnoreCase("Dapur")) {
            bg = new Color(243, 232, 255);
            fg = new Color(107, 33, 168);
            label = "DPR";
        }

        g2.setColor(bg);
        g2.fillRoundRect(0, 0, w, h, 14, 14);
        g2.setColor(fg);
        g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(11, w / 4)));
        FontMetrics fm = g2.getFontMetrics();
        int tx = (w - fm.stringWidth(label)) / 2;
        int ty = ((h - fm.getHeight()) / 2) + fm.getAscent();
        g2.drawString(label, tx, ty);
        g2.dispose();
        return new ImageIcon(img);
    }

    // =========================================================================
    // KOMPONEN 1: PANEL DENGAN SUDUT MEMBULAT (ROUNDED CARD)
    // =========================================================================
    public static class RoundedPanel extends JPanel {
        private int radius;
        private Color bgColor;
        private Color borderColor;

        public RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        public void setBgColor(Color c) {
            this.bgColor = c;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bgColor);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // =========================================================================
    // KOMPONEN 2: TOMBOL PIL / ROUNDED BUTTON
    // =========================================================================
    public static class PillButton extends JButton {
        private Color bg;
        private Color fg;
        private Color border;
        private int radius;

        public PillButton(String text, Color bg, Color fg, Color border, int radius) {
            super(text);
            this.bg = bg;
            this.fg = fg;
            this.border = border;
            this.radius = radius;
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setFont(FONT_BOLD);
            setForeground(fg);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 16, 8, 16));
        }

        public void setColors(Color bg, Color fg, Color border) {
            this.bg = bg;
            this.fg = fg;
            this.border = border;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = getModel().isPressed() ? bg.darker() : bg;
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (border != null) {
                g2.setColor(border);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // =========================================================================
    // KOMPONEN 3: LOGO VEKTOR "WP WarungPintar" (SESUAI GAMBAR REFERENSI 1)
    // =========================================================================
    public static class BrandLogoPanel extends JPanel {
        private final boolean showTagline;

        public BrandLogoPanel(boolean showTagline) {
            this.showTagline = showTagline;
            setOpaque(false);
            setPreferredSize(new Dimension(260, showTagline ? 115 : 85));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int cx = getWidth() / 2;

            // Gambar huruf 'W' hijau (kiri)
            g2.setStroke(new BasicStroke(7.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(PRIMARY_GREEN);
            Path2D wPath = new Path2D.Double();
            wPath.moveTo(cx - 42, 14);
            wPath.lineTo(cx - 28, 46);
            wPath.lineTo(cx - 14, 22);
            wPath.lineTo(cx, 46);
            wPath.lineTo(cx + 12, 22);
            g2.draw(wPath);

            // Gambar huruf 'P' oranye menyambung dari ujung W (kanan)
            g2.setColor(ACCENT_ORANGE);
            Path2D pPath = new Path2D.Double();
            pPath.moveTo(cx + 12, 22);
            pPath.curveTo(cx + 16, 12, cx + 42, 12, cx + 42, 26);
            pPath.curveTo(cx + 42, 38, cx + 18, 38, cx + 16, 38);
            pPath.lineTo(cx + 16, 52);
            g2.draw(pPath);

            // Teks "Warung" (Hijau) + "Pintar" (Oranye)
            Font brandFont = new Font("SansSerif", Font.BOLD, 22);
            g2.setFont(brandFont);
            FontMetrics fm = g2.getFontMetrics();
            String s1 = "Warung";
            String s2 = "Pintar";
            int totalW = fm.stringWidth(s1 + s2);
            int startX = cx - (totalW / 2);

            g2.setColor(SIDEBAR_DARK);
            g2.drawString(s1, startX, 78);
            g2.setColor(ACCENT_ORANGE);
            g2.drawString(s2, startX + fm.stringWidth(s1), 78);

            if (showTagline) {
                g2.setFont(FONT_SMALL);
                g2.setColor(TEXT_MUTED);
                String tag = "Kasir & stok untuk warung Anda";
                int tagW = g2.getFontMetrics().stringWidth(tag);
                g2.drawString(tag, cx - (tagW / 2), 98);
            }
            g2.dispose();
        }
    }

    // =========================================================================
    // KOMPONEN 4: GRAFIK OMZET & LABA (GRAPHICS2D - SESUAI REFERENSI GAMBAR 5)
    // =========================================================================
    public static class SalesChartPanel extends JPanel {
        private List<String> labels = new ArrayList<>();
        private List<Double> omzetValues = new ArrayList<>();
        private List<Double> labaValues = new ArrayList<>();

        public SalesChartPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(520, 230));
        }

        public void setChartData(List<String> labels, List<Double> omzetValues, List<Double> labaValues) {
            this.labels = labels;
            this.omzetValues = omzetValues;
            this.labaValues = labaValues;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int padLeft = 65;
            int padRight = 25;
            int padTop = 20;
            int padBottom = 35;
            int w = getWidth() - padLeft - padRight;
            int h = getHeight() - padTop - padBottom;

            if (w <= 0 || h <= 0) {
                g2.dispose();
                return;
            }

            double maxVal = 10000;
            for (Double v : omzetValues) if (v > maxVal) maxVal = v;
            maxVal = Math.ceil(maxVal / 10000.0) * 10000.0;

            // Garis grid horizontal & label sumbu Y
            g2.setFont(FONT_SMALL);
            int gridLines = 4;
            for (int i = 0; i <= gridLines; i++) {
                int y = padTop + h - (i * h / gridLines);
                g2.setColor(new Color(235, 238, 232));
                g2.drawLine(padLeft, y, padLeft + w, y);

                double val = (maxVal * i) / gridLines;
                String yLabel = (val >= 1000) ? ((int) (val / 1000) + "rb") : String.valueOf((int) val);
                g2.setColor(TEXT_MUTED);
                g2.drawString(yLabel, 10, y + 4);
            }

            if (labels.isEmpty()) {
                g2.setColor(TEXT_MUTED);
                g2.drawString("Belum ada data transaksi pada periode ini.", padLeft + 20, padTop + h / 2);
                g2.dispose();
                return;
            }

            int n = labels.size();
            int[] xPts = new int[n];
            int[] yOmzet = new int[n];
            int[] yLaba = new int[n];

            for (int i = 0; i < n; i++) {
                xPts[i] = (n == 1) ? (padLeft + w / 2) : (padLeft + (i * w / (n - 1)));
                yOmzet[i] = padTop + h - (int) ((omzetValues.get(i) / maxVal) * h);
                yLaba[i] = padTop + h - (int) ((labaValues.get(i) / maxVal) * h);

                // Label tanggal di sumbu X
                g2.setColor(TEXT_MUTED);
                String lbl = labels.get(i);
                int lw = g2.getFontMetrics().stringWidth(lbl);
                g2.drawString(lbl, xPts[i] - (lw / 2), padTop + h + 20);
            }

            // Gambar garis & titik Omzet (Hijau Utama)
            g2.setStroke(new BasicStroke(2.5f));
            g2.setColor(PRIMARY_GREEN);
            for (int i = 0; i < n - 1; i++) {
                g2.drawLine(xPts[i], yOmzet[i], xPts[i + 1], yOmzet[i + 1]);
            }
            for (int i = 0; i < n; i++) {
                g2.fillOval(xPts[i] - 4, yOmzet[i] - 4, 8, 8);
            }

            // Gambar garis & titik Laba Bersih (Oranye/Amber)
            g2.setColor(ACCENT_ORANGE);
            for (int i = 0; i < n - 1; i++) {
                g2.drawLine(xPts[i], yLaba[i], xPts[i + 1], yLaba[i + 1]);
            }
            for (int i = 0; i < n; i++) {
                g2.fillOval(xPts[i] - 4, yLaba[i] - 4, 8, 8);
            }

            g2.dispose();
        }
    }
}
