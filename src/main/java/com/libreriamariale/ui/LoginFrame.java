package com.libreriamariale.ui;

import com.libreriamariale.dto.UsuarioResponse;
import com.libreriamariale.model.Rol;
import com.libreriamariale.repository.ProveedorRepository;
import com.libreriamariale.service.AuthService;
import com.libreriamariale.service.ProductoService;
import com.libreriamariale.service.ReporteService;
import com.libreriamariale.service.VentaService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class LoginFrame extends JFrame {

    private final AuthService authService;
    private final ProductoService productoService;
    private final VentaService ventaService;
    private final ReporteService reporteService;
    private final ProveedorRepository proveedorRepository;

    private Rol selectedRole = Rol.PROPIETARIA;
    private final Runnable themeListener = this::buildUi;

    public LoginFrame(AuthService authService, ProductoService productoService,
                      VentaService ventaService, ReporteService reporteService,
                      ProveedorRepository proveedorRepository) {
        super("Librería Mariale – Iniciar sesión");
        this.authService = authService;
        this.productoService = productoService;
        this.ventaService = ventaService;
        this.reporteService = reporteService;
        this.proveedorRepository = proveedorRepository;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(620, 740);
        setMinimumSize(new Dimension(540, 660));
        setLocationRelativeTo(null);

        ThemeManager.addListener(themeListener);
        buildUi();
    }

    @Override
    public void dispose() {
        ThemeManager.removeListener(themeListener);
        super.dispose();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemeManager.bgCanvas());

        root.add(UiComponents.createAccessibilityBar(this), BorderLayout.NORTH);

        JPanel centerWrap = new JPanel(new GridBagLayout());
        centerWrap.setBackground(ThemeManager.bgCanvas());
        centerWrap.setBorder(new EmptyBorder(18, 24, 24, 24));

        UiComponents.RoundedPanel card = new UiComponents.RoundedPanel(18, ThemeManager.bgSurface(), ThemeManager.border());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(26, 28, 26, 28));
        card.setPreferredSize(new Dimension(480, 570));

        // Logo + título
        JLabel logo = new JLabel("LM", SwingConstants.CENTER);
        logo.setOpaque(true);
        logo.setBackground(ThemeManager.bgHeader());
        logo.setForeground(Color.WHITE);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 24));
        logo.setPreferredSize(new Dimension(64, 64));
        logo.setMaximumSize(new Dimension(64, 64));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Librería Mariale");
        title.setFont(ThemeManager.title());
        title.setForeground(ThemeManager.textPrimary());
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setBorder(new EmptyBorder(10, 0, 2, 0));

        JLabel sub = new JLabel("Sistema de Gestión de Ventas e Inventario");
        sub.setFont(ThemeManager.small());
        sub.setForeground(ThemeManager.textSecondary());
        sub.setAlignmentX(Component.CENTER_ALIGNMENT);
        sub.setBorder(new EmptyBorder(0, 0, 18, 0));

        card.add(logo);
        card.add(title);
        card.add(sub);

        // Mensaje de error
        JLabel errorLbl = new JLabel("");
        errorLbl.setFont(ThemeManager.smallBold());
        errorLbl.setForeground(ThemeManager.dangerText());
        errorLbl.setOpaque(true);
        errorLbl.setBackground(ThemeManager.dangerBg());
        errorLbl.setBorder(new EmptyBorder(10, 12, 10, 12));
        errorLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        errorLbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        errorLbl.setVisible(false);
        card.add(errorLbl);
        card.add(Box.createVerticalStrut(10));

        // Selector de rol
        JLabel rolLbl = new JLabel("Selecciona tu rol de acceso");
        rolLbl.setFont(ThemeManager.smallBold());
        rolLbl.setForeground(ThemeManager.textPrimary());
        rolLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(rolLbl);
        card.add(Box.createVerticalStrut(6));

        JPanel roleRow = new JPanel(new GridLayout(1, 2, 10, 0));
        roleRow.setOpaque(false);
        roleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));

        JButton btnProp = UiComponents.button("Propietaria",
                selectedRole == Rol.PROPIETARIA ? UiComponents.ButtonVariant.PRIMARY : UiComponents.ButtonVariant.SECONDARY);
        JButton btnEmp = UiComponents.button("Empleado",
                selectedRole == Rol.EMPLEADO ? UiComponents.ButtonVariant.PRIMARY : UiComponents.ButtonVariant.SECONDARY);
        roleRow.add(btnProp);
        roleRow.add(btnEmp);
        card.add(roleRow);
        card.add(Box.createVerticalStrut(14));

        // Usuario
        JLabel uLbl = new JLabel("Usuario");
        uLbl.setFont(ThemeManager.smallBold());
        uLbl.setForeground(ThemeManager.textPrimary());
        uLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        JTextField tfUser = UiComponents.textField("Ej. beatriz");
        tfUser.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        card.add(uLbl);
        card.add(Box.createVerticalStrut(4));
        card.add(tfUser);
        card.add(Box.createVerticalStrut(12));

        // Contraseña + Mostrar
        JLabel pLbl = new JLabel("Contraseña");
        pLbl.setFont(ThemeManager.smallBold());
        pLbl.setForeground(ThemeManager.textPrimary());
        pLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(pLbl);
        card.add(Box.createVerticalStrut(4));

        JPanel passRow = new JPanel(new BorderLayout(8, 0));
        passRow.setOpaque(false);
        passRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        JPasswordField pfPass = UiComponents.passwordField();
        char defaultEcho = pfPass.getEchoChar();
        JButton btnShow = UiComponents.button("Mostrar", UiComponents.ButtonVariant.SECONDARY);
        btnShow.setPreferredSize(new Dimension(100, 44));
        btnShow.addActionListener(e -> {
            if (pfPass.getEchoChar() == 0) {
                pfPass.setEchoChar(defaultEcho);
                btnShow.setText("Mostrar");
            } else {
                pfPass.setEchoChar((char) 0);
                btnShow.setText("Ocultar");
            }
        });
        passRow.add(pfPass, BorderLayout.CENTER);
        passRow.add(btnShow, BorderLayout.EAST);
        card.add(passRow);
        card.add(Box.createVerticalStrut(18));

        // Botón entrar
        JButton btnEnter = UiComponents.button("Entrar al sistema", UiComponents.ButtonVariant.PRIMARY);
        btnEnter.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnEnter.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        card.add(btnEnter);
        card.add(Box.createVerticalStrut(16));

        // Acceso rápido
        JLabel qLbl = new JLabel("Acceso rápido:");
        qLbl.setFont(ThemeManager.smallBold());
        qLbl.setForeground(ThemeManager.textSecondary());
        qLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(qLbl);
        card.add(Box.createVerticalStrut(6));

        JPanel quickRow = new JPanel(new GridLayout(1, 2, 8, 0));
        quickRow.setOpaque(false);
        quickRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        JButton fillOwner = UiComponents.button("beatriz / admin", UiComponents.ButtonVariant.SECONDARY);
        JButton fillEmp = UiComponents.button("empleado / ventas", UiComponents.ButtonVariant.SECONDARY);
        quickRow.add(fillOwner);
        quickRow.add(fillEmp);
        card.add(quickRow);

        Runnable updateRoleBtns = () -> {
            UiComponents.styleButton(btnProp, selectedRole == Rol.PROPIETARIA ? UiComponents.ButtonVariant.PRIMARY : UiComponents.ButtonVariant.SECONDARY);
            UiComponents.styleButton(btnEmp, selectedRole == Rol.EMPLEADO ? UiComponents.ButtonVariant.PRIMARY : UiComponents.ButtonVariant.SECONDARY);
            errorLbl.setVisible(false);
        };
        btnProp.addActionListener(e -> { selectedRole = Rol.PROPIETARIA; updateRoleBtns.run(); });
        btnEmp.addActionListener(e -> { selectedRole = Rol.EMPLEADO; updateRoleBtns.run(); });

        fillOwner.addActionListener(e -> {
            selectedRole = Rol.PROPIETARIA;
            updateRoleBtns.run();
            tfUser.setText("beatriz");
            pfPass.setText("admin");
        });
        fillEmp.addActionListener(e -> {
            selectedRole = Rol.EMPLEADO;
            updateRoleBtns.run();
            tfUser.setText("empleado");
            pfPass.setText("ventas");
        });

        Runnable doLogin = () -> {
            errorLbl.setVisible(false);
            try {
                UsuarioResponse user = authService.autenticar(
                        tfUser.getText(), new String(pfPass.getPassword()), selectedRole);
                dispose();
                MainFrame mainFrame = new MainFrame(
                        user, authService, productoService, ventaService, reporteService, proveedorRepository);
                mainFrame.setVisible(true);
            } catch (Exception ex) {
                errorLbl.setText("<html>" + ex.getMessage() + "</html>");
                errorLbl.setVisible(true);
            }
        };

        btnEnter.addActionListener(e -> doLogin.run());
        pfPass.addActionListener(e -> doLogin.run());
        tfUser.addActionListener(e -> pfPass.requestFocusInWindow());

        centerWrap.add(card);
        root.add(centerWrap, BorderLayout.CENTER);

        setContentPane(root);
        revalidate();
        repaint();
    }
}
