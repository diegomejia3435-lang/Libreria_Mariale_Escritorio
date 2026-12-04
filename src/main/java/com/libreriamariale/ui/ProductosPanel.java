package com.libreriamariale.ui;

import com.libreriamariale.dto.ProductoResponse;
import com.libreriamariale.repository.ProveedorRepository;
import com.libreriamariale.service.ProductoService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class ProductosPanel extends JPanel implements RefreshablePanel {

    private final ProductoService productoService;
    private final ProveedorRepository proveedorRepository;
    private JTextField searchField;
    private JTable table;
    private DefaultTableModel model;
    private JLabel countLabel;
    private List<ProductoResponse> currentList = List.of();

    public ProductosPanel(ProductoService productoService, ProveedorRepository proveedorRepository) {
        this.productoService = productoService;
        this.proveedorRepository = proveedorRepository;
        setLayout(new BorderLayout());
        buildUi();
        refresh();
    }

    private void buildUi() {
        removeAll();
        setBackground(ThemeManager.bgCanvas());

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.bgCanvas());
        root.setBorder(new EmptyBorder(20, 24, 24, 24));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel hLeft = new JPanel();
        hLeft.setLayout(new BoxLayout(hLeft, BoxLayout.Y_AXIS));
        hLeft.setOpaque(false);
        JLabel title = new JLabel("Productos");
        title.setFont(ThemeManager.title());
        title.setForeground(ThemeManager.textPrimary());
        JLabel sub = new JLabel("Administra el catálogo de útiles de Librería Mariale.");
        sub.setFont(ThemeManager.small());
        sub.setForeground(ThemeManager.textSecondary());
        hLeft.add(title);
        hLeft.add(sub);

        JButton btnNuevo = UiComponents.button("+ Nuevo producto", UiComponents.ButtonVariant.PRIMARY);
        btnNuevo.addActionListener(e -> ProductDialogs.showProductoForm(
                SwingUtilities.getWindowAncestor(this), productoService, proveedorRepository, null, this::loadData));

        header.add(hLeft, BorderLayout.WEST);
        header.add(btnNuevo, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Card principal
        UiComponents.RoundedPanel card = new UiComponents.RoundedPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        // Barra superior: búsqueda [F2] + acciones
        JPanel topBar = new JPanel(new BorderLayout(12, 8));
        topBar.setOpaque(false);

        JPanel searchWrap = new JPanel(new BorderLayout(8, 0));
        searchWrap.setOpaque(false);
        JLabel sLbl = new JLabel("🔍 Buscar [F2]:");
        sLbl.setFont(ThemeManager.bodyBold());
        sLbl.setForeground(ThemeManager.textPrimary());
        searchField = UiComponents.textField("Buscar por nombre, código o categoría (F2)");
        searchField.setPreferredSize(new Dimension(340, 44));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { loadData(); }
            @Override public void removeUpdate(DocumentEvent e) { loadData(); }
            @Override public void changedUpdate(DocumentEvent e) { loadData(); }
        });
        searchWrap.add(sLbl, BorderLayout.WEST);
        searchWrap.add(searchField, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnVer = UiComponents.button("Ver detalle", UiComponents.ButtonVariant.SECONDARY);
        JButton btnEditar = UiComponents.button("Editar", UiComponents.ButtonVariant.OUTLINE_PRIMARY);
        JButton btnEliminar = UiComponents.button("Eliminar", UiComponents.ButtonVariant.OUTLINE_DANGER);

        btnVer.addActionListener(e -> {
            ProductoResponse p = getSelected();
            if (p != null) {
                ProductDialogs.showDetalleProducto(SwingUtilities.getWindowAncestor(this), p,
                        () -> ProductDialogs.showProductoForm(SwingUtilities.getWindowAncestor(this), productoService, proveedorRepository, p, this::loadData),
                        () -> ProductDialogs.showReponerDialog(SwingUtilities.getWindowAncestor(this), productoService, p, this::loadData));
            }
        });
        btnEditar.addActionListener(e -> {
            ProductoResponse p = getSelected();
            if (p != null) {
                ProductDialogs.showProductoForm(SwingUtilities.getWindowAncestor(this), productoService, proveedorRepository, p, this::loadData);
            }
        });
        btnEliminar.addActionListener(e -> {
            ProductoResponse p = getSelected();
            if (p != null) {
                int opt = JOptionPane.showConfirmDialog(this,
                        "¿Deseas eliminar \"" + p.nombre() + "\" (" + p.codigo() + ") del catálogo?\nEl historial de ventas anteriores se conservará.",
                        "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (opt == JOptionPane.YES_OPTION) {
                    productoService.darDeBaja(p.id());
                    loadData();
                }
            }
        });

        actions.add(btnVer);
        actions.add(btnEditar);
        actions.add(btnEliminar);

        topBar.add(searchWrap, BorderLayout.WEST);
        topBar.add(actions, BorderLayout.EAST);
        card.add(topBar, BorderLayout.NORTH);

        model = new DefaultTableModel(
                new String[]{"Código", "Producto", "Categoría", "Ubicación", "Costo", "Precio", "Stock", "Proveedor", "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UiComponents.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(8).setCellRenderer(UiComponents.badgeRenderer());

        card.add(new JScrollPane(table), BorderLayout.CENTER);

        countLabel = new JLabel("0 productos");
        countLabel.setFont(ThemeManager.smallBold());
        countLabel.setForeground(ThemeManager.textSecondary());
        card.add(countLabel, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        add(root, BorderLayout.CENTER);
    }

    private ProductoResponse getSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentList.size()) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un producto de la tabla.", "Aviso", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return currentList.get(row);
    }

    private void loadData() {
        String q = searchField != null ? searchField.getText().trim() : "";
        currentList = productoService.listar(q, null, null, true);
        model.setRowCount(0);
        for (ProductoResponse p : currentList) {
            model.addRow(new Object[]{
                    p.codigo(), p.nombre(), p.categoria(), p.ubicacion(),
                    UiComponents.money(p.costoUnitario()), UiComponents.money(p.precio()),
                    p.stock(), p.proveedor(), p.estadoStock()
            });
        }
        countLabel.setText(currentList.size() + " productos activos en el catálogo");
    }

    @Override
    public void refresh() {
        String prevQuery = searchField != null ? searchField.getText() : "";
        buildUi();
        searchField.setText(prevQuery);
        loadData();
        revalidate();
        repaint();
    }

    @Override
    public JTextField getSearchField() {
        return searchField;
    }
}
