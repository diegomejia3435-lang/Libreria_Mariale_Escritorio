package com.libreriamariale.ui;

import com.libreriamariale.dto.ReporteResponse;
import com.libreriamariale.dto.ReporteSemanalResponse;
import com.libreriamariale.dto.VentaResponse;
import com.libreriamariale.service.ReporteService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class ReportesPanel extends JPanel implements RefreshablePanel {

    private final ReporteService reporteService;
    private String periodo = "hoy";
    private boolean vistaSemanal = false;

    public ReportesPanel(ReporteService reporteService) {
        this.reporteService = reporteService;
        setLayout(new BorderLayout());
        refresh();
    }

    @Override
    public void refresh() {
        removeAll();
        setBackground(ThemeManager.bgCanvas());

        if (vistaSemanal) {
            buildReporteSemanal();
        } else {
            buildReporteGeneral();
        }
        revalidate();
        repaint();
    }

    private void buildReporteGeneral() {
        ReporteResponse r = reporteService.obtenerReporte(periodo);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(ThemeManager.bgCanvas());
        content.setBorder(new EmptyBorder(20, 24, 24, 24));

        // Header
        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel hLeft = new JPanel();
        hLeft.setLayout(new BoxLayout(hLeft, BoxLayout.Y_AXIS));
        hLeft.setOpaque(false);
        JLabel title = new JLabel("Reportes");
        title.setFont(ThemeManager.title());
        title.setForeground(ThemeManager.textPrimary());
        JLabel sub = new JLabel("Resumen de ventas, cuadre de caja (Efectivo vs. Yape) y estado del inventario.");
        sub.setFont(ThemeManager.small());
        sub.setForeground(ThemeManager.textSecondary());
        hLeft.add(title);
        hLeft.add(sub);

        JPanel hRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        hRight.setOpaque(false);
        hRight.add(periodoBtn("Hoy", "hoy"));
        hRight.add(periodoBtn("Esta semana", "semana"));
        hRight.add(periodoBtn("Este mes", "mes"));

        JButton btnCsv = UiComponents.button("⬇ Exportar CSV", UiComponents.ButtonVariant.SECONDARY);
        btnCsv.addActionListener(e -> exportarCsv(periodo));
        hRight.add(btnCsv);

        header.add(hLeft, BorderLayout.WEST);
        header.add(hRight, BorderLayout.EAST);
        content.add(header);
        content.add(Box.createVerticalStrut(14));

        // KPIs
        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 126));
        kpis.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpis.add(UiComponents.kpiCard("Ventas del periodo", UiComponents.money(r.ventasPeriodo()),
                UiComponents.formatDate(r.fechaInicio()) + " al " + UiComponents.formatDate(r.fechaFin()), ThemeManager.primary()));
        kpis.add(UiComponents.kpiCard("Costos de compra", UiComponents.money(r.costosCompra()),
                "Costo real de productos vendidos", ThemeManager.textPrimary()));
        kpis.add(UiComponents.kpiCard("Balance financiero", UiComponents.money(r.balanceFinanciero()),
                "Ganancia bruta del periodo", ThemeManager.successText()));
        kpis.add(UiComponents.kpiCard("Número de ventas", String.valueOf(r.numeroVentas()),
                "Top: " + r.productoMasVendido() + " (" + r.unidadesMasVendido() + " u.)", ThemeManager.textPrimary()));
        content.add(kpis);
        content.add(Box.createVerticalStrut(16));

        // Cuadre de caja Efectivo vs Yape
        UiComponents.RoundedPanel splitCard = new UiComponents.RoundedPanel();
        splitCard.setLayout(new BoxLayout(splitCard, BoxLayout.Y_AXIS));
        splitCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        splitCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sTitle = new JLabel("Cuadre de caja por medio de pago (Efectivo vs. Yape)");
        sTitle.setFont(ThemeManager.subtitle());
        sTitle.setForeground(ThemeManager.textPrimary());
        sTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        splitCard.add(sTitle);
        splitCard.add(Box.createVerticalStrut(10));

        double totalD = r.ventasPeriodo().doubleValue();
        int efecPct = totalD > 0 ? (int) Math.round((r.totalEfectivo().doubleValue() / totalD) * 100) : 50;
        int yapePct = 100 - efecPct;

        UiComponents.SplitBarPanel bar = new UiComponents.SplitBarPanel(efecPct);
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        splitCard.add(bar);
        splitCard.add(Box.createVerticalStrut(12));

        JPanel leg = new JPanel(new GridLayout(1, 2, 14, 0));
        leg.setOpaque(false);
        leg.setAlignmentX(Component.LEFT_ALIGNMENT);
        leg.add(UiComponents.kpiCard("💵 Efectivo (" + efecPct + "%)", UiComponents.money(r.totalEfectivo()),
                r.cantidadEfectivo() + " transacciones", ThemeManager.textPrimary()));
        leg.add(UiComponents.kpiCard("📱 Yape (" + yapePct + "%)", UiComponents.money(r.totalYape()),
                r.cantidadYape() + " transacciones", ThemeManager.yapeText()));
        splitCard.add(leg);

        content.add(splitCard);
        content.add(Box.createVerticalStrut(16));

        // Tabla de ventas + botón Reporte Semanal
        UiComponents.RoundedPanel vCard = new UiComponents.RoundedPanel();
        vCard.setLayout(new BorderLayout(0, 10));
        vCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        vCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel vTop = new JPanel(new BorderLayout());
        vTop.setOpaque(false);
        JLabel vTitle = new JLabel("Detalle de ventas (" + r.numeroVentas() + ")");
        vTitle.setFont(ThemeManager.subtitle());
        vTitle.setForeground(ThemeManager.textPrimary());
        JButton btnSem = UiComponents.button("📊 Ver reporte semanal (gráfico)", UiComponents.ButtonVariant.PRIMARY);
        btnSem.addActionListener(e -> {
            vistaSemanal = true;
            refresh();
        });
        vTop.add(vTitle, BorderLayout.WEST);
        vTop.add(btnSem, BorderLayout.EAST);

        DefaultTableModel model = new DefaultTableModel(
                new String[]{"Venta", "Fecha y hora", "Productos", "Vendedor", "Total", "Medio de pago"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        for (VentaResponse v : r.ventas()) {
            model.addRow(new Object[]{
                    v.numeroVenta(), UiComponents.formatDateTime(v.fechaHora()),
                    v.resumenProductos() + " (" + v.totalUnidades() + " u.)",
                    v.vendedor(), UiComponents.money(v.total()), v.medioPago()
            });
        }
        JTable table = new JTable(model);
        UiComponents.styleTable(table);
        table.getColumnModel().getColumn(5).setCellRenderer(UiComponents.badgeRenderer());

        vCard.add(vTop, BorderLayout.NORTH);
        JScrollPane spV = new JScrollPane(table);
        spV.setPreferredSize(new Dimension(700, 260));
        vCard.add(spV, BorderLayout.CENTER);
        content.add(vCard);

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.getVerticalScrollBar().setUnitIncrement(18);
        add(mainScroll, BorderLayout.CENTER);
    }

    private void buildReporteSemanal() {
        ReporteSemanalResponse s = reporteService.obtenerReporteSemanal();

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(ThemeManager.bgCanvas());
        content.setBorder(new EmptyBorder(20, 24, 24, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel hLeft = new JPanel();
        hLeft.setLayout(new BoxLayout(hLeft, BoxLayout.Y_AXIS));
        hLeft.setOpaque(false);
        JLabel title = new JLabel("Reporte semanal");
        title.setFont(ThemeManager.title());
        title.setForeground(ThemeManager.textPrimary());
        JLabel sub = new JLabel("Lunes a Domingo (" + UiComponents.formatDate(s.fechaInicio()) + " – " + UiComponents.formatDate(s.fechaFin()) + ")");
        sub.setFont(ThemeManager.small());
        sub.setForeground(ThemeManager.textSecondary());
        hLeft.add(title);
        hLeft.add(sub);

        JPanel hRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        hRight.setOpaque(false);
        JButton btnBack = UiComponents.button("← Volver a reportes", UiComponents.ButtonVariant.SECONDARY);
        btnBack.addActionListener(e -> {
            vistaSemanal = false;
            refresh();
        });
        JButton btnCsv = UiComponents.button("⬇ Exportar CSV semanal", UiComponents.ButtonVariant.PRIMARY);
        btnCsv.addActionListener(e -> exportarCsv("semana"));
        hRight.add(btnBack);
        hRight.add(btnCsv);

        header.add(hLeft, BorderLayout.WEST);
        header.add(hRight, BorderLayout.EAST);
        content.add(header);
        content.add(Box.createVerticalStrut(14));

        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 126));
        kpis.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpis.add(UiComponents.kpiCard("Total vendido", UiComponents.money(s.totalVendido()), "Ingresos de la semana", ThemeManager.primary()));
        kpis.add(UiComponents.kpiCard("Número de ventas", String.valueOf(s.numeroVentas()), "Transacciones registradas", ThemeManager.textPrimary()));
        kpis.add(UiComponents.kpiCard("Producto más vendido", s.productoMasVendido(), "Por unidades vendidas", ThemeManager.successText()));
        kpis.add(UiComponents.kpiCard("Promedio diario", UiComponents.money(s.promedioDiario()),
                "Efec.: " + UiComponents.money(s.totalEfectivo()) + " · Yape: " + UiComponents.money(s.totalYape()), ThemeManager.textPrimary()));
        content.add(kpis);
        content.add(Box.createVerticalStrut(16));

        UiComponents.RoundedPanel chartCard = new UiComponents.RoundedPanel();
        chartCard.setLayout(new BoxLayout(chartCard, BoxLayout.Y_AXIS));
        chartCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        chartCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel cTitle = new JLabel("Ventas por día (gráfico semanal)");
        cTitle.setFont(ThemeManager.subtitle());
        cTitle.setForeground(ThemeManager.textPrimary());
        cTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartCard.add(cTitle);
        chartCard.add(Box.createVerticalStrut(10));

        UiComponents.WeeklyBarChartPanel chart = new UiComponents.WeeklyBarChartPanel(s.ventasPorDia());
        chart.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartCard.add(chart);
        chartCard.add(Box.createVerticalStrut(14));

        DefaultTableModel dModel = new DefaultTableModel(new String[]{"Día", "Fecha", "Número de ventas", "Total vendido"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        for (ReporteSemanalResponse.DiaVenta d : s.ventasPorDia()) {
            dModel.addRow(new Object[]{d.diaNombre(), UiComponents.formatDate(d.fecha()), d.numeroVentas(), UiComponents.money(d.totalVendido())});
        }
        JTable dTable = new JTable(dModel);
        UiComponents.styleTable(dTable);
        JScrollPane sp = new JScrollPane(dTable);
        sp.setPreferredSize(new Dimension(700, 280));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartCard.add(sp);

        content.add(chartCard);

        JScrollPane mainScroll = new JScrollPane(content);
        mainScroll.setBorder(null);
        mainScroll.getVerticalScrollBar().setUnitIncrement(18);
        add(mainScroll, BorderLayout.CENTER);
    }

    private JButton periodoBtn(String label, String key) {
        boolean active = periodo.equals(key);
        JButton b = UiComponents.button(label, active ? UiComponents.ButtonVariant.PRIMARY : UiComponents.ButtonVariant.SECONDARY);
        b.addActionListener(e -> {
            periodo = key;
            refresh();
        });
        return b;
    }

    private void exportarCsv(String per) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Guardar reporte CSV");
        chooser.setSelectedFile(new File("reporte-" + per + ".csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                String csv = reporteService.exportarCsv(per);
                Files.writeString(chooser.getSelectedFile().toPath(), csv, StandardCharsets.UTF_8);
                JOptionPane.showMessageDialog(this,
                        "Reporte guardado correctamente en:\n" + chooser.getSelectedFile().getAbsolutePath(),
                        "Exportación completada", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error al guardar el archivo: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
