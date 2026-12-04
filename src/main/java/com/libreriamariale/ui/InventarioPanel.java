package com.libreriamariale.ui;

import com.libreriamariale.dto.ProductoResponse;
import com.libreriamariale.dto.UsuarioResponse;
import com.libreriamariale.model.EstadoStock;
import com.libreriamariale.model.Rol;
import com.libreriamariale.repository.ProveedorRepository;
import com.libreriamariale.service.ProductoService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class InventarioPanel extends JPanel implements RefreshablePanel {

    private final UsuarioResponse user;
    private final ProductoService productoService;
    private final ProveedorRepository proveedorRepository;

    private JTextField searchField;
    private JComboBox<String> cbCategoria;
    private JComboBox<String> cbEstado;
    private JTable table;
    private DefaultTableModel model;
    private JLabel footerLabel;
    private List<ProductoResponse> currentList = List.of();

    public InventarioPanel(UsuarioResponse user, ProductoService productoService, ProveedorRepository proveedorRepository) {
        this.user = user;
        this.productoService = productoService;
        this.proveedorRepository = proveedorRepository;
        setLayout(new BorderLayout());
        refresh();
    }

    private void buildUi(List<ProductoResponse> all) {
        removeAll();
        boolean owner = user.rol() == Rol.PROPIETARIA;
        setBackground(ThemeManager.bgCanvas());

        long bajoCount = all.stream().filter(p -> p.estadoStock() == EstadoStock.BAJO_STOCK).count();
        long agotadoCount = all.stream().filter(p -> p.estadoStock() == EstadoStock.AGOTADO).count();

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.bgCanvas());
        root.setBorder(new EmptyBorder(20, 24, 24, 24));

        // Top section (header + KPIs)
        JPanel topWrap = new JPanel();
        topWrap.setLayout(new BoxLayout(topWrap, BoxLayout.Y_AXIS));
        topWrap.setOpaque(false);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel hLeft = new JPanel();
        hLeft.setLayout(new BoxLayout(hLeft, BoxLayout.Y_AXIS));
        hLeft.setOpaque(false);
        JLabel title = new JLabel("Inventario");
        title.setFont(ThemeManager.title());
        title.setForeground(ThemeManager.textPrimary());
        JLabel sub = new JLabel("Consulta visual del stock disponible y ubicación exacta en estantes.");
        sub.setFont(ThemeManager.small());
        sub.setForeground(ThemeManager.textSecondary());
        hLeft.add(title);
        hLeft.add(sub);
        header.add(hLeft, BorderLayout.WEST);

        if (owner) {
            JButton btnPorReponer = UiComponents.button("⚠️ Ver productos por reponer (" + (bajoCount + agotadoCount) + ")", UiComponents.ButtonVariant.PRIMARY);
            btnPorReponer.addActionListener(e -> ProductDialogs.showProductosPorReponer(
                    SwingUtilities.getWindowAncestor(this), productoService, proveedorRepository, this::refresh));
            header.add(btnPorReponer, BorderLayout.EAST);
        } else {
            JLabel ro = new JLabel("🔒 Solo lectura");
            ro.setFont(ThemeManager.bodyBold());
            ro.setForeground(ThemeManager.textPrimary());
            ro.setOpaque(true);
            ro.setBackground(ThemeManager.bgSubtle());
            ro.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ThemeManager.borderStrong(), 1),
                    new EmptyBorder(8, 14, 8, 14)));
            header.add(ro, BorderLayout.EAST);
        }
        topWrap.add(header);
        topWrap.add(Box.createVerticalStrut(14));

        JPanel kpis = new JPanel(new GridLayout(1, 3, 14, 0));
        kpis.setOpaque(false);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 118));
        kpis.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpis.add(UiComponents.kpiCard("Total de productos", String.valueOf(all.size()), "Productos activos", ThemeManager.textPrimary()));
        kpis.add(UiComponents.kpiCard("Stock bajo (1–4)", String.valueOf(bajoCount), "Con 4 unidades o menos", ThemeManager.warningText()));
        kpis.add(UiComponents.kpiCard("Agotados", String.valueOf(agotadoCount), "Sin unidades disponibles", ThemeManager.dangerText()));
        topWrap.add(kpis);
        root.add(topWrap, BorderLayout.NORTH);

        // Card tabla + filtros
        UiComponents.RoundedPanel card = new UiComponents.RoundedPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel filterBar = new JPanel(new BorderLayout(10, 8));
        filterBar.setOpaque(false);

        JPanel leftFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftFilters.setOpaque(false);

        JLabel sLbl = new JLabel("🔍 Buscar [F2]:");
        sLbl.setFont(ThemeManager.bodyBold());
        sLbl.setForeground(ThemeManager.textPrimary());
        searchField = UiComponents.textField("Buscar producto o código (F2)");
        searchField.setPreferredSize(new Dimension(260, 44));

        List<String> cats = new ArrayList<>();
        cats.add("Todas las categorías");
        cats.addAll(productoService.listarCategorias());
        cbCategoria = UiComponents.comboBox(cats.toArray(new String[0]));

        cbEstado = UiComponents.comboBox(new String[]{"Todos los estados", "Disponible", "Bajo stock", "Agotado"});

        leftFilters.add(sLbl);
        leftFilters.add(searchField);
        leftFilters.add(cbCategoria);
        leftFilters.add(cbEstado);
        filterBar.add(leftFilters, BorderLayout.WEST);

        if (owner) {
            JButton btnReponer = UiComponents.button("+ Reponer seleccionado", UiComponents.ButtonVariant.OUTLINE_PRIMARY);
            btnReponer.addActionListener(e -> {
                int row = table.getSelectedRow();
                if (row < 0 || row >= currentList.size()) {
                    JOptionPane.showMessageDialog(this, "Selecciona un producto de la tabla para reponer.", "Aviso", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                ProductDialogs.showReponerDialog(SwingUtilities.getWindowAncestor(this), productoService, currentList.get(row), this::refresh);
            });
            filterBar.add(btnReponer, BorderLayout.EAST);
        }

        card.add(filterBar, BorderLayout.NORTH);

        model = new DefaultTableModel(
                new String[]{"Código", "Producto", "Categoría", "Ubicación", "Precio", "Stock actual", "Stock mínimo", "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiComponents.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(7).setCellRenderer(UiComponents.badgeRenderer());
        card.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel foot = new JPanel(new BorderLayout());
        foot.setOpaque(false);
        footerLabel = new JLabel("0 productos");
        footerLabel.setFont(ThemeManager.smallBold());
        footerLabel.setForeground(ThemeManager.textSecondary());
        JLabel syncLbl = new JLabel("✓ Inventario sincronizado en tiempo real con MySQL");
        syncLbl.setFont(ThemeManager.smallBold());
        syncLbl.setForeground(ThemeManager.successText());
        foot.add(footerLabel, BorderLayout.WEST);
        foot.add(syncLbl, BorderLayout.EAST);
        card.add(foot, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        add(root, BorderLayout.CENTER);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });
        cbCategoria.addActionListener(e -> applyFilters());
        cbEstado.addActionListener(e -> applyFilters());
    }

    private void applyFilters() {
        String q = searchField.getText().trim();
        String cat = cbCategoria.getSelectedIndex() > 0 ? String.valueOf(cbCategoria.getSelectedItem()) : null;
        String est = switch (cbEstado.getSelectedIndex()) {
            case 1 -> "DISPONIBLE";
            case 2 -> "BAJO_STOCK";
            case 3 -> "AGOTADO";
            default -> null;
        };

        currentList = productoService.listar(q, cat, est, user.rol() == Rol.PROPIETARIA);
        model.setRowCount(0);
        for (ProductoResponse p : currentList) {
            model.addRow(new Object[]{
                    p.codigo(), p.nombre(), p.categoria(), p.ubicacion(),
                    UiComponents.money(p.precio()), p.stock(), p.stockMinimo(), p.estadoStock()
            });
        }
        footerLabel.setText(currentList.size() + " productos mostrados");
    }

    @Override
    public void refresh() {
        List<ProductoResponse> all = productoService.listar(null, null, null, user.rol() == Rol.PROPIETARIA);
        buildUi(all);
        applyFilters();
        revalidate();
        repaint();
    }

    @Override
    public JTextField getSearchField() {
        return searchField;
    }
}
