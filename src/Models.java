import java.io.Serializable;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.Base64;

/**
 * Models.java
 * Menyimpan seluruh struktur data (entitas) untuk aplikasi WarungPintar:
 * User, Product, CartItem, Transaction, dan StockLog.
 */
public class Models {

    // Helper untuk membersihkan karakter pemisah '|' agar tidak merusak format file database
    public static String clean(String text) {
        if (text == null) return "";
        return text.replace("|", "/").replace("\n", " ").replace("\r", " ").trim();
    }

    // =========================================================================
    // 1. MODEL USER (Akun Kasir / Pemilik Warung)
    // =========================================================================
    public static class User implements Serializable {
        public String username;
        public String email;
        public String password;
        private static final int PBKDF2_ITERATIONS = 120000;
        private static final int PBKDF2_KEY_LENGTH = 256;
        private static final SecureRandom RANDOM = new SecureRandom();

        public User(String username, String email, String password) {
            this.username = username;
            this.email = (email == null || email.trim().isEmpty()) ? "-" : email.trim();
            this.password = password;
        }

        public String toRecord() {
            if (!isPasswordHash(password)) {
                password = hashPassword(password);
            }
            return clean(username) + "|" + clean(email) + "|" + clean(password);
        }

        public static User fromRecord(String line) {
            String[] p = line.split("\\|", -1);
            if (p.length >= 3) {
                return new User(p[0], p[1], p[2]);
            }
            return null;
        }

        public boolean isPasswordHash() {
            return isPasswordHash(password);
        }

        public boolean verifyPassword(String input) {
            if (isPasswordHash(password)) {
                try {
                    String[] parts = password.split(":", -1);
                    if (parts.length != 4 || !"pbkdf2".equals(parts[0])) return false;

                    int iterations = Integer.parseInt(parts[1]);
                    byte[] salt = Base64.getDecoder().decode(parts[2]);
                    byte[] expected = Base64.getDecoder().decode(parts[3]);
                    byte[] actual = derivePassword(input, salt, iterations);
                    if (expected.length != actual.length) return false;

                    int difference = 0;
                    for (int i = 0; i < expected.length; i++) {
                        difference |= expected[i] ^ actual[i];
                    }
                    return difference == 0;
                } catch (Exception e) {
                    return false;
                }
            }
            return password.equals(input);
        }

        public void upgradePasswordHash(String plainPassword) {
            password = hashPassword(plainPassword);
        }

        private static boolean isPasswordHash(String value) {
            return value != null && value.startsWith("pbkdf2:");
        }

        public static String hashPassword(String plainPassword) {
            if (plainPassword == null) plainPassword = "";
            byte[] salt = new byte[16];
            RANDOM.nextBytes(salt);
            byte[] hash = derivePassword(plainPassword, salt, PBKDF2_ITERATIONS);
            return "pbkdf2:" + PBKDF2_ITERATIONS + ":" +
                   Base64.getEncoder().encodeToString(salt) + ":" +
                   Base64.getEncoder().encodeToString(hash);
        }

        private static byte[] derivePassword(String password, byte[] salt, int iterations) {
            try {
                PBEKeySpec spec = new PBEKeySpec(
                    password.toCharArray(),
                    salt,
                    iterations,
                    PBKDF2_KEY_LENGTH
                );
                try {
                    return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                        .generateSecret(spec)
                        .getEncoded();
                } finally {
                    spec.clearPassword();
                }
            } catch (Exception e) {
                throw new IllegalStateException("Gagal memproses kata sandi.", e);
            }
        }
    }

    // =========================================================================
    // 2. MODEL PRODUCT (Barang / Produk Warung)
    // =========================================================================
    public static class Product implements Serializable {
        public String id;
        public String name;
        public String category;
        public double buyPrice;   // Harga Beli (Modal)
        public double sellPrice;  // Harga Jual
        public int stock;
        public String imagePath;  // Path file foto produk di PC

        public Product(String id, String name, String category, double buyPrice, double sellPrice, int stock, String imagePath) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.buyPrice = buyPrice;
            this.sellPrice = sellPrice;
            this.stock = stock;
            this.imagePath = (imagePath == null || imagePath.trim().isEmpty()) ? "-" : imagePath.trim();
        }

        public String toRecord() {
            return clean(id) + "|" + clean(name) + "|" + clean(category) + "|" +
                   buyPrice + "|" + sellPrice + "|" + stock + "|" + clean(imagePath);
        }

        public static Product fromRecord(String line) {
            String[] p = line.split("\\|", -1);
            if (p.length >= 7) {
                try {
                    return new Product(
                        p[0],
                        p[1],
                        p[2],
                        Double.parseDouble(p[3]),
                        Double.parseDouble(p[4]),
                        Integer.parseInt(p[5]),
                        p[6]
                    );
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            return null;
        }
    }

    // =========================================================================
    // 3. MODEL CART ITEM (Item di Keranjang Belanja Kasir)
    // =========================================================================
    public static class CartItem {
        public Product product;
        public int quantity;

        public CartItem(Product product, int quantity) {
            this.product = product;
            this.quantity = quantity;
        }

        public double getSubtotal() {
            return product.sellPrice * quantity;
        }

        public double getTotalModal() {
            return product.buyPrice * quantity;
        }
    }

    // =========================================================================
    // 4. MODEL TRANSACTION (Riwayat Transaksi & Data Keuangan)
    // =========================================================================
    public static class Transaction implements Serializable {
        public String notaId;
        public String dateTime;      // Format: dd/MM/yyyy, HH.mm.ss
        public String cashier;
        public String itemsSummary;  // Contoh: "nasi x2, permen x2"
        public double subtotal;
        public boolean ppnApplied;
        public double ppnAmount;
        public double grandTotal;    // Omzet (Laba Kotor)
        public double totalCost;     // Total Modal Barang Terjual
        public double netProfit;     // Laba Bersih (grandTotal - ppnAmount - totalCost)
        public String paymentMethod; // Cash, QRIS, atau Bank
        public double cashPaid;
        public double changeAmount;

        public Transaction(String notaId, String dateTime, String cashier, String itemsSummary,
                           double subtotal, boolean ppnApplied, double ppnAmount,
                           double grandTotal, double totalCost, double netProfit,
                           String paymentMethod, double cashPaid, double changeAmount) {
            this.notaId = notaId;
            this.dateTime = dateTime;
            this.cashier = cashier;
            this.itemsSummary = itemsSummary;
            this.subtotal = subtotal;
            this.ppnApplied = ppnApplied;
            this.ppnAmount = ppnAmount;
            this.grandTotal = grandTotal;
            this.totalCost = totalCost;
            this.netProfit = netProfit;
            this.paymentMethod = paymentMethod;
            this.cashPaid = cashPaid;
            this.changeAmount = changeAmount;
        }

        public String toRecord() {
            return clean(notaId) + "|" + clean(dateTime) + "|" + clean(cashier) + "|" +
                   clean(itemsSummary) + "|" + subtotal + "|" + ppnApplied + "|" +
                   ppnAmount + "|" + grandTotal + "|" + totalCost + "|" +
                   netProfit + "|" + clean(paymentMethod) + "|" + cashPaid + "|" + changeAmount;
        }

        public static Transaction fromRecord(String line) {
            String[] p = line.split("\\|", -1);
            if (p.length >= 13) {
                try {
                    return new Transaction(
                        p[0], p[1], p[2], p[3],
                        Double.parseDouble(p[4]),
                        Boolean.parseBoolean(p[5]),
                        Double.parseDouble(p[6]),
                        Double.parseDouble(p[7]),
                        Double.parseDouble(p[8]),
                        Double.parseDouble(p[9]),
                        p[10],
                        Double.parseDouble(p[11]),
                        Double.parseDouble(p[12])
                    );
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            return null;
        }
    }

    // =========================================================================
    // 5. MODEL STOCK LOG (Catatan Pergerakan Stok Masuk / Keluar)
    // =========================================================================
    public static class StockLog implements Serializable {
        public String dateTime;
        public String productName;
        public String type;       // "MASUK" atau "KELUAR"
        public int quantity;
        public String note;

        public StockLog(String dateTime, String productName, String type, int quantity, String note) {
            this.dateTime = dateTime;
            this.productName = productName;
            this.type = type;
            this.quantity = quantity;
            this.note = note;
        }

        public String toRecord() {
            return clean(dateTime) + "|" + clean(productName) + "|" +
                   clean(type) + "|" + quantity + "|" + clean(note);
        }

        public static StockLog fromRecord(String line) {
            String[] p = line.split("\\|", -1);
            if (p.length >= 5) {
                try {
                    return new StockLog(p[0], p[1], p[2], Integer.parseInt(p[3]), p[4]);
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            return null;
        }
    }
}
