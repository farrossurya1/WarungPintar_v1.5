# WarungPintar — Aplikasi Desktop Kasir & Manajemen Stok UMKM

**WarungPintar** adalah aplikasi desktop berbasis **Java Swing** murni (tanpa library eksternal yang rumit dan tanpa deklarasi `package`) yang dirancang khusus untuk membantu pelaku UMKM/warung kecil mengelola penjualan kasir, stok barang, riwayat transaksi, hingga laporan keuangan secara offline dan permanen.

---

## Struktur Proyek

```text
WarungPintar/
├── README.md
└── src/
    ├── Main.java               # Entry point utama aplikasi (JFrame & navigasi halaman)
    ├── Models.java             # Struktur data (User, Product, CartItem, Transaction, StockLog)
    ├── DatabaseManager.java    # Penyimpanan data lokal permanen berbasis file teks (.txt) & gambar
    ├── UITheme.java            # Palet warna, tipografi, komponen rounded, logo vektor, & grafik Graphics2D
    ├── AuthPanel.java          # Halaman Login & Registrasi dengan validasi logika nested if
    ├── ReceiptDialog.java      # Pop-up preview struk belanja, simpan ke .txt, dan cetak printer
    └── DashboardPanel.java     # Halaman utama (Kasir POS, Riwayat, Manajemen Stok, Laporan Keuangan)
```

---

## Fitur Utama

1. **Login & Registrasi (`AuthPanel.java`)**
   - Mendukung pembuatan akun baru dan masuk menggunakan akun terdaftar.
   - Validasi input dan verifikasi kredensial menggunakan percabangan **`nested if`** (if bersarang).
2. **Kasir / Point of Sale (`DashboardPanel.java`)**
   - Katalog produk visual dengan pencarian cepat dan filter kategori (*Semua, Makanan, Minuman, Dapur, Lainnya*).
   - Keranjang belanja otomatis dengan tombol tambah/kurang jumlah item dan pengurangan stok otomatis saat checkout.
   - Checkbox **PPN 11%** opsional.
   - Pilihan metode pembayaran: **Cash** (dilengkapi tombol nominal cepat & hitung kembalian otomatis), **QRIS**, dan **Bank**.
   - **Cetak Struk (`ReceiptDialog.java`)** dengan opsi simpan struk ke file `.txt` atau cetak langsung ke printer.
3. **Manajemen Stok (`DashboardPanel.java`)**
   - Daftar stok lengkap dengan indikator status (*Aman*, *Menipis*, *Habis*).
   - Fitur **Tambah Produk Baru** (Nama, Kategori, Harga Beli/Modal, Harga Jual, Stok Awal, dan **Upload Foto Produk** via `JFileChooser`).
   - Fitur **Barang Masuk / Restock** untuk menambah stok produk yang sudah ada serta tab **Log Pergerakan** stok.
4. **Laporan Keuangan (`DashboardPanel.java` & `UITheme.java`)**
   - Filter periode (*Semua, Hari ini, Bulan ini*).
   - Ringkasan **Laba Kotor (Omzet)**, **Laba Bersih** (Harga Jual dikurangi Harga Modal), Jumlah Transaksi, dan Rata-rata per Nota.
   - Grafik garis ganda berbasis **`Graphics2D`** bawaan Java Swing untuk memvisualisasikan tren Omzet dan Laba Bersih.
5. **Riwayat Transaksi (`DashboardPanel.java`)**
   - Tabel/daftar nota transaksi lengkap dengan pencarian nomor nota/barang, filter metode pembayaran, dan tombol **Lihat Struk**.
6. **Database Lokal Tanpa Server (`DatabaseManager.java`)**
   - Semua data tersimpan permanen di folder `data_warungpintar/` (`users.txt`, `products.txt`, `transactions.txt`, `stock_logs.txt`, dan folder `images/`) dan otomatis dimuat ulang saat aplikasi dibuka kembali.

---

## Cara Menjalankan Aplikasi

### 1. Melalui Terminal / Command Prompt (CMD)
Buka terminal di dalam folder `WarungPintar/`, lalu jalankan perintah berikut:

```bash
cd src
javac *.java
java Main
```

### 2. Melalui IDE (NetBeans / IntelliJ IDEA / VS Code)
1. Ekstrak file `WarungPintar-Java.zip`.
2. Buka folder proyek di IDE favorit Anda dan pastikan folder `src/` ditetapkan sebagai *Source Root* (tanpa sub-package).
3. Jalankan file **`Main.java`**.

---

## Akun Default untuk Pengujian
* **Username:** `admin`
* **Kata Sandi:** `123456`
