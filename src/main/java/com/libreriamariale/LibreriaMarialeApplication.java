package com.libreriamariale;

import com.libreriamariale.repository.ProveedorRepository;
import com.libreriamariale.service.AuthService;
import com.libreriamariale.service.ProductoService;
import com.libreriamariale.service.ReporteService;
import com.libreriamariale.service.VentaService;
import com.libreriamariale.ui.LoginFrame;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

@SpringBootApplication
public class LibreriaMarialeApplication {

    static {
        // Evita pantalla negra en Windows con drivers Direct3D / GPU híbrida
        System.setProperty("sun.java2d.d3d", "false");
        System.setProperty("sun.java2d.noddraw", "true");
        System.setProperty("java.awt.headless", "false");
    }

    public static void main(String[] args) {
        try {
            // CrossPlatform L&F respeta exactamente los colores de botones y alto contraste
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        // Mostrar ventana de carga inmediata mientras Spring Boot conecta a MySQL 8
        final JFrame[] splashRef = new JFrame[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                JFrame splash = createSplashFrame();
                splash.setVisible(true);
                splash.toFront();
                splashRef[0] = splash;
            });
        } catch (Exception ignored) {
        }

        try {
            ConfigurableApplicationContext ctx = new SpringApplicationBuilder(LibreriaMarialeApplication.class)
                    .web(WebApplicationType.NONE)
                    .headless(false)
                    .run(args);

            SwingUtilities.invokeLater(() -> {
                if (splashRef[0] != null) {
                    splashRef[0].dispose();
                }
                LoginFrame loginFrame = new LoginFrame(
                        ctx.getBean(AuthService.class),
                        ctx.getBean(ProductoService.class),
                        ctx.getBean(VentaService.class),
                        ctx.getBean(ReporteService.class),
                        ctx.getBean(ProveedorRepository.class)
                );
                loginFrame.setVisible(true);
                loginFrame.setAlwaysOnTop(true);
                loginFrame.toFront();
                loginFrame.requestFocus();
                loginFrame.setAlwaysOnTop(false);
            });
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> {
                if (splashRef[0] != null) {
                    splashRef[0].dispose();
                }
                JOptionPane.showMessageDialog(null,
                        "No se pudo iniciar Librería Mariale.\nVerifica que MySQL 8 esté en ejecución.\n\nDetalle: " + ex.getMessage(),
                        "Error al iniciar", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            });
        }
    }

    private static JFrame createSplashFrame() {
        JFrame f = new JFrame("Librería Mariale");
        f.setUndecorated(true);
        f.setSize(420, 190);
        f.setLocationRelativeTo(null);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(0x0C, 0x3B, 0x3A));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x7E, 0xD3, 0xC8), 2),
                new EmptyBorder(28, 28, 28, 28)));

        JLabel title = new JLabel("Librería Mariale");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sub = new JLabel("Conectando con MySQL 8 y cargando el sistema...");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        sub.setForeground(new Color(0xCB, 0xE4, 0xE2));
        sub.setBorder(new EmptyBorder(10, 0, 18, 0));
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);

        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        bar.setPreferredSize(new Dimension(320, 16));
        bar.setMaximumSize(new Dimension(320, 16));
        bar.setForeground(new Color(0x7E, 0xD3, 0xC8));
        bar.setBackground(new Color(0x07, 0x26, 0x25));
        bar.setBorderPainted(false);

        panel.add(title);
        panel.add(sub);
        panel.add(bar);
        f.setContentPane(panel);
        return f;
    }
}
