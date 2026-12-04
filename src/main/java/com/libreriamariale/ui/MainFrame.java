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
import java.awt.event.KeyEvent;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainFrame extends JFrame {

    private final UsuarioResponse user;
    private final AuthService authService;
    private final ProductoService productoService;
    private final VentaService ventaService;
    private final ReporteService reporteService;
    private final ProveedorRepository proveedorRepository;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);
    private final Map<String, RefreshablePanel> panels = new LinkedHashMap<>();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private String currentCard = "INICIO";

    private JPanel topContainer;
    private final Runnable themeListener = this::onThemeChanged;
    private final KeyEventDispatcher f2Dispatcher;

    public MainFrame(UsuarioResponse user, AuthService authService, ProductoService productoService,
                     VentaService ventaService, ReporteService reporteService,
                     ProveedorRepository proveedorRepository) {
        super("Librería Mariale – Sistema de Gestión de Ventas e Inventario");
        this.user = user;
        this.authService = authService;
        this.productoService = productoService;
        this.ventaService = ventaService;
        this.reporteService = reporteService;
        this.proveedorRepository = proveedorRepository;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 820);
        setMinimumSize(new Dimension(1024, 680));
        setLocationRelativeTo(null);

        initPanels();
        buildLayout();

        ThemeManager.addListener(themeListener);

        // Atajo global F2 para enfocar el buscador del módulo activo
        f2Dispatcher = e -> {
            if (e.getID() == KeyEvent.KEY_PRESSED && e.getKeyCode() == KeyEvent.VK_F2 && isActive()) {
                RefreshablePanel active = panels.get(currentCard);
                if (active != null && active.getSearchField() != null) {
                    active.getSearchField().requestFocusInWindow();
                    active.getSearchField().selectAll();
                    return true;
                }
            }
            return false;
        };
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(f2Dispatcher);

        switchTo("INICIO");
    }

    @Override
    public void dispose() {
        ThemeManager.removeListener(themeListener);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(f2Dispatcher);
        super.dispose();
    }

    private void initPanels() {
        boolean owner = user.rol() == Rol.PROPIETARIA;

        DashboardPanel dashboard = new DashboardPanel(user, reporteService, productoService, proveedorRepository, this::switchTo);
        panels.put("INICIO", dashboard);
        cardContainer.add(dashboard, "INICIO");

        if (owner) {
            ProductosPanel productos = new ProductosPanel(productoService, proveedorRepository);
            panels.put("PRODUCTOS", productos);
            cardContainer.add(productos, "PRODUCTOS");
        }

        VentasPanel ventas = new VentasPanel(user, productoService, ventaService, () -> {
            // Al completar venta, los demás módulos se refrescarán al abrirse
        });
        panels.put("VENTAS", ventas);
        cardContainer.add(ventas, "VENTAS");

        InventarioPanel inventario = new InventarioPanel(user, productoService, proveedorRepository);
        panels.put("INVENTARIO", inventario);
        cardContainer.add(inventario, "INVENTARIO");

        if (owner) {
            ReportesPanel reportes = new ReportesPanel(reporteService);
            panels.put("REPORTES", reportes);
            cardContainer.add(reportes, "REPORTES");
        }
    }

    private void buildLayout() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemeManager.bgCanvas());

        topContainer = new JPanel();
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));
        rebuildHeader();

        root.add(topContainer, BorderLayout.NORTH);
        root.add(cardContainer, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(ThemeManager.bgSurface());
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeManager.border()),
                new EmptyBorder(8, 22, 8, 22)));
        JLabel fLbl = new JLabel("Librería Mariale · Arequipa · Sistema de Gestión de Ventas e Inventario (Escritorio Local)");
        fLbl.setFont(ThemeManager.small());
        fLbl.setForeground(ThemeManager.textSecondary());
        footer.add(fLbl, BorderLayout.WEST);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void rebuildHeader() {
        topContainer.removeAll();
        navButtons.clear();

        topContainer.add(UiComponents.createAccessibilityBar(this));

        // Barra principal teal
        JPanel navBar = new JPanel(new BorderLayout(14, 0));
        navBar.setBackground(ThemeManager.bgHeader());
        navBar.setBorder(new EmptyBorder(10, 20, 10, 20));

        // Marca
        JPanel brand = new JPanel();
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setOpaque(false);
        JLabel bTitle = new JLabel("Librería Mariale");
        bTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        bTitle.setForeground(Color.WHITE);
        JLabel bSub = new JLabel("Sistema de Gestión de Ventas e Inventario");
        bSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        bSub.setForeground(new Color(0xCB, 0xE4, 0xE2));
        brand.add(bTitle);
        brand.add(bSub);
        navBar.add(brand, BorderLayout.WEST);

        // Pestañas según rol
        JPanel navTabs = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        navTabs.setOpaque(false);
        boolean owner = user.rol() == Rol.PROPIETARIA;
        addNavTab(navTabs, "INICIO", "🏠 Inicio");
        if (owner) addNavTab(navTabs, "PRODUCTOS", "📦 Productos");
        addNavTab(navTabs, "VENTAS", "🛒 Ventas");
        addNavTab(navTabs, "INVENTARIO", "📋 Inventario");
        if (owner) addNavTab(navTabs, "REPORTES", "📊 Reportes");
        navBar.add(navTabs, BorderLayout.CENTER);

        // Usuario y cerrar sesión
        JPanel uRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        uRight.setOpaque(false);
        JPanel uText = new JPanel();
        uText.setLayout(new BoxLayout(uText, BoxLayout.Y_AXIS));
        uText.setOpaque(false);
        JLabel uName = new JLabel("Hola, " + user.nombreCompleto());
        uName.setFont(ThemeManager.smallBold());
        uName.setForeground(Color.WHITE);
        JLabel uRole = new JLabel(owner ? "Propietaria" : "Empleado");
        uRole.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        uRole.setForeground(new Color(0xCB, 0xE4, 0xE2));
        uText.add(uName);
        uText.add(uRole);

        JButton btnLogout = new JButton("Cerrar sesión");
        btnLogout.setFocusPainted(false);
        btnLogout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnLogout.setFont(ThemeManager.smallBold());
        btnLogout.setOpaque(true);
        btnLogout.setBackground(new Color(0x16, 0x52, 0x50));
        btnLogout.setForeground(Color.WHITE);
        btnLogout.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x7E, 0xD3, 0xC8), 1),
                new EmptyBorder(9, 14, 9, 14)));
        btnLogout.addActionListener(e -> logout());

        uRight.add(uText);
        uRight.add(btnLogout);
        navBar.add(uRight, BorderLayout.EAST);

        topContainer.add(navBar);

        // Subbarra contextual
        JPanel subBar = new JPanel(new BorderLayout());
        subBar.setBackground(ThemeManager.bgSurface());
        subBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeManager.border()),
                new EmptyBorder(7, 22, 7, 22)));
        JLabel subLeft = new JLabel("● Hola, " + user.nombreCompleto() + " / " + (owner ? "Propietaria" : "Empleado"));
        subLeft.setFont(ThemeManager.smallBold());
        subLeft.setForeground(ThemeManager.textSecondary());
        JLabel subRight = new JLabel("● " + UiComponents.todayLong() + " · Tu librería, bajo control");
        subRight.setFont(ThemeManager.small());
        subRight.setForeground(ThemeManager.textSecondary());
        subBar.add(subLeft, BorderLayout.WEST);
        subBar.add(subRight, BorderLayout.EAST);
        topContainer.add(subBar);

        updateNavHighlight();
        topContainer.revalidate();
        topContainer.repaint();
    }

    private void addNavTab(JPanel parent, String key, String label) {
        JButton btn = new JButton(label);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFont(ThemeManager.bodyBold());
        btn.setOpaque(true);
        btn.addActionListener(e -> switchTo(key));
        navButtons.put(key, btn);
        parent.add(btn);
    }

    private void updateNavHighlight() {
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(currentCard);
            JButton btn = entry.getValue();
            btn.setBackground(active ? ThemeManager.bgHeaderActive() : ThemeManager.bgHeader());
            btn.setForeground(Color.WHITE);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, active ? 3 : 0, 0, ThemeManager.accentTeal()),
                    new EmptyBorder(9, 14, active ? 6 : 9, 14)));
        }
    }

    public void switchTo(String cardKey) {
        if (!panels.containsKey(cardKey)) {
            return;
        }
        currentCard = cardKey;
        updateNavHighlight();
        panels.get(cardKey).refresh();
        cardLayout.show(cardContainer, cardKey);
    }

    private void onThemeChanged() {
        rebuildHeader();
        for (RefreshablePanel p : panels.values()) {
            p.refresh();
        }
        revalidate();
        repaint();
    }

    private void logout() {
        dispose();
        LoginFrame login = new LoginFrame(authService, productoService, ventaService, reporteService, proveedorRepository);
        login.setVisible(true);
    }
}
