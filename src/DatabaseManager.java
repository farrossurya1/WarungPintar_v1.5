import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * DatabaseManager.java
 * Mengelola penyimpanan data lokal berbasis file teks (.txt) di folder "data_warungpintar".
 * Semua data (user, produk, foto produk, transaksi, log stok) disimpan secara permanen
 * dan otomatis dimuat kembali saat aplikasi dibuka ulang.
 */
public class DatabaseManager {

    private static final String DATA_DIR = "data_warungpintar";
    private static final String USERS_DIR = DATA_DIR + File.separator + "users";
    private static final String USERS_FILE = DATA_DIR + File.separator + "users.txt";
    private String activeUsername;
    private String accountDir;
    private String imgDir;
    private String productsFile;
    private String transactionsFile;
    private String logsFile;

    private final List<Models.User> users = new ArrayList<>();
    private final List<Models.Product> products = new ArrayList<>();
    private final List<Models.Transaction> transactions = new ArrayList<>();
    private final List<Models.StockLog> stockLogs = new ArrayList<>();

    public DatabaseManager() {
        initStorage();
        loadAll();
    }

    // Membuat folder penyimpanan jika belum ada
    private void initStorage() {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
            Files.createDirectories(Paths.get(USERS_DIR));
            Files.createDirectories(Paths.get(DATA_DIR, "images"));
        } catch (IOException e) {
            System.err.println("Gagal membuat direktori database lokal: " + e.getMessage());
        }
    }

    // Memuat seluruh data dari file lokal
    public void loadAll() {
        loadUsers();
    }

    public void setCurrentUser(String username) {
        if (username == null || username.trim().isEmpty()) {
            activeUsername = null;
            accountDir = null;
            imgDir = null;
            productsFile = null;
            transactionsFile = null;
            logsFile = null;
            products.clear();
            transactions.clear();
            stockLogs.clear();
            return;
        }

        activeUsername = username.trim();
        String accountKey = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(activeUsername.getBytes(StandardCharsets.UTF_8));
        accountDir = USERS_DIR + File.separator + accountKey;
        imgDir = accountDir + File.separator + "images";
        productsFile = accountDir + File.separator + "products.txt";
        transactionsFile = accountDir + File.separator + "transactions.txt";
        logsFile = accountDir + File.separator + "stock_logs.txt";

        try {
            Files.createDirectories(Paths.get(accountDir));
            Files.createDirectories(Paths.get(imgDir));
        } catch (IOException | SecurityException e) {
            System.err.println("Gagal membuat direktori akun: " + e.getMessage());
        }

        migrateLegacyData();
        loadProducts();
        loadTransactions();
        loadStockLogs();
    }

    private void migrateLegacyData() {
        if (!"admin".equalsIgnoreCase(activeUsername)) return;

        migrateLegacyFile(DATA_DIR + File.separator + "products.txt", productsFile);
        migrateLegacyFile(DATA_DIR + File.separator + "transactions.txt", transactionsFile);
        migrateLegacyFile(DATA_DIR + File.separator + "stock_logs.txt", logsFile);

        Path legacyImages = Paths.get(DATA_DIR, "images");
        if (!Files.isDirectory(legacyImages)) return;
        try (java.util.stream.Stream<Path> files = Files.list(legacyImages)) {
            Iterator<Path> iterator = files.iterator();
            while (iterator.hasNext()) {
                Path source = iterator.next();
                if (!Files.isRegularFile(source)) continue;
                Path destination = Paths.get(imgDir, source.getFileName().toString());
                if (!Files.exists(destination)) {
                    Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (IOException | SecurityException e) {
            System.err.println("Gagal memigrasikan gambar lama: " + e.getMessage());
        }
    }

    private void migrateLegacyFile(String sourceName, String destinationName) {
        if (sourceName == null || destinationName == null) return;
        Path source = Paths.get(sourceName);
        Path destination = Paths.get(destinationName);
        if (!Files.exists(source) || Files.exists(destination)) return;
        try {
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | SecurityException e) {
            System.err.println("Gagal memigrasikan data lama: " + e.getMessage());
        }
    }

    // =========================================================================
    // MANAJEMEN USER (LOGIN & REGISTRASI)
    // =========================================================================
    private void loadUsers() {
        users.clear();
        File file = new File(USERS_FILE);
        if (!file.exists()) {
            // Buat akun default agar langsung bisa dicoba saat presentasi
            users.add(new Models.User("admin", "admin@warungpintar.id", "123456"));
            users.add(new Models.User("nasi", "nasi@warungpintar.id", "123456"));
            saveUsers();
            return;
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                Models.User u = Models.User.fromRecord(line);
                if (u != null) users.add(u);
            }
        } catch (IOException e) {
            System.err.println("Error loadUsers: " + e.getMessage());
        }
    }

    public boolean saveUsers() {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(USERS_FILE), StandardCharsets.UTF_8))) {
            for (Models.User u : users) {
                pw.println(u.toRecord());
            }
            pw.flush();
            if (pw.checkError()) return false;
            return true;
        } catch (IOException | SecurityException e) {
            System.err.println("Error saveUsers: " + e.getMessage());
            return false;
        }
    }

    public List<Models.User> getUsers() {
        return users;
    }

    public boolean addUser(Models.User user) {
        users.add(user);
        if (saveUsers()) {
            return true;
        }
        users.remove(user);
        System.err.println("Registrasi dibatalkan karena data akun gagal disimpan.");
        return false;
    }

    public boolean upgradeUserPassword(Models.User user, String plainPassword) {
        user.upgradePasswordHash(plainPassword);
        if (saveUsers()) return true;
        System.err.println("Password lama tidak berhasil dimigrasikan ke format aman.");
        return false;
    }

    // =========================================================================
    // MANAJEMEN PRODUK & UPLOAD FOTO
    // =========================================================================
    private void loadProducts() {
        products.clear();
        if (productsFile == null) return;
        File file = new File(productsFile);
        if (!file.exists()) {
            // Seed data produk awal sesuai referensi gambar WarungPintar
            products.add(new Models.Product("PRD-001", "Nasi Rames Spesial", "Makanan", 7800, 12000, 18, "-"));
            products.add(new Models.Product("PRD-002", "Permen Buah", "Makanan", 800, 1000, 144, "-"));
            products.add(new Models.Product("PRD-003", "Beras Putih 5kg", "Dapur", 62000, 75000, 6, "-"));
            products.add(new Models.Product("PRD-004", "Sabun Mandi Cair", "Lainnya", 3400, 5000, 9, "-"));
            products.add(new Models.Product("PRD-005", "Es Teh Manis", "Minuman", 2500, 5000, 2, "-"));
            products.add(new Models.Product("PRD-006", "Kopi Susu Gula Aren", "Minuman", 6000, 10000, 15, "-"));
            saveProducts();
            return;
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                Models.Product p = Models.Product.fromRecord(line);
                if (p != null) products.add(p);
            }
        } catch (IOException e) {
            System.err.println("Error loadProducts: " + e.getMessage());
        }
    }

    public void saveProducts() {
        if (productsFile == null) return;
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(productsFile), StandardCharsets.UTF_8))) {
            for (Models.Product p : products) {
                pw.println(p.toRecord());
            }
        } catch (IOException e) {
            System.err.println("Error saveProducts: " + e.getMessage());
        }
    }

    public List<Models.Product> getProducts() {
        return products;
    }

    public void addProduct(Models.Product p) {
        products.add(p);
        saveProducts();
        addStockLog(new Models.StockLog(nowString(), p.name, "MASUK", p.stock, "Produk baru ditambahkan"));
    }

    public void deleteProduct(Models.Product p) {
        products.remove(p);
        saveProducts();
    }

    /**
     * Menyalin file gambar yang dipilih user dari JFileChooser ke folder lokal aplikasi
     * agar gambar tetap aman meskipun file asli dipindah/dihapus.
     */
    public String copyProductImage(File sourceFile) {
        if (sourceFile == null || !sourceFile.exists()) return "-";
        if (imgDir == null) return "-";
        try {
            String ext = "";
            String name = sourceFile.getName();
            int dot = name.lastIndexOf('.');
            if (dot > 0) ext = name.substring(dot);
            String newFileName = "img_" + System.currentTimeMillis() + ext;
            Path dest = Paths.get(imgDir, newFileName);
            Files.copy(sourceFile.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
            return dest.toString();
        } catch (IOException e) {
            return sourceFile.getAbsolutePath();
        }
    }

    // =========================================================================
    // MANAJEMEN TRANSAKSI & LAPORAN
    // =========================================================================
    private void loadTransactions() {
        transactions.clear();
        if (transactionsFile == null) return;
        File file = new File(transactionsFile);
        if (!file.exists()) {
            // Contoh transaksi awal agar grafik laporan langsung terlihat menarik
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            String today = sdf.format(new Date());
            transactions.add(new Models.Transaction(
                "5134513031", today + ", 09.15.10", activeUsername, "Nasi Rames Spesial x2, Permen Buah x2",
                26000, false, 0, 26000, 17200, 8800, "Cash", 30000, 4000
            ));
            transactions.add(new Models.Transaction(
                "4123940031", today + ", 11.30.40", activeUsername, "Beras Putih 5kg x1, Es Teh Manis x2",
                85000, false, 0, 85000, 67000, 18000, "QRIS", 85000, 0
            ));
            saveTransactions();
            return;
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                Models.Transaction t = Models.Transaction.fromRecord(line);
                if (t != null) transactions.add(t);
            }
        } catch (IOException e) {
            System.err.println("Error loadTransactions: " + e.getMessage());
        }
    }

    public void saveTransactions() {
        if (transactionsFile == null) return;
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(transactionsFile), StandardCharsets.UTF_8))) {
            for (Models.Transaction t : transactions) {
                pw.println(t.toRecord());
            }
        } catch (IOException e) {
            System.err.println("Error saveTransactions: " + e.getMessage());
        }
    }

    public List<Models.Transaction> getTransactions() {
        return transactions;
    }

    public void addTransaction(Models.Transaction t) {
        transactions.add(0, t); // Transaksi terbaru di paling atas
        saveTransactions();
    }

    // =========================================================================
    // LOG PERGERAKAN STOK
    // =========================================================================
    private void loadStockLogs() {
        stockLogs.clear();
        if (logsFile == null) return;
        File file = new File(logsFile);
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                Models.StockLog log = Models.StockLog.fromRecord(line);
                if (log != null) stockLogs.add(log);
            }
        } catch (IOException e) {
            System.err.println("Error loadStockLogs: " + e.getMessage());
        }
    }

    public void saveStockLogs() {
        if (logsFile == null) return;
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(logsFile), StandardCharsets.UTF_8))) {
            for (Models.StockLog log : stockLogs) {
                pw.println(log.toRecord());
            }
        } catch (IOException e) {
            System.err.println("Error saveStockLogs: " + e.getMessage());
        }
    }

    public List<Models.StockLog> getStockLogs() {
        return stockLogs;
    }

    public void addStockLog(Models.StockLog log) {
        stockLogs.add(0, log);
        saveStockLogs();
    }

    public static String nowString() {
        return new SimpleDateFormat("dd/MM/yyyy, HH.mm.ss").format(new Date());
    }
}
