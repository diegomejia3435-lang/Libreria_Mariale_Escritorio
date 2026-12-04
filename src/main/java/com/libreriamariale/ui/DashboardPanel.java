package com.libreriamariale.ui;

import com.libreriamariale.dto.DashboardResponse;
import com.libreriamariale.dto.ProductoResponse;
import com.libreriamariale.dto.UsuarioResponse;
import com.libreriamariale.dto.VentaResponse;
import com.libreriamariale.model.Rol;
import com.libreriamariale.repository.ProveedorRepository;
import com.libreriamariale.service.ProductoService;
import com.libreriamariale.service.ReporteService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

public class DashboardPanel extends JPanel implements RefreshablePanel {

    private final UsuarioResponse user;
    private final ReporteService reporteService;
    private final ProductoService productoService;
    private final ProveedorRepository proveedorRepository;
    private final Consumer<String> navigator;

    public DashboardPanel(UsuarioResponse user, ReporteService reporteService,
                          ProductoService productoService, ProveedorRepository proveedorRepository,
                          Consumer<String> navigator) {
        this.user = user;
        this.reporteService = reporteService;
        this.productoService = productoService;
        this.proveedorRepository = proveedorRepository;
        this.navigator = navigator;
        setLayout(new BorderLayout());
        setBackground(ThemeManager.bgCanvas());
        refresh();
    }

    @Override
    public void refresh() {
        removeAll();
        setBackground(ThemeManager.bgCanvas());

        boolean owner = user.rol() == Rol.PROPIETARIA;
        DashboardResponse data = reporteService.obtenerDashboard(owner);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(ThemeManager.bgCanvas());
        content.setBorder(new EmptyBorder(20, 24, 24, 24));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel hLeft = new JPanel();
        hLeft.setLayout(new BoxLayout(hLeft, BoxLayout.Y_AXIS));
        hLeft.setOpaque(false);
        JLabel title = new JLabel(owner ? "Resumen del negocio" : "Inicio de mostrador");
        title.setFont(ThemeManager.title());
        title.setForeground(ThemeManager.textPrimary());
        JLabel sub = new JLabel(owner
                ? "Todo lo que necesitas saber de tu librería en un solo vistazo."
                : "Acceso operativo para atención rápida al cliente y consulta de inventario.");
        sub.setFont(ThemeManager.small());
        sub.setForeground(ThemeManager.textSecondary());
        hLeft.add(title);
        hLeft.add(sub);

        JLabel dateLbl = new JLabel("" + UiComponents.todayLong());
        dateLbl.setFont(ThemeManager.smallBold());
        dateLbl.setForeground(ThemeManager.textPrimary());
        header.add(hLeft, BorderLayout.WEST);
        header.add(dateLbl, BorderLayout.EAST);
        content.add(header);
        content.add(Box.createVerticalStrut(14));

        // Banner de alerta crítica para Propietaria
        if (owner && data.productosCriticos() > 0) {
            UiComponents.RoundedPanel alertBanner = new UiComponents.RoundedPanel(
                    12, ThemeManager.warningBg(), ThemeManager.warningText());
            alertBanner.setLayout(new BorderLayout(12, 0));
            alertBanner.setBorder(new EmptyBorder(12, 16, 12, 16));
            alertBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
            alertBanner.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel alertTxt = new JLabel("[!] Alerta de reposición: Tienes " + data.productosCriticos()
                    + " productos con 4 unidades o menos (" + data.productosAgotados() + " agotados y "
                    + data.productosBajoStock() + " en bajo stock).");
            alertTxt.setFont(ThemeManager.bodyBold());
            alertTxt.setForeground(ThemeManager.warningText());

            JButton btnVerRep = UiComponents.button("Ver productos por reponer", UiComponents.ButtonVariant.PRIMARY);
            btnVerRep.addActionListener(e -> ProductDialogs.showProductosPorReponer(
                    SwingUtilities.getWindowAncestor(this), productoService, proveedorRepository, this::refresh));

            alertBanner.add(alertTxt, BorderLayout.CENTER);
            alertBanner.add(btnVerRep, BorderLayout.EAST);
            content.add(alertBanner);
            content.add(Box.createVerticalStrut(14));
        }

        // KPI Grid
        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 126));
        kpiGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        if (owner) {
            kpiGrid.add(UiComponents.kpiCard("Productos registrados", String.valueOf(data.totalProductos()), "En tu catálogo activo", ThemeManager.textPrimary()));
            kpiGrid.add(UiComponents.kpiCard("Ventas de hoy", UiComponents.money(data.ventasHoyMonto()), data.ventasHoyCantidad() + " ventas registradas hoy", ThemeManager.primary()));
            kpiGrid.add(UiComponents.kpiCard("Stock crítico (≤ 4)", String.valueOf(data.productosCriticos()), data.productosBajoStock() + " bajo stock · " + data.productosAgotados() + " agotados", ThemeManager.warningText()));
            kpiGrid.add(UiComponents.kpiCard("Unidades en inventario", String.valueOf(data.unidadesDisponibles()), "Disponibles en la librería", ThemeManager.successText()));
        } else {
            kpiGrid.add(UiComponents.kpiCard("Ventas realizadas hoy", String.valueOf(data.ventasHoyCantidad()), "Operaciones completadas", ThemeManager.primary()));
            kpiGrid.add(UiComponents.kpiCard("Productos en catálogo", String.valueOf(data.totalProductos()), "Disponibles para consulta", ThemeManager.textPrimary()));
            kpiGrid.add(UiComponents.kpiCard("Stock crítico (≤ 4)", String.valueOf(data.productosCriticos()), data.productosBajoStock() + " bajo stock · " + data.productosAgotados() + " agotados", ThemeManager.warningText()));
            kpiGrid.add(UiComponents.kpiCard("Unidades en tienda", String.valueOf(data.unidadesDisponibles()), "Actualizado automáticamente", ThemeManager.successText()));
        }
        content.add(kpiGrid);
        content.add(Box.createVerticalStrut(16));

        // Banner CTA rápida
        UiComponents.RoundedPanel cta = new UiComponents.RoundedPanel(12, ThemeManager.primarySoft(), ThemeManager.primary());
        cta.setLayout(new BorderLayout(12, 0));
        cta.setBorder(new EmptyBorder(14, 18, 14, 18));
        cta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        cta.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel ctaLbl = new JLabel(owner
                ? "<html><b>¿Lista para registrar una nueva venta?</b><br>Registra ventas en 3 pasos y tu inventario se actualiza automáticamente.</html>"
                : "<html><b>Operación de mostrador</b><br>Registra ventas con Efectivo o Yape y verifica existencias y ubicación en estantes.</html>");
        ctaLbl.setFont(ThemeManager.body());
        ctaLbl.setForeground(ThemeManager.textPrimary());

        JPanel ctaBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        ctaBtns.setOpaque(false);
        JButton btnInv = UiComponents.button("Ver inventario", UiComponents.ButtonVariant.SECONDARY);
        JButton btnVenta = UiComponents.button("+ Registrar venta", UiComponents.ButtonVariant.PRIMARY);
        btnInv.addActionListener(e -> navigator.accept("INVENTARIO"));
        btnVenta.addActionListener(e -> navigator.accept("VENTAS"));
        ctaBtns.add(btnInv);
        ctaBtns.add(btnVenta);

        cta.add(ctaLbl, BorderLayout.CENTER);
        cta.add(ctaBtns, BorderLayout.EAST);
        content.add(cta);
        content.add(Box.createVerticalStrut(16));

        if (!owner) {
            UiComponents.RoundedPanel noteBox = new UiComponents.RoundedPanel(10, ThemeManager.bgSubtle(), ThemeManager.borderStrong());
            noteBox.setLayout(new BorderLayout());
            noteBox.setBorder(new EmptyBorder(10, 14, 10, 14));
            noteBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
            noteBox.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel noteLbl = new JLabel("[i] La gestión del catálogo, costos de compra, reposición y reportes financieros están reservados para la propietaria.");
            noteLbl.setFont(ThemeManager.smallBold());
            noteLbl.setForeground(ThemeManager.textPrimary());
            noteBox.add(noteLbl, BorderLayout.CENTER);
            content.add(noteBox);
            content.add(Box.createVerticalStrut(16));
        }

        // Tabla de alertas de stock crítico
        UiComponents.RoundedPanel alertCard = new UiComponents.RoundedPanel();
        alertCard.setLayout(new BorderLayout(0, 10));
        alertCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        alertCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel alertTop = new JPanel(new BorderLayout());
        alertTop.setOpaque(false);
        JLabel alertTitle = new JLabel(owner ? "Alertas de stock crítico (≤ 4 unidades)" : "Alertas de stock crítico (solo lectura)");
        alertTitle.setFont(ThemeManager.subtitle());
        alertTitle.setForeground(ThemeManager.textPrimary());
        alertTop.add(alertTitle, BorderLayout.WEST);

        List<ProductoResponse> alertas = data.alertasStock();
        String[] cols = owner
                ? new String[]{"Código", "Producto", "Ubicación", "Proveedor", "Stock", "Estado"}
                : new String[]{"Código", "Producto", "Categoría", "Ubicación", "Stock", "Estado"};
        DefaultTableModel alertModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        for (ProductoResponse p : alertas) {
            if (owner) {
                alertModel.addRow(new Object[]{p.codigo(), p.nombre(), p.ubicacion(), p.proveedor(), p.stock() + " u.", p.estadoStock()});
            } else {
                alertModel.addRow(new Object[]{p.codigo(), p.nombre(), p.categoria(), p.ubicacion(), p.stock() + " u.", p.estadoStock()});
            }
        }
        JTable alertTable = new JTable(alertModel);
        UiComponents.styleTable(alertTable);
        alertTable.getColumnModel().getColumn(5).setCellRenderer(UiComponents.badgeRenderer());

        if (owner) {
            JButton btnReponerSel = UiComponents.button("+ Reponer seleccionado", UiComponents.ButtonVariant.OUTLINE_PRIMARY);
            btnReponerSel.addActionListener(e -> {
                int row = alertTable.getSelectedRow();
                if (row < 0) {
                    JOptionPane.showMessageDialog(this, "Selecciona un producto de la tabla para reponer.", "Aviso", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                ProductoResponse p = alertas.get(row);
                ProductDialogs.showReponerDialog(SwingUtilities.getWindowAncestor(this), productoService, p, this::refresh);
            });
            alertTop.add(btnReponerSel, BorderLayout.EAST);
        }

        alertCard.add(alertTop, BorderLayout.NORTH);
        JScrollPane spAlert = new JScrollPane(alertTable);
        spAlert.setPreferredSize(new Dimension(700, Math.min(260, 48 + Math.max(1, alertas.size()) * 44)));
        alertCard.add(spAlert, BorderLayout.CENTER);
        content.add(alertCard);

        // Ventas recientes solo para Propietaria
        if (owner) {
            content.add(Box.createVerticalStrut(16));
            UiComponents.RoundedPanel recentCard = new UiComponents.RoundedPanel();
            recentCard.setLayout(new BorderLayout(0, 10));
            recentCard.setBorder(new EmptyBorder(16, 18, 16, 18));
            recentCard.setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel recTop = new JPanel(new BorderLayout());
            recTop.setOpaque(false);
            JLabel recTitle = new JLabel("Ventas recientes");
            recTitle.setFont(ThemeManager.subtitle());
            recTitle.setForeground(ThemeManager.textPrimary());
            JButton btnRep = UiComponents.button("Ver reportes →", UiComponents.ButtonVariant.SECONDARY);
            btnRep.addActionListener(e -> navigator.accept("REPORTES"));
            recTop.add(recTitle, BorderLayout.WEST);
            recTop.add(btnRep, BorderLayout.EAST);

            DefaultTableModel vModel = new DefaultTableModel(
                    new String[]{"Venta", "Fecha y hora", "Productos", "Vendedor", "Total", "Medio de pago"}, 0) {
                @Override
                public boolean isCellEditable(int r, int c) { return false; }
            };
            for (VentaResponse v : data.ventasRecientes()) {
                vModel.addRow(new Object[]{
                        v.numeroVenta(), UiComponents.formatDateTime(v.fechaHora()),
                        v.resumenProductos() + " (" + v.totalUnidades() + " u.)",
                        v.vendedor(), UiComponents.money(v.total()), v.medioPago()
                });
            }
            JTable vTable = new JTable(vModel);
            UiComponents.styleTable(vTable);
            vTable.getColumnModel().getColumn(5).setCellRenderer(UiComponents.badgeRenderer());

            recentCard.add(recTop, BorderLayout.NORTH);
            JScrollPane spV = new JScrollPane(vTable);
            spV.setPreferredSize(new Dimension(700, 230));
            recentCard.add(spV, BorderLayout.CENTER);
            content.add(recentCard);
        }

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.getVerticalScrollBar().setUnitIncrement(18);
        add(mainScroll, BorderLayout.CENTER);
        revalidate();
        repaint();
    }
}
