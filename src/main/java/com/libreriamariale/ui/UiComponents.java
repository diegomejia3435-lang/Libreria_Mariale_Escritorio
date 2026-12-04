package com.libreriamariale.ui;

import com.libreriamariale.dto.ReporteSemanalResponse;
import com.libreriamariale.model.EstadoStock;
import com.libreriamariale.model.MedioPago;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class UiComponents {

    private static final Locale LOCALE_PE = Locale.forLanguageTag("es-PE");
    private static final DateTimeFormatter DATE_LONG = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", LOCALE_PE);
    private static final DateTimeFormatter DATE_SHORT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_SHORT = DateTimeFormatter.ofPattern("HH:mm");

    private UiComponents() {
    }

    public static String money(BigDecimal value) {
        BigDecimal v = value != null ? value : BigDecimal.ZERO;
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return "S/ " + nf.format(v);
    }

    public static String todayLong() {
        String s = LocalDate.now().format(DATE_LONG);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static String formatDate(LocalDate d) {
        return d != null ? d.format(DATE_SHORT) : "";
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt != null ? dt.format(DATE_SHORT) + " " + dt.format(TIME_SHORT) : "";
    }

    // ---------- Tarjeta con bordes redondeados ----------
    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color fillColor;
        private Color borderColor;

        public RoundedPanel(int radius, Color fillColor, Color borderColor) {
            this.radius = radius;
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        public RoundedPanel() {
            this(14, ThemeManager.bgSurface(), ThemeManager.border());
        }

        public void setCardColors(Color fill, Color border) {
            this.fillColor = fill;
            this.borderColor = border;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1;
            int h = getHeight() - 1;
            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, w, h, radius, radius);
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(ThemeManager.isHighContrast() ? 2f : 1.2f));
            g2.drawRoundRect(0, 0, w, h, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ---------- Botón accesible (>= 44px altura) ----------
    public enum ButtonVariant {
        PRIMARY, SECONDARY, SUCCESS, DANGER, OUTLINE_PRIMARY, OUTLINE_DANGER
    }

    public static JButton button(String text, ButtonVariant variant) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFont(ThemeManager.bodyBold());
        btn.setMargin(new Insets(10, 18, 10, 18));
        styleButton(btn, variant);
        Dimension pref = btn.getPreferredSize();
        btn.setMinimumSize(new Dimension(Math.max(pref.width, 44), 44));
        btn.setPreferredSize(new Dimension(Math.max(pref.width, 44), Math.max(pref.height, 44)));
        return btn;
    }

    public static void styleButton(JButton btn, ButtonVariant variant) {
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        switch (variant) {
            case PRIMARY -> {
                btn.setBackground(ThemeManager.primary());
                btn.setForeground(Color.WHITE);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(ThemeManager.primary(), 1),
                        new EmptyBorder(8, 16, 8, 16)));
            }
            case SUCCESS -> {
                Color bg = new Color(0x15, 0x80, 0x3D);
                btn.setBackground(bg);
                btn.setForeground(Color.WHITE);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(bg, 1),
                        new EmptyBorder(8, 16, 8, 16)));
            }
            case DANGER -> {
                Color bg = new Color(0xC6, 0x28, 0x28);
                btn.setBackground(bg);
                btn.setForeground(Color.WHITE);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(bg, 1),
                        new EmptyBorder(8, 16, 8, 16)));
            }
            case OUTLINE_PRIMARY -> {
                btn.setBackground(ThemeManager.bgSurface());
                btn.setForeground(ThemeManager.primary());
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(ThemeManager.primary(), 2),
                        new EmptyBorder(7, 15, 7, 15)));
            }
            case OUTLINE_DANGER -> {
                btn.setBackground(ThemeManager.bgSurface());
                btn.setForeground(ThemeManager.dangerText());
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(ThemeManager.dangerText(), 2),
                        new EmptyBorder(7, 15, 7, 15)));
            }
            default -> {
                btn.setBackground(ThemeManager.bgSurface());
                btn.setForeground(ThemeManager.textPrimary());
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(ThemeManager.borderStrong(), 1),
                        new EmptyBorder(8, 16, 8, 16)));
            }
        }
    }

    public static JTextField textField(String placeholder) {
        JTextField tf = new JTextField();
        tf.setFont(ThemeManager.body());
        tf.setBackground(ThemeManager.bgSurface());
        tf.setForeground(ThemeManager.textPrimary());
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.borderStrong(), 1),
                new EmptyBorder(8, 12, 8, 12)));
        tf.setPreferredSize(new Dimension(240, 44));
        tf.setToolTipText(placeholder);
        return tf;
    }

    public static JPasswordField passwordField() {
        JPasswordField pf = new JPasswordField();
        pf.setFont(ThemeManager.body());
        pf.setBackground(ThemeManager.bgSurface());
        pf.setForeground(ThemeManager.textPrimary());
        pf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.borderStrong(), 1),
                new EmptyBorder(8, 12, 8, 12)));
        pf.setPreferredSize(new Dimension(240, 44));
        return pf;
    }

    public static <T> JComboBox<T> comboBox(T[] items) {
        JComboBox<T> cb = new JComboBox<>(items);
        cb.setFont(ThemeManager.body());
        cb.setBackground(ThemeManager.bgSurface());
        cb.setForeground(ThemeManager.textPrimary());
        cb.setPreferredSize(new Dimension(210, 44));
        return cb;
    }

    public static JPanel kpiCard(String label, String value, String note, Color valueColor) {
        RoundedPanel card = new RoundedPanel(14, ThemeManager.bgSurface(), ThemeManager.border());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel lbl = new JLabel(label);
        lbl.setFont(ThemeManager.smallBold());
        lbl.setForeground(ThemeManager.textSecondary());

        JLabel val = new JLabel(value);
        val.setFont(ThemeManager.kpiValue());
        val.setForeground(valueColor != null ? valueColor : ThemeManager.textPrimary());
        val.setBorder(new EmptyBorder(6, 0, 4, 0));

        JLabel nt = new JLabel(note);
        nt.setFont(ThemeManager.small());
        nt.setForeground(ThemeManager.textSecondary());

        card.add(lbl);
        card.add(val);
        card.add(nt);
        return card;
    }

    public static void styleTable(JTable table) {
        table.setFont(ThemeManager.body());
        table.setRowHeight(Math.max(42, ThemeManager.getFontScale().getBaseSize() + 26));
        table.setShowVerticalLines(false);
        table.setGridColor(ThemeManager.border());
        table.setBackground(ThemeManager.bgSurface());
        table.setForeground(ThemeManager.textPrimary());
        table.setSelectionBackground(ThemeManager.primarySoft());
        table.setSelectionForeground(ThemeManager.textPrimary());
        table.setIntercellSpacing(new Dimension(8, 4));
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(ThemeManager.smallBold());
        header.setBackground(ThemeManager.bgSubtle());
        header.setForeground(ThemeManager.textPrimary());
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 42));
        header.setReorderingAllowed(false);
    }

    public static DefaultTableCellRenderer badgeRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setFont(ThemeManager.smallBold());
                lbl.setOpaque(true);
                String text = value != null ? value.toString() : "";
                if (value instanceof EstadoStock est) {
                    switch (est) {
                        case AGOTADO -> {
                            lbl.setText("✕ Agotado");
                            lbl.setBackground(ThemeManager.dangerBg());
                            lbl.setForeground(ThemeManager.dangerText());
                        }
                        case BAJO_STOCK -> {
                            lbl.setText("▲ Bajo stock");
                            lbl.setBackground(ThemeManager.warningBg());
                            lbl.setForeground(ThemeManager.warningText());
                        }
                        default -> {
                            lbl.setText("● Disponible");
                            lbl.setBackground(ThemeManager.successBg());
                            lbl.setForeground(ThemeManager.successText());
                        }
                    }
                } else if (value instanceof MedioPago mp) {
                    if (mp == MedioPago.YAPE) {
                        lbl.setText("Yape");
                        lbl.setBackground(ThemeManager.yapeBg());
                        lbl.setForeground(ThemeManager.yapeText());
                    } else {
                        lbl.setText("Efectivo");
                        lbl.setBackground(ThemeManager.bgSubtle());
                        lbl.setForeground(ThemeManager.textPrimary());
                    }
                } else {
                    lbl.setText(text);
                    lbl.setBackground(isSelected ? ThemeManager.primarySoft() : ThemeManager.bgSurface());
                    lbl.setForeground(ThemeManager.textPrimary());
                }
                return lbl;
            }
        };
    }

    // ---------- Barra de Accesibilidad Superior ----------
    public static JPanel createAccessibilityBar(Component parent) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(ThemeManager.bgA11yBar());
        bar.setBorder(new EmptyBorder(6, 18, 6, 18));

        JLabel lbl = new JLabel("Accesibilidad visual:");
        lbl.setForeground(new Color(0xD7, 0xEC, 0xEB));
        lbl.setFont(ThemeManager.smallBold());
        bar.add(lbl, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        JButton contrastBtn = smallA11yBtn("◐ Alto contraste", ThemeManager.isHighContrast());
        contrastBtn.addActionListener(e -> ThemeManager.setHighContrast(!ThemeManager.isHighContrast()));
        right.add(contrastBtn);

        for (ThemeManager.FontScale scale : ThemeManager.FontScale.values()) {
            JButton fBtn = smallA11yBtn(scale.getLabel(), ThemeManager.getFontScale() == scale);
            fBtn.addActionListener(e -> ThemeManager.setFontScale(scale));
            right.add(fBtn);
        }

        JButton helpBtn = smallA11yBtn("? Ayuda", false);
        helpBtn.addActionListener(e -> showHelpDialog(parent));
        right.add(helpBtn);

        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private static JButton smallA11yBtn(String text, boolean active) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setOpaque(true);
        b.setBackground(active ? ThemeManager.accentTeal() : new Color(0x19, 0x45, 0x44));
        b.setForeground(active ? Color.BLACK : Color.WHITE);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(active ? ThemeManager.accentTeal() : new Color(0x52, 0x7A, 0x79), 1),
                new EmptyBorder(5, 11, 5, 11)));
        return b;
    }

    public static void showHelpDialog(Component parent) {
        String msg = """
                Guía rápida de operación en 3 pasos – Librería Mariale:

                1. Buscar: Escribe el nombre o código del producto.
                   Presiona F2 en Ventas, Productos o Inventario para ir directo al buscador.

                2. Cobrar: Agrega productos al carrito, elige Efectivo (con cálculo automático
                   de vuelto) o Yape (con código QR y confirmación) y confirma la venta.

                3. Controlar stock: Cada venta descuenta el stock automáticamente en MySQL.
                   Todo producto con 4 unidades o menos aparece en alertas de reposición.

                Accesibilidad: Usa los botones superiores (Alto contraste, A / A+ / A++)
                en cualquier momento para ajustar la lectura en el mostrador.
                """;
        JOptionPane.showMessageDialog(parent, msg, "Ayuda rápida – Librería Mariale", JOptionPane.INFORMATION_MESSAGE);
    }

    // ---------- Vector QR Yape ----------
    public static class YapeQrPanel extends JPanel {
        public YapeQrPanel() {
            setPreferredSize(new Dimension(112, 112));
            setMinimumSize(new Dimension(112, 112));
            setMaximumSize(new Dimension(112, 112));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createLineBorder(ThemeManager.yapeText(), 2));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            Color yape = ThemeManager.yapeText();
            Color dark = ThemeManager.textPrimary();

            int[][] blocks = {
                {8, 8, 28, 28, 1}, {16, 16, 12, 12, 1},
                {76, 8, 28, 28, 1}, {84, 16, 12, 12, 1},
                {8, 76, 28, 28, 1}, {16, 84, 12, 12, 1},
                {44, 12, 10, 10, 0}, {58, 12, 10, 18, 0}, {44, 30, 16, 8, 0},
                {12, 46, 18, 10, 0}, {38, 44, 22, 22, 1}, {66, 46, 12, 12, 0},
                {84, 46, 18, 10, 0}, {66, 66, 16, 16, 0}, {88, 66, 14, 14, 0},
                {46, 76, 12, 24, 0}, {66, 88, 18, 14, 0}, {88, 86, 14, 16, 1}
            };
            g2.setStroke(new BasicStroke(5f));
            for (int i = 0; i < blocks.length; i++) {
                int[] b = blocks[i];
                g2.setColor(b[4] == 1 ? yape : dark);
                if (i == 0 || i == 2 || i == 4) {
                    g2.drawRect(b[0], b[1], b[2], b[3]);
                } else {
                    g2.fillRect(b[0], b[1], b[2], b[3]);
                }
            }
            g2.dispose();
        }
    }

    // ---------- Barra proporcional Efectivo vs Yape ----------
    public static class SplitBarPanel extends JPanel {
        private final int efectivoPct;

        public SplitBarPanel(int efectivoPct) {
            this.efectivoPct = Math.max(0, Math.min(100, efectivoPct));
            setPreferredSize(new Dimension(400, 26));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int efW = (int) Math.round(w * (efectivoPct / 100.0));
            g2.setColor(new Color(0x0F, 0x76, 0x6E));
            g2.fillRoundRect(0, 0, Math.max(efW, 0), h, 14, 14);
            g2.setColor(new Color(0x6D, 0x28, 0xD9));
            g2.fillRoundRect(efW, 0, Math.max(w - efW, 0), h, 14, 14);
            if (efW > 10 && efW < w - 10) {
                g2.setColor(new Color(0x0F, 0x76, 0x6E));
                g2.fillRect(efW - 7, 0, 7, h);
                g2.setColor(new Color(0x6D, 0x28, 0xD9));
                g2.fillRect(efW, 0, 7, h);
            }
            g2.dispose();
        }
    }

    // ---------- Gráfico de barras semanal Lunes–Domingo ----------
    public static class WeeklyBarChartPanel extends JPanel {
        private final List<ReporteSemanalResponse.DiaVenta> dias;

        public WeeklyBarChartPanel(List<ReporteSemanalResponse.DiaVenta> dias) {
            this.dias = dias;
            setPreferredSize(new Dimension(700, 230));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (dias == null || dias.isEmpty()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int bottomPad = 34;
            int topPad = 28;
            int chartH = Math.max(40, h - bottomPad - topPad);

            double maxVal = dias.stream()
                    .mapToDouble(d -> d.totalVendido() != null ? d.totalVendido().doubleValue() : 0.0)
                    .max().orElse(1.0);
            if (maxVal <= 0) maxVal = 1.0;

            int colW = w / dias.size();
            g2.setColor(ThemeManager.border());
            g2.drawLine(10, h - bottomPad, w - 10, h - bottomPad);

            for (int i = 0; i < dias.size(); i++) {
                ReporteSemanalResponse.DiaVenta d = dias.get(i);
                double val = d.totalVendido() != null ? d.totalVendido().doubleValue() : 0.0;
                int barH = Math.max(6, (int) Math.round((val / maxVal) * chartH));
                int barW = Math.min(54, colW - 24);
                int cx = i * colW + colW / 2;
                int bx = cx - barW / 2;
                int by = h - bottomPad - barH;

                g2.setColor(ThemeManager.primary());
                g2.fillRoundRect(bx, by, barW, barH, 10, 10);

                g2.setFont(ThemeManager.smallBold());
                g2.setColor(ThemeManager.textPrimary());
                String valTxt = val > 0 ? money(d.totalVendido()) : "S/ 0";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(valTxt, cx - fm.stringWidth(valTxt) / 2, by - 6);

                String dayTxt = d.diaNombre().length() >= 3 ? d.diaNombre().substring(0, 3) : d.diaNombre();
                g2.setColor(ThemeManager.textSecondary());
                g2.drawString(dayTxt, cx - fm.stringWidth(dayTxt) / 2, h - 12);
            }
            g2.dispose();
        }
    }
}
