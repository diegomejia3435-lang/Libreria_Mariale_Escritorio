package com.libreriamariale.ui;

import com.libreriamariale.dto.ProductoRequest;
import com.libreriamariale.dto.ProductoResponse;
import com.libreriamariale.dto.ReposicionRequest;
import com.libreriamariale.model.Proveedor;
import com.libreriamariale.repository.ProveedorRepository;
import com.libreriamariale.service.ProductoService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.List;

public final class ProductDialogs {

    private static final String[] CATEGORIAS = {
            "Cuadernos", "Escritura", "Colores", "Manualidades", "Útiles escolares", "Oficina"
    };

    private static final String[] UBICACIONES = {
            "Estante A", "Estante B", "Estante C", "Estante D", "Estante E", "Mostrador"
    };

    private ProductDialogs() {
    }

    public static void showProductoForm(Window owner, ProductoService productoService,
                                        ProveedorRepository proveedorRepository,
                                        ProductoResponse existing, Runnable onSaved) {
        JDialog dialog = new JDialog(owner, existing == null ? "Nuevo producto" : "Editar producto", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(540, 740);
        dialog.setLocationRelativeTo(owner);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(ThemeManager.bgCanvas());
        content.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel title = new JLabel(existing == null ? "Nuevo producto" : "Editar producto (" + existing.codigo() + ")");
        title.setFont(ThemeManager.title());
        title.setForeground(ThemeManager.textPrimary());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);

        JLabel sub = new JLabel("Formulario directo de una columna. Los campos con * son obligatorios.");
        sub.setFont(ThemeManager.small());
        sub.setForeground(ThemeManager.textSecondary());
        sub.setBorder(new EmptyBorder(4, 0, 14, 0));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(sub);

        JTextField tfCodigo = UiComponents.textField("Déjalo vacío para generar automáticamente");
        JTextField tfNombre = UiComponents.textField("Ej. Cuaderno A4");
        JComboBox<String> cbCat = UiComponents.comboBox(CATEGORIAS);
        JComboBox<String> cbUbic = UiComponents.comboBox(UBICACIONES);
        JTextField tfCosto = UiComponents.textField("0.00");
        JTextField tfPrecio = UiComponents.textField("0.00");
        JTextField tfStock = UiComponents.textField("0");
        JTextField tfMinimo = UiComponents.textField("4");

        List<String> provs = new ArrayList<>();
        for (Proveedor p : proveedorRepository.findAllByOrderByNombreAsc()) {
            provs.add(p.getNombre());
        }
        if (existing != null && existing.proveedor() != null && !provs.contains(existing.proveedor())) {
            provs.add(existing.proveedor());
        }
        provs.add("+ Otro proveedor...");
        JComboBox<String> cbProv = UiComponents.comboBox(provs.toArray(new String[0]));
        JTextField tfOtroProv = UiComponents.textField("Nombre del nuevo proveedor");
        tfOtroProv.setVisible(false);

        if (existing != null) {
            tfCodigo.setText(existing.codigo());
            tfNombre.setText(existing.nombre());
            cbCat.setSelectedItem(existing.categoria());
            cbUbic.setSelectedItem(existing.ubicacion());
            tfCosto.setText(existing.costoUnitario() != null ? existing.costoUnitario().toPlainString() : "0.00");
            tfPrecio.setText(existing.precio().toPlainString());
            tfStock.setText(String.valueOf(existing.stock()));
            tfMinimo.setText(String.valueOf(existing.stockMinimo()));
            cbProv.setSelectedItem(existing.proveedor());
        } else {
            tfStock.setText("0");
            tfMinimo.setText("4");
        }

        cbProv.addActionListener(e -> {
            boolean otro = "+ Otro proveedor...".equals(cbProv.getSelectedItem());
            tfOtroProv.setVisible(otro);
            content.revalidate();
            content.repaint();
        });

        addField(content, "Código del producto (vacío = automático)", tfCodigo);
        addField(content, "Nombre del producto *", tfNombre);
        addField(content, "Categoría *", cbCat);
        addField(content, "Ubicación en tienda *", cbUbic);
        addField(content, "Costo unitario de compra (S/) *", tfCosto);
        addField(content, "Precio de venta al público (S/) *", tfPrecio);
        addField(content, "Cantidad en stock *", tfStock);
        addField(content, "Stock mínimo de alerta *", tfMinimo);
        addField(content, "Proveedor habitual *", cbProv);
        content.add(tfOtroProv);
        tfOtroProv.setAlignmentX(Component.LEFT_ALIGNMENT);
        tfOtroProv.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnCancel = UiComponents.button("Cancelar", UiComponents.ButtonVariant.SECONDARY);
        JButton btnSave = UiComponents.button(existing == null ? "✓ Guardar producto" : "✓ Guardar cambios", UiComponents.ButtonVariant.PRIMARY);
        btnCancel.addActionListener(e -> dialog.dispose());

        btnSave.addActionListener(e -> {
            try {
                String nombre = tfNombre.getText().trim();
                if (nombre.isEmpty()) throw new IllegalArgumentException("El nombre del producto es obligatorio.");
                BigDecimal costo = new BigDecimal(tfCosto.getText().trim().replace(",", "."));
                BigDecimal precio = new BigDecimal(tfPrecio.getText().trim().replace(",", "."));
                int stock = Integer.parseInt(tfStock.getText().trim());
                int minimo = Integer.parseInt(tfMinimo.getText().trim());
                String provSel = String.valueOf(cbProv.getSelectedItem());
                String provFinal = "+ Otro proveedor...".equals(provSel) ? tfOtroProv.getText().trim() : provSel;
                if (provFinal.isEmpty()) throw new IllegalArgumentException("Ingresa el nombre del proveedor.");

                ProductoRequest req = new ProductoRequest(
                        tfCodigo.getText().trim(),
                        nombre,
                        String.valueOf(cbCat.getSelectedItem()),
                        String.valueOf(cbUbic.getSelectedItem()),
                        costo,
                        precio,
                        stock,
                        minimo,
                        provFinal
                );

                if (existing == null) {
                    productoService.crear(req);
                    JOptionPane.showMessageDialog(dialog, "Producto registrado correctamente.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    productoService.actualizar(existing.id(), req);
                    JOptionPane.showMessageDialog(dialog, "Producto actualizado correctamente.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                }
                dialog.dispose();
                if (onSaved != null) onSaved.run();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Verifica que costo, precio y cantidades sean números válidos.", "Error de formato", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Error al guardar", JOptionPane.ERROR_MESSAGE);
            }
        });

        actions.add(btnCancel);
        actions.add(btnSave);
        content.add(actions);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        dialog.setContentPane(scroll);
        dialog.setVisible(true);
    }

    private static void addField(JPanel parent, String label, JComponent field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(ThemeManager.smallBold());
        lbl.setForeground(ThemeManager.textPrimary());
        lbl.setBorder(new EmptyBorder(8, 0, 4, 0));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        parent.add(lbl);
        parent.add(field);
    }

    public static void showDetalleProducto(Window owner, ProductoResponse p, Runnable onEdit, Runnable onReponer) {
        JDialog dialog = new JDialog(owner, "Detalle del producto – " + p.codigo(), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(520, 460);
        dialog.setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(ThemeManager.bgCanvas());
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel title = new JLabel(p.nombre() + " (" + p.codigo() + ")");
        title.setFont(ThemeManager.title());
        title.setForeground(ThemeManager.textPrimary());
        root.add(title, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(0, 2, 12, 10));
        grid.setOpaque(false);
        BigDecimal margen = p.costoUnitario() != null ? p.precio().subtract(p.costoUnitario()) : BigDecimal.ZERO;
        addDetailCell(grid, "Categoría", p.categoria());
        addDetailCell(grid, "Ubicación", p.ubicacion());
        addDetailCell(grid, "Precio de venta", UiComponents.money(p.precio()));
        addDetailCell(grid, "Costo unitario", p.costoUnitario() != null ? UiComponents.money(p.costoUnitario()) : "Reservado");
        addDetailCell(grid, "Ganancia unitaria", UiComponents.money(margen));
        addDetailCell(grid, "Stock actual / mínimo", p.stock() + " / " + p.stockMinimo() + " u.");
        addDetailCell(grid, "Estado", p.estadoStock().name().replace("_", " "));
        addDetailCell(grid, "Proveedor", p.proveedor());
        root.add(grid, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottom.setOpaque(false);
        JButton btnRep = UiComponents.button("+ Reponer stock", UiComponents.ButtonVariant.SUCCESS);
        JButton btnEdit = UiComponents.button("Editar", UiComponents.ButtonVariant.PRIMARY);
        JButton btnClose = UiComponents.button("Cerrar", UiComponents.ButtonVariant.SECONDARY);
        btnRep.addActionListener(e -> { dialog.dispose(); if (onReponer != null) onReponer.run(); });
        btnEdit.addActionListener(e -> { dialog.dispose(); if (onEdit != null) onEdit.run(); });
        btnClose.addActionListener(e -> dialog.dispose());
        bottom.add(btnRep);
        bottom.add(btnEdit);
        bottom.add(btnClose);
        root.add(bottom, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private static void addDetailCell(JPanel grid, String label, String val) {
        UiComponents.RoundedPanel box = new UiComponents.RoundedPanel(10, ThemeManager.bgSurface(), ThemeManager.border());
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(new EmptyBorder(8, 12, 8, 12));
        JLabel l = new JLabel(label);
        l.setFont(ThemeManager.small());
        l.setForeground(ThemeManager.textSecondary());
        JLabel v = new JLabel(val);
        v.setFont(ThemeManager.bodyBold());
        v.setForeground(ThemeManager.textPrimary());
        box.add(l);
        box.add(v);
        grid.add(box);
    }

    public static void showReponerDialog(Window owner, ProductoService productoService,
                                         ProductoResponse producto, Runnable onDone) {
        JDialog dialog = new JDialog(owner, "Reponer producto", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(450, 340);
        dialog.setLocationRelativeTo(owner);

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(ThemeManager.bgCanvas());
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel header = new JLabel(producto.nombre() + " (" + producto.codigo() + ")");
        header.setFont(ThemeManager.subtitle());
        header.setForeground(ThemeManager.textPrimary());
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        root.add(header);

        JLabel info = new JLabel("Stock actual: " + producto.stock() + " u. · Proveedor: " + producto.proveedor());
        info.setFont(ThemeManager.small());
        info.setForeground(ThemeManager.textSecondary());
        info.setBorder(new EmptyBorder(4, 0, 12, 0));
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        root.add(info);

        JTextField tfCant = UiComponents.textField("10");
        tfCant.setText("10");
        JTextField tfObs = UiComponents.textField("Ej. Pedido semanal al proveedor");

        addField(root, "Cantidad a añadir *", tfCant);
        addField(root, "Observación (opcional)", tfObs);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton btnCancel = UiComponents.button("Cancelar", UiComponents.ButtonVariant.SECONDARY);
        JButton btnSave = UiComponents.button("Guardar reposición", UiComponents.ButtonVariant.PRIMARY);
        btnCancel.addActionListener(e -> dialog.dispose());
        btnSave.addActionListener(e -> {
            try {
                int cant = Integer.parseInt(tfCant.getText().trim());
                if (cant <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a 0.");
                ProductoResponse updated = productoService.reponerStock(
                        producto.id(), new ReposicionRequest(cant, tfObs.getText().trim()));
                dialog.dispose();
                JOptionPane.showMessageDialog(owner,
                        "Stock de " + updated.nombre() + " actualizado a " + updated.stock() + " unidades.",
                        "Reposición registrada", JOptionPane.INFORMATION_MESSAGE);
                if (onDone != null) onDone.run();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Ingresa un número entero válido.", "Error", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        actions.add(btnCancel);
        actions.add(btnSave);
        root.add(actions);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    public static void showProductosPorReponer(Window owner, ProductoService productoService,
                                               ProveedorRepository proveedorRepository, Runnable onUpdated) {
        JDialog dialog = new JDialog(owner, "Productos por reponer (agrupados por proveedor)", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(820, 600);
        dialog.setLocationRelativeTo(owner);

        Runnable[] rebuildRef = new Runnable[1];
        rebuildRef[0] = () -> {
            JPanel body = new JPanel();
            body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
            body.setBackground(ThemeManager.bgCanvas());
            body.setBorder(new EmptyBorder(18, 20, 18, 20));

            JLabel title = new JLabel("Productos por reponer (≤ 4 unidades)");
            title.setFont(ThemeManager.title());
            title.setForeground(ThemeManager.textPrimary());
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            body.add(title);

            JLabel sub = new JLabel("Agrupados por tus proveedores fijos con teléfono directo para agilizar pedidos.");
            sub.setFont(ThemeManager.small());
            sub.setForeground(ThemeManager.textSecondary());
            sub.setBorder(new EmptyBorder(4, 0, 14, 0));
            sub.setAlignmentX(Component.LEFT_ALIGNMENT);
            body.add(sub);

            Map<String, Proveedor> provMap = new HashMap<>();
            for (Proveedor pr : proveedorRepository.findAllByOrderByNombreAsc()) {
                provMap.put(pr.getNombre(), pr);
            }

            List<ProductoResponse> criticos = productoService.listarPorReponer();
            if (criticos.isEmpty()) {
                JLabel ok = new JLabel("✓ Excelente: todos tus productos están por encima del umbral mínimo.");
                ok.setFont(ThemeManager.bodyBold());
                ok.setForeground(ThemeManager.successText());
                body.add(ok);
            } else {
                Map<String, List<ProductoResponse>> grupos = new LinkedHashMap<>();
                for (ProductoResponse p : criticos) {
                    grupos.computeIfAbsent(p.proveedor(), k -> new ArrayList<>()).add(p);
                }

                for (Map.Entry<String, List<ProductoResponse>> entry : grupos.entrySet()) {
                    UiComponents.RoundedPanel card = new UiComponents.RoundedPanel();
                    card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
                    card.setBorder(new EmptyBorder(14, 16, 14, 16));
                    card.setAlignmentX(Component.LEFT_ALIGNMENT);

                    Proveedor info = provMap.get(entry.getKey());
                    String tel = info != null ? " · Teléfono: " + info.getTelefono() + " (" + info.getEspecialidad() + ")" : "";
                    JLabel provLbl = new JLabel("🚚 " + entry.getKey() + tel);
                    provLbl.setFont(ThemeManager.subtitle());
                    provLbl.setForeground(ThemeManager.textPrimary());
                    provLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
                    card.add(provLbl);
                    card.add(Box.createVerticalStrut(10));

                    for (ProductoResponse p : entry.getValue()) {
                        JPanel row = new JPanel(new BorderLayout(10, 0));
                        row.setOpaque(false);
                        row.setBorder(new EmptyBorder(6, 0, 6, 0));
                        row.setAlignmentX(Component.LEFT_ALIGNMENT);

                        JLabel pLbl = new JLabel(p.nombre() + " (" + p.codigo() + ") — " + p.ubicacion()
                                + " · Stock: " + p.stock() + " u. · Costo: " + UiComponents.money(p.costoUnitario()));
                        pLbl.setFont(ThemeManager.body());
                        pLbl.setForeground(ThemeManager.textPrimary());

                        JButton repBtn = UiComponents.button("+ Reponer", UiComponents.ButtonVariant.PRIMARY);
                        repBtn.addActionListener(ev -> showReponerDialog(dialog, productoService, p, () -> {
                            if (onUpdated != null) onUpdated.run();
                            rebuildRef[0].run();
                        }));

                        row.add(pLbl, BorderLayout.CENTER);
                        row.add(repBtn, BorderLayout.EAST);
                        card.add(row);
                    }
                    body.add(card);
                    body.add(Box.createVerticalStrut(12));
                }
            }

            JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            foot.setOpaque(false);
            foot.setAlignmentX(Component.LEFT_ALIGNMENT);
            JButton closeBtn = UiComponents.button("Cerrar", UiComponents.ButtonVariant.SECONDARY);
            closeBtn.addActionListener(e -> dialog.dispose());
            foot.add(closeBtn);
            body.add(foot);

            JScrollPane scroll = new JScrollPane(body);
            scroll.setBorder(null);
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            dialog.setContentPane(scroll);
            dialog.revalidate();
            dialog.repaint();
        };

        rebuildRef[0].run();
        dialog.setVisible(true);
    }
}
