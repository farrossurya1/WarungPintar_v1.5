import java.awt.*;
import javax.swing.*;

/**
 * Main.java
 * Entry point utama aplikasi desktop "WarungPintar".
 * Mengatur JFrame utama, inisialisasi DatabaseManager lokal, dan perpindahan
 * halaman antara AuthPanel (Login/Registrasi) dan DashboardPanel.
 */
public class Main {

    public static void main(String[] args) {
        // Pastikan tampilan UI berjalan pada Event Dispatch Thread (EDT) Swing
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            JFrame frame = new JFrame("WarungPintar - Sistem Kasir & Manajemen Stok UMKM");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1240, 760);
            frame.setMinimumSize(new Dimension(1024, 660));
            frame.setLocationRelativeTo(null);

            // Inisialisasi penyimpanan lokal berbasis file teks
            DatabaseManager db = new DatabaseManager();

            CardLayout rootCards = new CardLayout();
            JPanel rootContainer = new JPanel(rootCards);

            // Layar 1: Login & Registrasi
            AuthPanel authPanel = new AuthPanel(db, loggedInUser -> {
                db.setCurrentUser(loggedInUser.username);
                DashboardPanel dashboard = new DashboardPanel(db, loggedInUser, () -> {
                    db.setCurrentUser(null);
                    rootCards.show(rootContainer, "AUTH");
                });
                rootContainer.add(dashboard, "DASHBOARD");
                rootCards.show(rootContainer, "DASHBOARD");
            });

            rootContainer.add(authPanel, "AUTH");
            rootCards.show(rootContainer, "AUTH");

            frame.setContentPane(rootContainer);
            frame.setVisible(true);
        });
    }
}
