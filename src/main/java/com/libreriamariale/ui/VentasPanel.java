package com.libreriamariale.ui;

import com.libreriamariale.dto.*;
import com.libreriamariale.model.MedioPago;
import com.libreriamariale.model.Rol;
import com.libreriamariale.service.ProductoService;
import com.libreriamariale.service.VentaService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class VentasPanel extends JPanel implements RefreshablePanel {

    private static class CartItem {
        ProductoResponse producto;
        int cantidad;

        CartItem(ProductoResponse producto, int cantidad) {
            this.producto = producto;
            this.cantidad = cantidad;
        }
    }

    private final UsuarioResponse user;
    private final ProductoService productoService;
    private final VentaService ventaService;
    private final Runnable onSaleCompleted;

    private List<ProductoResponse> allProducts = List.of();
    private final List<CartItem> cart = new ArrayList<>();
    private String stockAlert = "";
    private MedioPago medioPago = MedioPago.EFECTIVO;
    private String montoRecibidoText = "";
    private boolean yapeConfirmado = false;

    private JTextField searchField;
    private JPanel catalogListPanel;
    private JPanel cartContainerPanel;

    public VentasPanel(UsuarioResponse user, ProductoService productoService,
                       VentaService ventaService, Runnable onSaleCompleted) {
        this.user = user;
        this.productoService = productoService;
        this.ventaService = ventaService;
        this.onSaleCompleted = onSaleCompleted;
        setLayout(new BorderLayout());
        refresh();
    }

    private void buildShell() {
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
        JLabel title = new JLabel("Registrar venta");
        title.setFont(ThemeManager.title());
        title.setForeground(ThemeManager.textPrimary());
        JLabel sub = new JLabel("Flujo rápido en 3 pasos: 1) Busca y agrega productos · 2) Elige Efectivo o Yape · 3) Confirma la venta.");
        sub.setFont(ThemeManager.small());
        sub.setForeground(ThemeManager.textSecondary());
        hLeft.add(title);
        hLeft.add(sub);

        JLabel dateLbl = new JLabel("📅 " + UiComponents.todayLong());
        dateLbl.setFont(ThemeManager.smallBold());
        dateLbl.setForeground(ThemeManager.textPrimary());
        header.add(hLeft, BorderLayout.WEST);
        header.add(dateLbl, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Split 2 columnas: Catálogo (izq) | Carrito y Cobro (der)
        JPanel split = new JPanel(new GridLayout(1, 2, 18, 0));
        split.setOpaque(false);

        // Izquierda: Catálogo rápido
        UiComponents.RoundedPanel leftCard = new UiComponents.RoundedPanel();
        leftCard.setLayout(new BorderLayout(0, 12));
        leftCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel leftTop = new JPanel();
        leftTop.setLayout(new BoxLayout(leftTop, BoxLayout.Y_AXIS));
        leftTop.setOpaque(false);
        JLabel lTitle = new JLabel("1. Agregar productos");
        lTitle.setFont(ThemeManager.subtitle());
        lTitle.setForeground(ThemeManager.textPrimary());
        lTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lSub = new JLabel("Busca por nombre o código. Presiona F2 en cualquier momento.");
        lSub.setFont(ThemeManager.small());
        lSub.setForeground(ThemeManager.textSecondary());
        lSub.setBorder(new EmptyBorder(2, 0, 10, 0));
        lSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        searchField = UiComponents.textField("Buscar producto o código (F2)...");
        searchField.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { renderCatalog(); }
            @Override public void removeUpdate(DocumentEvent e) { renderCatalog(); }
            @Override public void changedUpdate(DocumentEvent e) { renderCatalog(); }
        });

        leftTop.add(lTitle);
        leftTop.add(lSub);
        leftTop.add(searchField);
        leftCard.add(leftTop, BorderLayout.NORTH);

        catalogListPanel = new JPanel();
        catalogListPanel.setLayout(new BoxLayout(catalogListPanel, BoxLayout.Y_AXIS));
        catalogListPanel.setBackground(ThemeManager.bgSurface());
        JScrollPane spCat = new JScrollPane(catalogListPanel);
        spCat.setBorder(null);
        spCat.getVerticalScrollBar().setUnitIncrement(16);
        leftCard.add(spCat, BorderLayout.CENTER);

        // Derecha: Carrito + Pago
        cartContainerPanel = new JPanel(new BorderLayout());
        cartContainerPanel.setOpaque(false);

        split.add(leftCard);
        split.add(cartContainerPanel);
        root.add(split, BorderLayout.CENTER);
        add(root, BorderLayout.CENTER);
    }

    private CartItem findCartItem(Long productId) {
        return cart.stream().filter(i -> i.producto.id().equals(productId)).findFirst().orElse(null);
    }

    private void addToCart(ProductoResponse prod) {
        stockAlert = "";
        if (prod.stock() <= 0) {
            stockAlert = "No hay stock disponible de " + prod.nombre() + " (0 unidades).";
            renderCart();
            return;
        }
        CartItem existing = findCartItem(prod.id());
        if (existing != null) {
            if (existing.cantidad >= prod.stock()) {
                stockAlert = "Cantidad solicitada supera el stock disponible (" + prod.stock() + " unidades) para " + prod.nombre() + ".";
                renderCart();
                return;
            }
            existing.cantidad++;
        } else {
            cart.add(new CartItem(prod, 1));
        }
        renderCatalog();
        renderCart();
    }

    private void setCartQty(Long prodId, int newQty) {
        CartItem item = findCartItem(prodId);
        if (item == null) return;
        if (newQty <= 0) {
            cart.remove(item);
            stockAlert = "";
        } else if (newQty > item.producto.stock()) {
            item.cantidad = item.producto.stock();
            stockAlert = "Cantidad solicitada supera el stock disponible (" + item.producto.stock() + " unidades) para " + item.producto.nombre() + ".";
        } else {
            item.cantidad = newQty;
            stockAlert = "";
        }
        renderCatalog();
        renderCart();
    }

    private void renderCatalog() {
        catalogListPanel.removeAll();
        String q = searchField != null ? searchField.getText().trim().toLowerCase() : "";
        List<ProductoResponse> filtered = allProducts.stream()
                .filter(p -> q.isEmpty()
                        || p.nombre().toLowerCase().contains(q)
                        || p.codigo().toLowerCase().contains(q)
                        || p.categoria().toLowerCase().contains(q))
                .toList();

        if (filtered.isEmpty()) {
            JLabel empty = new JLabel("No se encontraron productos para \"" + q + "\".");
            empty.setFont(ThemeManager.body());
            empty.setForeground(ThemeManager.textSecondary());
            empty.setBorder(new EmptyBorder(14, 6, 14, 6));
            catalogListPanel.add(empty);
        } else {
            for (ProductoResponse p : filtered) {
                CartItem inCart = findCartItem(p.id());
                int qtyInCart = inCart != null ? inCart.cantidad : 0;
                boolean agotado = p.stock() <= 0;
                boolean alTope = qtyInCart >= p.stock();

                UiComponents.RoundedPanel row = new UiComponents.RoundedPanel(
                        10, agotado ? ThemeManager.bgSubtle() : ThemeManager.bgSurface(), ThemeManager.border());
                row.setLayout(new BorderLayout(10, 0));
                row.setBorder(new EmptyBorder(10, 12, 10, 12));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);

                JPanel info = new JPanel();
                info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
                info.setOpaque(false);
                JLabel name = new JLabel(p.nombre() + " (" + p.codigo() + ")");
                name.setFont(ThemeManager.bodyBold());
                name.setForeground(ThemeManager.textPrimary());
                String extra = qtyInCart > 0 ? " · En carrito: " + qtyInCart : "";
                JLabel meta = new JLabel(UiComponents.money(p.precio()) + " · " + p.stock() + " disponibles · " + p.ubicacion() + extra);
                meta.setFont(ThemeManager.small());
                meta.setForeground(ThemeManager.textSecondary());
                info.add(name);
                info.add(meta);

                String btnText = agotado ? "Agotado" : (alTope ? "Máx. stock" : "+ Agregar");
                JButton addBtn = UiComponents.button(btnText, agotado ? UiComponents.ButtonVariant.SECONDARY : UiComponents.ButtonVariant.OUTLINE_PRIMARY);
                addBtn.setEnabled(!agotado && !alTope);
                addBtn.addActionListener(e -> addToCart(p));

                row.add(info, BorderLayout.CENTER);
                row.add(addBtn, BorderLayout.EAST);
                catalogListPanel.add(row);
                catalogListPanel.add(Box.createVerticalStrut(8));
            }
        }
        catalogListPanel.revalidate();
        catalogListPanel.repaint();
    }

    private void renderCart() {
        cartContainerPanel.removeAll();

        BigDecimal total = cart.stream()
                .map(i -> i.producto.precio().multiply(BigDecimal.valueOf(i.cantidad)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int totalUnits = cart.stream().mapToInt(i -> i.cantidad).sum();

        UiComponents.RoundedPanel card = new UiComponents.RoundedPanel();
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        // Top del carrito
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel tLeft = new JPanel();
        tLeft.setLayout(new BoxLayout(tLeft, BoxLayout.Y_AXIS));
        tLeft.setOpaque(false);
        JLabel cTitle = new JLabel("2. Productos de la venta");
        cTitle.setFont(ThemeManager.subtitle());
        cTitle.setForeground(ThemeManager.textPrimary());
        JLabel cSub = new JLabel(cart.size() + " productos · " + totalUnits + " unidades");
        cSub.setFont(ThemeManager.small());
        cSub.setForeground(ThemeManager.textSecondary());
        tLeft.add(cTitle);
        tLeft.add(cSub);
        top.add(tLeft, BorderLayout.WEST);

        if (!cart.isEmpty()) {
            JButton clearBtn = UiComponents.button("Vaciar carrito", UiComponents.ButtonVariant.SECONDARY);
            clearBtn.addActionListener(e -> {
                cart.clear();
                stockAlert = "";
                montoRecibidoText = "";
                yapeConfirmado = false;
                renderCatalog();
                renderCart();
            });
            top.add(clearBtn, BorderLayout.EAST);
        }

        // Centro scrolleable: alerta + lista de items
        JPanel centerBox = new JPanel();
        centerBox.setLayout(new BoxLayout(centerBox, BoxLayout.Y_AXIS));
        centerBox.setBackground(ThemeManager.bgSurface());

        if (!stockAlert.isEmpty()) {
            UiComponents.RoundedPanel err = new UiComponents.RoundedPanel(10, ThemeManager.dangerBg(), ThemeManager.dangerText());
            err.setLayout(new BorderLayout());
            err.setBorder(new EmptyBorder(10, 12, 10, 12));
            err.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
            err.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel errLbl = new JLabel("<html>⚠️ " + stockAlert + "</html>");
            errLbl.setFont(ThemeManager.smallBold());
            errLbl.setForeground(ThemeManager.dangerText());
            err.add(errLbl, BorderLayout.CENTER);
            centerBox.add(err);
            centerBox.add(Box.createVerticalStrut(10));
        }

        if (cart.isEmpty()) {
            JLabel empty = new JLabel("El carrito está vacío. Selecciona productos de la izquierda para iniciar la venta.");
            empty.setFont(ThemeManager.body());
            empty.setForeground(ThemeManager.textSecondary());
            empty.setBorder(new EmptyBorder(20, 8, 20, 8));
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            centerBox.add(empty);
        } else {
            for (CartItem item : cart) {
                JPanel row = new JPanel(new BorderLayout(8, 0));
                row.setBackground(ThemeManager.bgSurface());
                row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeManager.border()));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
                row.setAlignmentX(Component.LEFT_ALIGNMENT);

                JPanel pInfo = new JPanel();
                pInfo.setLayout(new BoxLayout(pInfo, BoxLayout.Y_AXIS));
                pInfo.setOpaque(false);
                JLabel pName = new JLabel(item.producto.nombre());
                pName.setFont(ThemeManager.bodyBold());
                pName.setForeground(ThemeManager.textPrimary());
                BigDecimal sub = item.producto.precio().multiply(BigDecimal.valueOf(item.cantidad));
                JLabel pMeta = new JLabel(UiComponents.money(item.producto.precio()) + " c/u · Subtotal: "
                        + UiComponents.money(sub) + " (Stock: " + item.producto.stock() + ")");
                pMeta.setFont(ThemeManager.small());
                pMeta.setForeground(ThemeManager.textSecondary());
                pInfo.add(pName);
                pInfo.add(pMeta);

                JPanel qtyPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 8));
                qtyPanel.setOpaque(false);

                JButton btnMinus = UiComponents.button("−", UiComponents.ButtonVariant.SECONDARY);
                btnMinus.setPreferredSize(new Dimension(44, 44));
                btnMinus.addActionListener(e -> setCartQty(item.producto.id(), item.cantidad - 1));

                JTextField qtyField = UiComponents.textField("Cant.");
                qtyField.setHorizontalAlignment(SwingConstants.CENTER);
                qtyField.setPreferredSize(new Dimension(58, 44));
                qtyField.setText(String.valueOf(item.cantidad));
                qtyField.addActionListener(e -> {
                    try {
                        setCartQty(item.producto.id(), Integer.parseInt(qtyField.getText().trim()));
                    } catch (NumberFormatException ex) {
                        qtyField.setText(String.valueOf(item.cantidad));
                    }
                });
                qtyField.addFocusListener(new java.awt.event.FocusAdapter() {
                    @Override
                    public void focusLost(java.awt.event.FocusEvent e) {
                        try {
                            int v = Integer.parseInt(qtyField.getText().trim());
                            if (v != item.cantidad) setCartQty(item.producto.id(), v);
                        } catch (NumberFormatException ex) {
                            qtyField.setText(String.valueOf(item.cantidad));
                        }
                    }
                });

                JButton btnPlus = UiComponents.button("+", UiComponents.ButtonVariant.SECONDARY);
                btnPlus.setPreferredSize(new Dimension(44, 44));
                btnPlus.setEnabled(item.cantidad < item.producto.stock());
                btnPlus.addActionListener(e -> setCartQty(item.producto.id(), item.cantidad + 1));

                JButton btnDel = UiComponents.button("✕", UiComponents.ButtonVariant.OUTLINE_DANGER);
                btnDel.setPreferredSize(new Dimension(44, 44));
                btnDel.addActionListener(e -> setCartQty(item.producto.id(), 0));

                qtyPanel.add(btnMinus);
                qtyPanel.add(qtyField);
                qtyPanel.add(btnPlus);
                qtyPanel.add(btnDel);

                row.add(pInfo, BorderLayout.CENTER);
                row.add(qtyPanel, BorderLayout.EAST);
                centerBox.add(row);
            }
        }

        // Panel inferior fijo: Total + Medio de pago + Confirmar
        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setOpaque(false);

        JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setOpaque(false);
        totalRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 0, 1, 0, ThemeManager.border()),
                new EmptyBorder(10, 0, 10, 0)));
        totalRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel tLbl = new JLabel("Total a cobrar");
        tLbl.setFont(ThemeManager.subtitle());
        tLbl.setForeground(ThemeManager.textPrimary());
        JLabel tVal = new JLabel(UiComponents.money(total));
        tVal.setFont(ThemeManager.kpiValue());
        tVal.setForeground(ThemeManager.primary());
        totalRow.add(tLbl, BorderLayout.WEST);
        totalRow.add(tVal, BorderLayout.EAST);
        bottom.add(totalRow);
        bottom.add(Box.createVerticalStrut(10));

        // Selector Efectivo / Yape
        JPanel payToggle = new JPanel(new GridLayout(1, 2, 10, 0));
        payToggle.setOpaque(false);
        payToggle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        payToggle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnEfec = UiComponents.button("💵 Efectivo",
                medioPago == MedioPago.EFECTIVO ? UiComponents.ButtonVariant.PRIMARY : UiComponents.ButtonVariant.SECONDARY);
        JButton btnYape = UiComponents.button("📱 Yape",
                medioPago == MedioPago.YAPE ? UiComponents.ButtonVariant.PRIMARY : UiComponents.ButtonVariant.SECONDARY);
        btnEfec.addActionListener(e -> {
            medioPago = MedioPago.EFECTIVO;
            montoRecibidoText = "";
            yapeConfirmado = false;
            renderCart();
        });
        btnYape.addActionListener(e -> {
            medioPago = MedioPago.YAPE;
            montoRecibidoText = "";
            yapeConfirmado = false;
            renderCart();
        });
        payToggle.add(btnEfec);
        payToggle.add(btnYape);
        bottom.add(payToggle);
        bottom.add(Box.createVerticalStrut(10));

        // Detalle de pago
        boolean efectivoInsuficiente = false;
        BigDecimal recibidoParsed = total;

        UiComponents.RoundedPanel payPanel = new UiComponents.RoundedPanel(10, ThemeManager.bgSubtle(), ThemeManager.border());
        payPanel.setLayout(new BoxLayout(payPanel, BoxLayout.Y_AXIS));
        payPanel.setBorder(new EmptyBorder(12, 14, 12, 14));
        payPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnConfirm = UiComponents.button("✓ 3. Confirmar venta (" + UiComponents.money(total) + ")", UiComponents.ButtonVariant.PRIMARY);
        btnConfirm.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnConfirm.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        if (medioPago == MedioPago.EFECTIVO) {
            JLabel cLbl = new JLabel("Calculadora de vuelto – Monto recibido (S/):");
            cLbl.setFont(ThemeManager.smallBold());
            cLbl.setForeground(ThemeManager.textPrimary());
            cLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            payPanel.add(cLbl);
            payPanel.add(Box.createVerticalStrut(6));

            JTextField tfRec = UiComponents.textField(total.toPlainString());
            tfRec.setText(montoRecibidoText);
            tfRec.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            tfRec.setAlignmentX(Component.LEFT_ALIGNMENT);
            payPanel.add(tfRec);
            payPanel.add(Box.createVerticalStrut(8));

            JPanel quickBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            quickBtns.setOpaque(false);
            quickBtns.setAlignmentX(Component.LEFT_ALIGNMENT);
            for (String qVal : new String[]{"Exacto", "10", "20", "50", "100"}) {
                JButton qb = UiComponents.button("Exacto".equals(qVal) ? "Exacto" : "S/ " + qVal, UiComponents.ButtonVariant.SECONDARY);
                qb.setPreferredSize(new Dimension(82, 40));
                qb.addActionListener(e -> {
                    montoRecibidoText = "Exacto".equals(qVal) ? total.toPlainString() : qVal;
                    renderCart();
                });
                quickBtns.add(qb);
            }
            payPanel.add(quickBtns);
            payPanel.add(Box.createVerticalStrut(8));

            if (!montoRecibidoText.isBlank()) {
                try {
                    recibidoParsed = new BigDecimal(montoRecibidoText.replace(",", "."));
                    if (recibidoParsed.compareTo(total) < 0) efectivoInsuficiente = true;
                } catch (NumberFormatException ex) {
                    efectivoInsuficiente = true;
                }
            }

            BigDecimal vuelto = efectivoInsuficiente ? BigDecimal.ZERO : recibidoParsed.subtract(total).max(BigDecimal.ZERO);
            JLabel vueltoLbl = new JLabel(efectivoInsuficiente
                    ? "⚠️ El monto recibido es menor al total (" + UiComponents.money(total) + ")."
                    : "Vuelto a entregar: " + UiComponents.money(cart.isEmpty() ? BigDecimal.ZERO : vuelto));
            vueltoLbl.setFont(ThemeManager.bodyBold());
            vueltoLbl.setForeground(efectivoInsuficiente ? ThemeManager.dangerText() : ThemeManager.successText());
            vueltoLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            payPanel.add(vueltoLbl);

            tfRec.getDocument().addDocumentListener(new DocumentListener() {
                private void updateLive() {
                    montoRecibidoText = tfRec.getText().trim();
                    try {
                        BigDecimal r = montoRecibidoText.isEmpty() ? total : new BigDecimal(montoRecibidoText.replace(",", "."));
                        boolean insuf = r.compareTo(total) < 0;
                        vueltoLbl.setText(insuf
                                ? "⚠️ El monto recibido es menor al total (" + UiComponents.money(total) + ")."
                                : "Vuelto a entregar: " + UiComponents.money(cart.isEmpty() ? BigDecimal.ZERO : r.subtract(total)));
                        vueltoLbl.setForeground(insuf ? ThemeManager.dangerText() : ThemeManager.successText());
                        btnConfirm.setEnabled(!cart.isEmpty() && !insuf);
                    } catch (NumberFormatException ex) {
                        vueltoLbl.setText("⚠️ Ingresa un monto numérico válido.");
                        vueltoLbl.setForeground(ThemeManager.dangerText());
                        btnConfirm.setEnabled(false);
                    }
                }
                @Override public void insertUpdate(DocumentEvent e) { updateLive(); }
                @Override public void removeUpdate(DocumentEvent e) { updateLive(); }
                @Override public void changedUpdate(DocumentEvent e) { updateLive(); }
            });
        } else {
            JPanel yapeRow = new JPanel(new BorderLayout(14, 0));
            yapeRow.setOpaque(false);
            yapeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            yapeRow.add(new UiComponents.YapeQrPanel(), BorderLayout.WEST);

            JPanel yRight = new JPanel();
            yRight.setLayout(new BoxLayout(yRight, BoxLayout.Y_AXIS));
            yRight.setOpaque(false);
            JLabel yTitle = new JLabel("Yape – Librería Mariale");
            yTitle.setFont(ThemeManager.bodyBold());
            yTitle.setForeground(ThemeManager.yapeText());
            JLabel yDesc = new JLabel("<html>Muestra el código QR al cliente por <b>" + UiComponents.money(total) + "</b> y verifica el pago en tu celular.</html>");
            yDesc.setFont(ThemeManager.small());
            yDesc.setForeground(ThemeManager.textPrimary());

            JCheckBox chkYape = new JCheckBox("Confirmé la recepción del pago por Yape", yapeConfirmado);
            chkYape.setOpaque(false);
            chkYape.setFont(ThemeManager.bodyBold());
            chkYape.setForeground(ThemeManager.textPrimary());
            chkYape.addActionListener(e -> {
                yapeConfirmado = chkYape.isSelected();
                btnConfirm.setEnabled(!cart.isEmpty() && yapeConfirmado);
            });

            yRight.add(yTitle);
            yRight.add(Box.createVerticalStrut(4));
            yRight.add(yDesc);
            yRight.add(Box.createVerticalStrut(8));
            yRight.add(chkYape);
            yapeRow.add(yRight, BorderLayout.CENTER);
            payPanel.add(yapeRow);
        }

        bottom.add(payPanel);
        bottom.add(Box.createVerticalStrut(12));

        boolean canConfirm = !cart.isEmpty()
                && !(medioPago == MedioPago.EFECTIVO && efectivoInsuficiente)
                && !(medioPago == MedioPago.YAPE && !yapeConfirmado);
        btnConfirm.setEnabled(canConfirm);
        btnConfirm.addActionListener(e -> confirmarVenta(total));
        bottom.add(btnConfirm);

        JScrollPane spCart = new JScrollPane(centerBox);
        spCart.setBorder(null);
        spCart.getVerticalScrollBar().setUnitIncrement(16);

        card.add(top, BorderLayout.NORTH);
        card.add(spCart, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);

        cartContainerPanel.add(card, BorderLayout.CENTER);
        cartContainerPanel.revalidate();
        cartContainerPanel.repaint();
    }

    private void confirmarVenta(BigDecimal total) {
        try {
            List<VentaItemRequest> items = cart.stream()
                    .map(i -> new VentaItemRequest(i.producto.id(), i.cantidad))
                    .toList();
            BigDecimal recibido = null;
            if (medioPago == MedioPago.EFECTIVO && !montoRecibidoText.isBlank()) {
                recibido = new BigDecimal(montoRecibidoText.replace(",", "."));
            }
            VentaResponse venta = ventaService.registrarVenta(
                    new VentaRequest(items, medioPago, recibido), user.username());

            cart.clear();
            stockAlert = "";
            montoRecibidoText = "";
            yapeConfirmado = false;

            showConfirmacionDialog(venta);
            refresh();
            if (onSaleCompleted != null) onSaleCompleted.run();
        } catch (Exception ex) {
            stockAlert = ex.getMessage();
            renderCart();
        }
    }

    private void showConfirmacionDialog(VentaResponse v) {
        StringBuilder sb = new StringBuilder();
        sb.append("Venta registrada correctamente\n\n");
        sb.append("Número de venta: ").append(v.numeroVenta()).append("\n");
        sb.append("Fecha y hora: ").append(UiComponents.formatDateTime(v.fechaHora())).append("\n");
        sb.append("Atendido por: ").append(v.vendedor()).append("\n");
        sb.append("Medio de pago: ").append(v.medioPago() == MedioPago.YAPE ? "Yape" : "Efectivo").append("\n");
        if (v.medioPago() == MedioPago.EFECTIVO && v.montoRecibido() != null) {
            sb.append("Monto recibido: ").append(UiComponents.money(v.montoRecibido())).append("\n");
            sb.append("Vuelto entregado: ").append(UiComponents.money(v.vuelto())).append("\n");
        }
        sb.append("Total cobrado: ").append(UiComponents.money(v.total())).append("\n\n");
        sb.append("Productos descontados:\n");
        for (VentaResponse.DetalleItem d : v.detalles()) {
            sb.append("  • ").append(d.nombreProducto()).append(" × ").append(d.cantidad())
                    .append(" = ").append(UiComponents.money(d.subtotal())).append("\n");
        }
        sb.append("\n✓ El inventario se ha actualizado automáticamente en MySQL.");

        JOptionPane.showMessageDialog(this, sb.toString(), "Confirmación de venta – " + v.numeroVenta(),
                JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    public void refresh() {
        allProducts = productoService.listar(null, null, null, user.rol() == Rol.PROPIETARIA);
        buildShell();
        renderCatalog();
        renderCart();
        revalidate();
        repaint();
    }

    @Override
    public JTextField getSearchField() {
        return searchField;
    }
}
