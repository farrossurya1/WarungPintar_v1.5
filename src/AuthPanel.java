import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;

/**
 * AuthPanel.java
 * Halaman Login (Masuk) dan Registrasi (Buat Akun Baru) dengan desain kartu putih
 * di atas latar split Hijau Hutan Gelap & Krim sesuai gambar referensi.
 * Validasi input dan pengecekan kredensial menggunakan logika percabangan NESTED IF.
 */
public class AuthPanel extends JPanel {

    public interface AuthListener {
        void onLoginSuccess(Models.User user);
    }

    private final DatabaseManager db;
    private final AuthListener listener;

    private boolean isRegisterMode = false;
    private UITheme.PillButton tabLoginBtn;
    private UITheme.PillButton tabRegisterBtn;
    private JTextField txtUsername;
    private JPanel emailContainer;
    private JTextField txtEmail;
    private JPasswordField txtPassword;
    private JLabel lblError;
    private UITheme.PillButton btnSubmit;

    public AuthPanel(DatabaseManager db, AuthListener listener) {
        this.db = db;
        this.listener = listener;
        setLayout(new GridBagLayout());
        initUI();
    }

    // Melukis latar belakang dua warna (Atas Hijau Tua, Bawah Krim) sesuai referensi
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int splitY = (int) (getHeight() * 0.34);
        g.setColor(UITheme.SIDEBAR_DARK);
        g.fillRect(0, 0, getWidth(), splitY);
        g.setColor(UITheme.BG_CREAM);
        g.fillRect(0, splitY, getWidth(), getHeight() - splitY);
    }

    private void initUI() {
        UITheme.RoundedPanel card = new UITheme.RoundedPanel(24, Color.WHITE, UITheme.BORDER_LIGHT);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(24, 32, 24, 32));
        card.setPreferredSize(new Dimension(410, 505));

        // 1. Logo WarungPintar
        UITheme.BrandLogoPanel logo = new UITheme.BrandLogoPanel(true);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(logo);
        card.add(Box.createVerticalStrut(10));

        // 2. Tab Switcher: Masuk | Buat Akun Baru
        UITheme.RoundedPanel tabWrapper = new UITheme.RoundedPanel(22, UITheme.PILL_GRAY, null);
        tabWrapper.setLayout(new GridLayout(1, 2, 4, 0));
        tabWrapper.setBorder(new EmptyBorder(3, 3, 3, 3));
        tabWrapper.setMaximumSize(new Dimension(350, 42));

        tabLoginBtn = new UITheme.PillButton("Masuk", UITheme.PRIMARY_GREEN, Color.WHITE, null, 20);
        tabRegisterBtn = new UITheme.PillButton("Buat Akun Baru", UITheme.PILL_GRAY, UITheme.TEXT_DARK, null, 20);

        tabLoginBtn.addActionListener(e -> switchMode(false));
        tabRegisterBtn.addActionListener(e -> switchMode(true));

        tabWrapper.add(tabLoginBtn);
        tabWrapper.add(tabRegisterBtn);
        card.add(tabWrapper);
        card.add(Box.createVerticalStrut(16));

        // 3. Field Username
        card.add(createFieldLabel("Username"));
        txtUsername = createStyledTextField();
        card.add(txtUsername);
        card.add(Box.createVerticalStrut(10));

        // 4. Field Email (Muncul saat mode Buat Akun Baru)
        emailContainer = new JPanel();
        emailContainer.setLayout(new BoxLayout(emailContainer, BoxLayout.Y_AXIS));
        emailContainer.setOpaque(false);
        emailContainer.add(createFieldLabel("Email (opsional)"));
        txtEmail = createStyledTextField();
        emailContainer.add(txtEmail);
        emailContainer.add(Box.createVerticalStrut(10));
        emailContainer.setVisible(false);
        card.add(emailContainer);

        // 5. Field Kata Sandi
        card.add(createFieldLabel("Kata Sandi"));
        txtPassword = new JPasswordField();
        styleInput(txtPassword);
        card.add(txtPassword);
        card.add(Box.createVerticalStrut(8));

        // 6. Pesan Validasi / Error
        lblError = new JLabel(" ");
        lblError.setFont(UITheme.FONT_SMALL);
        lblError.setForeground(UITheme.DANGER_RED);
        lblError.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(lblError);
        card.add(Box.createVerticalStrut(10));

        // 7. Tombol Submit Utama
        btnSubmit = new UITheme.PillButton("Masuk", UITheme.PRIMARY_GREEN, Color.WHITE, null, 18);
        btnSubmit.setMaximumSize(new Dimension(350, 44));
        btnSubmit.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnSubmit.addActionListener(e -> handleSubmit());
        card.add(btnSubmit);
        card.add(Box.createVerticalStrut(12));

        // 8. Footer Info
        JLabel footer = new JLabel("Data tersimpan otomatis secara lokal di perangkat Anda.");
        footer.setFont(UITheme.FONT_SMALL);
        footer.setForeground(UITheme.TEXT_MUTED);
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(footer);

        // Tekan Enter pada password langsung memproses login/registrasi
        txtPassword.addActionListener(e -> handleSubmit());

        add(card);
    }

    private JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UITheme.FONT_SMALL);
        lbl.setForeground(UITheme.TEXT_MUTED);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.setBorder(new EmptyBorder(0, 0, 4, 0));
        return lbl;
    }

    private JTextField createStyledTextField() {
        JTextField tf = new JTextField();
        styleInput(tf);
        return tf;
    }

    private void styleInput(JComponent comp) {
        comp.setFont(UITheme.FONT_BODY);
        comp.setMaximumSize(new Dimension(350, 38));
        comp.setPreferredSize(new Dimension(350, 38));
        comp.setAlignmentX(Component.LEFT_ALIGNMENT);
        comp.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(UITheme.BORDER_LIGHT, 1, true),
            new EmptyBorder(6, 12, 6, 12)
        ));
    }

    private void switchMode(boolean register) {
        this.isRegisterMode = register;
        lblError.setText(" ");
        if (register) {
            tabRegisterBtn.setColors(UITheme.PRIMARY_GREEN, Color.WHITE, null);
            tabLoginBtn.setColors(UITheme.PILL_GRAY, UITheme.TEXT_DARK, null);
            emailContainer.setVisible(true);
            btnSubmit.setText("Buat Akun");
        } else {
            tabLoginBtn.setColors(UITheme.PRIMARY_GREEN, Color.WHITE, null);
            tabRegisterBtn.setColors(UITheme.PILL_GRAY, UITheme.TEXT_DARK, null);
            emailContainer.setVisible(false);
            btnSubmit.setText("Masuk");
        }
        revalidate();
        repaint();
    }

    /**
     * Memproses Login atau Registrasi menggunakan logika percabangan NESTED IF
     * untuk memvalidasi input dan mengecek kredensial akun pengguna.
     */
    private void handleSubmit() {
        String username = txtUsername.getText().trim();
        String email = txtEmail.getText().trim();
        String password = new String(txtPassword.getPassword());

        // LEVEL 1 IF: Cek apakah mode Registrasi atau mode Login
        if (isRegisterMode) {
            // ================= ALUR REGISTRASI (NESTED IF) =================
            if (username.isEmpty() || password.trim().isEmpty()) {
                lblError.setText("Username dan kata sandi wajib diisi!");
            } else {
                // LEVEL 2 IF: Validasi panjang minimal username & password
                if (username.length() < 3) {
                    lblError.setText("Username minimal 3 karakter.");
                } else {
                    if (password.length() < 4) {
                        lblError.setText("Kata sandi minimal 4 karakter.");
                    } else {
                        // LEVEL 3 IF: Cek apakah username sudah terdaftar di database lokal
                        boolean exists = false;
                        for (Models.User u : db.getUsers()) {
                            if (u.username.equalsIgnoreCase(username)) {
                                exists = true;
                                break;
                            }
                        }

                        if (exists) {
                            lblError.setText("Username '" + username + "' sudah digunakan!");
                        } else {
                            // LEVEL 4 IF: Jika email diisi, pastikan formatnya valid
                            if (!email.isEmpty() && !email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                                lblError.setText("Format email tidak valid.");
                            } else {
                                Models.User newUser = new Models.User(username, email, password);
                                if (db.addUser(newUser)) {
                                    JOptionPane.showMessageDialog(this,
                                        "Akun '" + username + "' berhasil dibuat! Selamat datang di WarungPintar.",
                                        "Registrasi Berhasil", JOptionPane.INFORMATION_MESSAGE);
                                    txtPassword.setText("");
                                    listener.onLoginSuccess(newUser);
                                } else {
                                    lblError.setText("Akun gagal disimpan. Periksa izin folder aplikasi.");
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // ================= ALUR LOGIN (NESTED IF) =================
            if (username.isEmpty()) {
                lblError.setText("Silakan masukkan username Anda.");
            } else {
                // LEVEL 2 IF: Cek apakah kata sandi sudah diisi
                if (password.trim().isEmpty()) {
                    lblError.setText("Silakan masukkan kata sandi Anda.");
                } else {
                    // LEVEL 3 IF: Cari kecocokan username di dalam database
                    Models.User matchedUser = null;
                    for (Models.User u : db.getUsers()) {
                        if (u.username.equalsIgnoreCase(username)) {
                            matchedUser = u;
                            break;
                        }
                    }

                    if (matchedUser == null) {
                        lblError.setText("Akun tidak ditemukan. Silakan buat akun baru.");
                    } else {
                        // LEVEL 4 IF: Verifikasi kata sandi akun yang ditemukan
                        if (matchedUser.verifyPassword(password)) {
                            if (!matchedUser.isPasswordHash()) {
                                db.upgradeUserPassword(matchedUser, password);
                            }
                            lblError.setText(" ");
                            txtPassword.setText("");
                            listener.onLoginSuccess(matchedUser);
                        } else {
                            lblError.setText("Kata sandi salah! Periksa kembali sandi Anda.");
                        }
                    }
                }
            }
        }
    }
}
