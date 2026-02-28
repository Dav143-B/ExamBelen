import Program.*; // <-- CONECTA ESTA CLASE CON TU CARPETA PROGRAM

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class SistemaVentasUI extends JFrame {

    private List<Producto> inventario = new ArrayList<>();
    private GestionVentas gestionVentas;
    private Usuario usuarioActual;

    private JTextField txtBusqueda, txtCliente, txtRuc, txtCantidadVenta, txtDescuentoVenta, txtMontoPagado;
    private JLabel lblProdSelec, lblPrecioSelec, lblSubtotal, lblImpuesto, lblTotal, lblCambio;
    private JCheckBox chkIncluyeIva;
    private JRadioButton rbCancelado, rbPendiente;
    private JTable tablaVentas, tablaInventario, tablaHistorial, tablaUsuarios;
    private DefaultTableModel modeloVentas, modeloInventario, modeloHistorial, modeloUsuarios;
    private Producto productoSeleccionadoActual = null;

    private JTextField txtCodInv, txtNomInv, txtPrecioInv, txtStockInv;

    // Variables para el Autocompletado
    private JPopupMenu popupSugerencias;
    private boolean isSelecting = false;
    private int indexSugerencia = -1;

    // --- NUEVA PALETA DE COLORES (ROJO, AMARILLO, BLANCO) ---
    private Color COLOR_PRIMARIO_RED = new Color(190, 0, 0);
    private Color COLOR_SECUNDARIO_YELLOW = new Color(255, 204, 0);
    private Color COLOR_BG_BLANCO = Color.WHITE;
    private Color COLOR_TEXTO_HEADER = Color.WHITE;
    private Color COLOR_TEXTO_NORMAL = Color.BLACK;

    public SistemaVentasUI(Usuario user, GestionVentas gestion) {
        this.usuarioActual = user;
        this.gestionVentas = gestion;
        cargarInventarioLocal();

        setTitle("Sistema Integrado de Gestión Comercial | Usuario: " + user.getUsername());
        setSize(1180, 780);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(COLOR_BG_BLANCO);

        // --- BARRA SUPERIOR ---
        JPanel pnlHeader = new JPanel(new BorderLayout());
        pnlHeader.setBackground(COLOR_PRIMARIO_RED);
        pnlHeader.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel lblTituloSoft = new JLabel("MÓDULO DE VENTAS E INVENTARIO");
        lblTituloSoft.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblTituloSoft.setForeground(COLOR_TEXTO_HEADER);
        pnlHeader.add(lblTituloSoft, BorderLayout.WEST);

        JPanel pnlUserActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        pnlUserActions.setOpaque(false);

        JLabel lblUser = new JLabel("👤 " + user.getUsername() + " [" + user.getRol() + "]");
        lblUser.setForeground(COLOR_TEXTO_HEADER);
        lblUser.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        JButton btnLogout = new JButton("🚪 CERRAR SESIÓN");
        estilarBoton(btnLogout, COLOR_SECUNDARIO_YELLOW, Color.BLACK, false);
        btnLogout.addActionListener(e -> { dispose(); reiniciarApp(); });

        pnlUserActions.add(lblUser);
        pnlUserActions.add(btnLogout);
        pnlHeader.add(pnlUserActions, BorderLayout.EAST);

        add(pnlHeader, BorderLayout.NORTH);

        // --- PESTAÑAS ---
        JTabbedPane pestañas = new JTabbedPane();
        pestañas.setFont(new Font("Segoe UI", Font.BOLD, 14));
        pestañas.setBackground(COLOR_BG_BLANCO);

        pestañas.addTab("🛒 PUNTO DE VENTA", crearPanelVentas());
        pestañas.addTab("📁 HISTORIAL DE DOCUMENTOS", crearPanelHistorial());
        pestañas.addTab("📦 GESTIÓN DE INVENTARIO", crearPanelInventario());
        if (user.getRol().equals("ADMIN")) { pestañas.addTab("👥 CONTROL DE USUARIOS", crearPanelUsuarios()); }
        add(pestañas, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { guardarInventarioLocal(); }
        });
    }

    private void estilarBoton(JButton btn, Color bg, Color fg, boolean bold) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createRaisedBevelBorder());
        btn.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, 12));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private TitledBorder crearBordeTitulo(String titulo) {
        TitledBorder borde = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(COLOR_PRIMARIO_RED, 2), titulo
        );
        borde.setTitleFont(new Font("Segoe UI", Font.BOLD, 13));
        borde.setTitleColor(COLOR_PRIMARIO_RED);
        return borde;
    }

    private void estilarTabla(JTable tabla) {
        tabla.setRowHeight(25);
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabla.setSelectionBackground(COLOR_SECUNDARIO_YELLOW);
        tabla.setSelectionForeground(Color.BLACK);
        tabla.setGridColor(Color.LIGHT_GRAY);

        JTableHeader header = tabla.getTableHeader();
        header.setBackground(COLOR_PRIMARIO_RED);
        header.setForeground(COLOR_TEXTO_HEADER);
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
    }

    private static void reiniciarApp() {
        SwingUtilities.invokeLater(() -> {
            GestionVentas g = new GestionVentas();
            main(null);
        });
    }

    private void guardarInventarioLocal() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("inventario.dat"))) { oos.writeObject(inventario); } catch (Exception e) {}
    }

    @SuppressWarnings("unchecked")
    private void cargarInventarioLocal() {
        File archivo = new File("inventario.dat");
        if (archivo.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(archivo))) { inventario = (List<Producto>) ois.readObject(); } catch (Exception e) {}
        }
    }

    // ==========================================
    // PANEL VENTAS
    // ==========================================
    private JPanel crearPanelVentas() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.setBackground(COLOR_BG_BLANCO);

        JPanel pnlNorteVentas = new JPanel(new BorderLayout(10, 10));
        pnlNorteVentas.setOpaque(false);

        JPanel pnlDatosCliente = new JPanel(new GridLayout(2, 2, 5, 5));
        pnlDatosCliente.setBorder(crearBordeTitulo("1. Datos de Facturación"));
        pnlDatosCliente.setBackground(COLOR_BG_BLANCO);
        pnlDatosCliente.add(new JLabel(" Nombre Cliente:")); txtCliente = new JTextField(); pnlDatosCliente.add(txtCliente);
        pnlDatosCliente.add(new JLabel(" RUC / CI:")); txtRuc = new JTextField(); pnlDatosCliente.add(txtRuc);
        pnlNorteVentas.add(pnlDatosCliente, BorderLayout.WEST);

        JPanel pnlConfigVenta = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        pnlConfigVenta.setBorder(crearBordeTitulo("Configuración"));
        pnlConfigVenta.setBackground(COLOR_BG_BLANCO);
        chkIncluyeIva = new JCheckBox("Grabar IVA (15%)", true); chkIncluyeIva.setBackground(COLOR_BG_BLANCO);
        rbCancelado = new JRadioButton("Cancelado", true); rbCancelado.setBackground(COLOR_BG_BLANCO);
        rbPendiente = new JRadioButton("Pendiente"); rbPendiente.setBackground(COLOR_BG_BLANCO);
        ButtonGroup bgEstado = new ButtonGroup(); bgEstado.add(rbCancelado); bgEstado.add(rbPendiente);
        pnlConfigVenta.add(chkIncluyeIva); pnlConfigVenta.add(Box.createHorizontalStrut(10)); pnlConfigVenta.add(rbCancelado); pnlConfigVenta.add(rbPendiente);
        pnlNorteVentas.add(pnlConfigVenta, BorderLayout.CENTER);

        panel.add(pnlNorteVentas, BorderLayout.NORTH);

        JPanel pnlCentroVentas = new JPanel(new BorderLayout(10, 10));
        pnlCentroVentas.setOpaque(false);

        JPanel pnlBuscadorCont = new JPanel(new BorderLayout(5, 5));
        pnlBuscadorCont.setBorder(crearBordeTitulo("2. Selección de Productos (Flechas ↓↑ Navegan, ENTER Agrega)"));
        pnlBuscadorCont.setBackground(COLOR_BG_BLANCO);

        JPanel pnlInputBusq = new JPanel(new FlowLayout(FlowLayout.LEFT)); pnlInputBusq.setOpaque(false);
        pnlInputBusq.add(new JLabel("🔍 Código o Nombre: ")); txtBusqueda = new JTextField(25); pnlInputBusq.add(txtBusqueda);

        JButton btnBuscar = new JButton("BUSCAR"); estilarBoton(btnBuscar, COLOR_SECUNDARIO_YELLOW, Color.BLACK, true);
        pnlInputBusq.add(btnBuscar);
        pnlBuscadorCont.add(pnlInputBusq, BorderLayout.CENTER);

        JPanel pnlInfoProd = new JPanel(new GridLayout(2, 1)); pnlInfoProd.setOpaque(false);
        lblProdSelec = new JLabel("[Ningún producto seleccionado]"); lblProdSelec.setFont(new Font("Segoe UI", Font.BOLD, 12)); lblProdSelec.setForeground(COLOR_PRIMARIO_RED);
        lblPrecioSelec = new JLabel("Precio Ref: $0.00"); lblPrecioSelec.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        pnlInfoProd.add(lblProdSelec); pnlInfoProd.add(lblPrecioSelec);
        pnlBuscadorCont.add(pnlInfoProd, BorderLayout.EAST);

        pnlCentroVentas.add(pnlBuscadorCont, BorderLayout.NORTH);

        String[] colsVentas = {"Cód.", "Descripción del ítem", "Cant.", "P. Unit", "Desc.", "Importe"};
        modeloVentas = new DefaultTableModel(colsVentas, 0) { @Override public boolean isCellEditable(int r, int c) { return c == 2 || c == 4; } };
        tablaVentas = new JTable(modeloVentas);
        estilarTabla(tablaVentas);
        pnlCentroVentas.add(new JScrollPane(tablaVentas), BorderLayout.CENTER);

        JPanel pnlAccionesCarrito = new JPanel(new GridBagLayout());
        pnlAccionesCarrito.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        pnlAccionesCarrito.setBackground(COLOR_BG_BLANCO);
        GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(5, 5, 5, 5); gbc.fill = GridBagConstraints.HORIZONTAL; gbc.gridx = 0;

        gbc.gridy = 0; pnlAccionesCarrito.add(new JLabel("Cantidad:"), gbc);
        gbc.gridy = 1; txtCantidadVenta = new JTextField("1"); txtCantidadVenta.setFont(new Font("Segoe UI", Font.BOLD, 14)); txtCantidadVenta.setHorizontalAlignment(JTextField.CENTER); pnlAccionesCarrito.add(txtCantidadVenta, gbc);
        gbc.gridy = 2; pnlAccionesCarrito.add(new JLabel("Desc. %:"), gbc);
        gbc.gridy = 3; txtDescuentoVenta = new JTextField("0"); txtDescuentoVenta.setHorizontalAlignment(JTextField.CENTER); pnlAccionesCarrito.add(txtDescuentoVenta, gbc);

        gbc.gridy = 4; gbc.insets = new Insets(20, 5, 5, 5);
        JButton btnAgregarCarrito = new JButton("ADD ITEM"); estilarBoton(btnAgregarCarrito, COLOR_PRIMARIO_RED, COLOR_TEXTO_HEADER, true);
        btnAgregarCarrito.setFont(new Font("Segoe UI", Font.BOLD, 14));
        pnlAccionesCarrito.add(btnAgregarCarrito, gbc);

        pnlCentroVentas.add(pnlAccionesCarrito, BorderLayout.EAST);
        panel.add(pnlCentroVentas, BorderLayout.CENTER);

        JPanel pnlSurVentas = new JPanel(new BorderLayout());
        pnlSurVentas.setOpaque(false);
        pnlSurVentas.setBorder(BorderFactory.createTitledBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, COLOR_PRIMARIO_RED), "3. Resumen y Finalización"));

        JPanel pnlTotalesDisplay = new JPanel(new GridLayout(3, 2, 10, 2));
        pnlTotalesDisplay.setBackground(Color.BLACK);
        pnlTotalesDisplay.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        Font fTot = new Font("Segoe UI", Font.PLAIN, 13); Font fVal = new Font("Consolas", Font.BOLD, 14);
        Color cT = COLOR_BG_BLANCO; Color cV = COLOR_SECUNDARIO_YELLOW;

        JLabel lS = new JLabel("Subtotal:"); lS.setFont(fTot); lS.setForeground(cT); lblSubtotal = new JLabel("$0.00", SwingConstants.RIGHT); lblSubtotal.setFont(fVal); lblSubtotal.setForeground(cV);
        JLabel lI = new JLabel("IVA (15%):"); lI.setFont(fTot); lI.setForeground(cT); lblImpuesto = new JLabel("$0.00", SwingConstants.RIGHT); lblImpuesto.setFont(fVal); lblImpuesto.setForeground(cV);
        JLabel lT = new JLabel("TOTAL NETO:"); lT.setFont(new Font("Segoe UI", Font.BOLD, 16)); lT.setForeground(cT); lblTotal = new JLabel("$0.00", SwingConstants.RIGHT); lblTotal.setFont(new Font("Consolas", Font.BOLD, 22)); lblTotal.setForeground(Color.GREEN);

        pnlTotalesDisplay.add(lS); pnlTotalesDisplay.add(lblSubtotal);
        pnlTotalesDisplay.add(lI); pnlTotalesDisplay.add(lblImpuesto);
        pnlTotalesDisplay.add(lT); pnlTotalesDisplay.add(lblTotal);
        pnlSurVentas.add(pnlTotalesDisplay, BorderLayout.WEST);

        JPanel pnlFinalizarVenta = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 20));
        pnlFinalizarVenta.setOpaque(false);

        pnlFinalizarVenta.add(new JLabel("Monto Pagado: $")); txtMontoPagado = new JTextField("0.0", 8); txtMontoPagado.setFont(new Font("Segoe UI", Font.BOLD, 14)); pnlFinalizarVenta.add(txtMontoPagado);
        lblCambio = new JLabel(" Vuelto: $0.00"); lblCambio.setFont(new Font("Segoe UI", Font.BOLD, 16)); lblCambio.setForeground(COLOR_PRIMARIO_RED);
        pnlFinalizarVenta.add(lblCambio);
        pnlFinalizarVenta.add(Box.createHorizontalStrut(20));

        JButton btnLimpiar = new JButton("🗑️ ANULAR CAMBIOS"); estilarBoton(btnLimpiar, COLOR_SECUNDARIO_YELLOW, Color.BLACK, true);
        JButton btnGuardarVenta = new JButton("💾 EMITIR FACTURA"); estilarBoton(btnGuardarVenta, COLOR_PRIMARIO_RED, COLOR_TEXTO_HEADER, true);
        btnGuardarVenta.setFont(new Font("Segoe UI", Font.BOLD, 14));
        pnlFinalizarVenta.add(btnLimpiar); pnlFinalizarVenta.add(btnGuardarVenta);

        pnlSurVentas.add(pnlFinalizarVenta, BorderLayout.CENTER);
        panel.add(pnlSurVentas, BorderLayout.SOUTH);

        popupSugerencias = new JPopupMenu(); popupSugerencias.setFocusable(false);
        txtBusqueda.getDocument().addDocumentListener(new DocumentListener() { public void insertUpdate(DocumentEvent e) { mostrarSugerencias(); } public void removeUpdate(DocumentEvent e) { mostrarSugerencias(); } public void changedUpdate(DocumentEvent e) { mostrarSugerencias(); } });
        txtBusqueda.addKeyListener(new KeyAdapter() { public void keyPressed(KeyEvent e) { if (popupSugerencias.isVisible() && popupSugerencias.getComponentCount() > 0) { if (e.getKeyCode() == KeyEvent.VK_DOWN) { indexSugerencia++; if (indexSugerencia >= popupSugerencias.getComponentCount()) indexSugerencia = 0; resaltarSugerencia(indexSugerencia); e.consume(); } else if (e.getKeyCode() == KeyEvent.VK_UP) { indexSugerencia--; if (indexSugerencia < 0) indexSugerencia = popupSugerencias.getComponentCount() - 1; resaltarSugerencia(indexSugerencia); e.consume(); } else if (e.getKeyCode() == KeyEvent.VK_ENTER) { if (indexSugerencia >= 0 && indexSugerencia < popupSugerencias.getComponentCount()) { ((JMenuItem) popupSugerencias.getComponent(indexSugerencia)).doClick(); } else { ((JMenuItem) popupSugerencias.getComponent(0)).doClick(); } e.consume(); } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) { popupSugerencias.setVisible(false); } } } });

        modeloVentas.addTableModelListener(e -> {
            if (e.getType() == javax.swing.event.TableModelEvent.UPDATE) {
                int row = e.getFirstRow(); int col = e.getColumn();
                if (col == 2 || col == 4) {
                    DetalleVenta det = gestionVentas.getCarrito().get(row); Producto prod = det.getProducto();
                    try {
                        if (col == 2) {
                            int viejaCant = det.getCantidad(); int nuevaCant = Integer.parseInt(modeloVentas.getValueAt(row, 2).toString());
                            if (nuevaCant <= 0) throw new NumberFormatException();
                            int difStock = nuevaCant - viejaCant;
                            if (difStock > 0 && prod.getStock() < difStock) { JOptionPane.showMessageDialog(this, "Stock insuficiente en inventario."); SwingUtilities.invokeLater(() -> modeloVentas.setValueAt(viejaCant, row, 2)); return; }
                            prod.reducirStock(difStock); det.setCantidad(nuevaCant);
                        }
                        if (col == 4) {
                            double nuevoDesc = Double.parseDouble(modeloVentas.getValueAt(row, 4).toString().replace("%", ""));
                            if(nuevoDesc < 0 || nuevoDesc > 100) throw new NumberFormatException();
                            det.setDescuentoPorcentaje(nuevoDesc); SwingUtilities.invokeLater(() -> modeloVentas.setValueAt(String.format("%.2f", nuevoDesc) + "%", row, 4));
                        }
                        SwingUtilities.invokeLater(() -> { modeloVentas.setValueAt(String.format("%.2f", det.getImporte()), row, 5); actualizarTotales(); if(modeloInventario != null) actualizarTablaInventario(); });
                    } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Entrada numérica inválida."); SwingUtilities.invokeLater(() -> { modeloVentas.setValueAt(det.getCantidad(), row, 2); modeloVentas.setValueAt(String.format("%.2f", det.getDescuentoPorcentaje()) + "%", row, 4); }); }
                }
            }
        });

        btnLimpiar.addActionListener(e -> { if(gestionVentas.getCarrito().isEmpty()) return; if(JOptionPane.showConfirmDialog(this, "¿Anular venta actual? El stock reservado se devolverá.", "Confirmar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION) { for(DetalleVenta d : gestionVentas.getCarrito()) { d.getProducto().setStock(d.getProducto().getStock() + d.getCantidad()); } gestionVentas.limpiarCarrito(); modeloVentas.setRowCount(0); actualizarTotales(); txtMontoPagado.setText("0.0"); txtCliente.setText(""); txtRuc.setText(""); txtBusqueda.setText(""); lblProdSelec.setText("[Ningún producto seleccionado]"); lblPrecioSelec.setText("Precio Ref: $0.00"); if(modeloInventario != null) actualizarTablaInventario(); } });
        rbCancelado.addActionListener(e -> { txtMontoPagado.setEditable(true); txtMontoPagado.setText(""); txtMontoPagado.requestFocus(); calcularCambio(); });
        rbPendiente.addActionListener(e -> { txtMontoPagado.setText("0.0"); txtMontoPagado.setEditable(false); calcularCambio(); });
        chkIncluyeIva.addActionListener(e -> actualizarTotales());
        txtMontoPagado.getDocument().addDocumentListener(new DocumentListener() { public void changedUpdate(DocumentEvent e) { calcularCambio(); } public void removeUpdate(DocumentEvent e) { calcularCambio(); } public void insertUpdate(DocumentEvent e) { calcularCambio(); } });
        btnBuscar.addActionListener(e -> { String q = txtBusqueda.getText().trim().toLowerCase(); productoSeleccionadoActual = inventario.stream().filter(p -> p.getCodigo().toLowerCase().equals(q) || p.getNombre().toLowerCase().contains(q)).findFirst().orElse(null); if(productoSeleccionadoActual != null) { lblProdSelec.setText(productoSeleccionadoActual.getNombre()); lblPrecioSelec.setText(String.format("Precio Ref: $%.2f", productoSeleccionadoActual.getPrecio())); popupSugerencias.setVisible(false); txtCantidadVenta.requestFocus(); txtCantidadVenta.selectAll(); } else { JOptionPane.showMessageDialog(this, "Producto no encontrado."); } });
        txtCantidadVenta.addActionListener(e -> btnAgregarCarrito.doClick());
        btnAgregarCarrito.addActionListener(e -> { if(productoSeleccionadoActual == null) return; try { int cant = Integer.parseInt(txtCantidadVenta.getText()); double descPorcentaje = Double.parseDouble(txtDescuentoVenta.getText()); if(cant <= 0 || cant > productoSeleccionadoActual.getStock()) { JOptionPane.showMessageDialog(this, "Cantidad inválida o excede stock disponible ("+productoSeleccionadoActual.getStock()+")."); return; } DetalleVenta det = new DetalleVenta(productoSeleccionadoActual, cant, descPorcentaje); gestionVentas.agregarAlCarrito(det); productoSeleccionadoActual.reducirStock(cant); if(modeloInventario != null) actualizarTablaInventario(); modeloVentas.addRow(new Object[]{det.getProducto().getCodigo(), det.getProducto().getNombre(), det.getCantidad(), String.format("%.2f", det.getProducto().getPrecio()), String.format("%.2f", det.getDescuentoPorcentaje()) + "%", String.format("%.2f", det.getImporte())}); actualizarTotales(); productoSeleccionadoActual = null; lblProdSelec.setText("[Ningún producto seleccionado]"); lblPrecioSelec.setText("Precio Ref: $0.00"); isSelecting = true; txtBusqueda.setText(""); isSelecting = false; txtCantidadVenta.setText("1"); txtDescuentoVenta.setText("0"); txtBusqueda.requestFocus(); } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Verifique los datos de cantidad y descuento."); } });

        btnGuardarVenta.addActionListener(e -> {
            if(gestionVentas.getCarrito().isEmpty()) return;
            try {
                double total = gestionVentas.calcularTotal(chkIncluyeIva.isSelected());
                double pagado = 0.0; double cambio = 0.0; String estado = "Pendiente de Pago";
                if (rbCancelado.isSelected()) {
                    estado = "Cancelado";
                    pagado = Double.parseDouble(txtMontoPagado.getText().trim().isEmpty() ? "0" : txtMontoPagado.getText().trim());
                    if (pagado < total) { JOptionPane.showMessageDialog(this, "El monto pagado es insuficiente.", "Error de Cobro", JOptionPane.ERROR_MESSAGE); return; }
                    cambio = pagado - total;
                }

                Factura f = gestionVentas.procesarVenta(txtCliente.getText(), txtRuc.getText(), chkIncluyeIva.isSelected(), estado, pagado, cambio);
                JOptionPane.showMessageDialog(this, "Factura " + f.getNumero() + " emitida correctamente.");
                if(JOptionPane.showConfirmDialog(this, "¿Desea imprimir el documento PDF ahora?", "Imprimir", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) { gestionVentas.generarPDF(f); }
                gestionVentas.limpiarCarrito(); modeloVentas.setRowCount(0); actualizarTotales(); txtMontoPagado.setText("0.0"); txtCliente.setText(""); txtRuc.setText(""); actualizarTablaHistorial();
            } catch(Exception ex) { JOptionPane.showMessageDialog(this, "Error al procesar la venta. Verifique montos."); }
        });

        return panel;
    }

    private void mostrarSugerencias() { if(isSelecting) return; String texto = txtBusqueda.getText().trim().toLowerCase(); popupSugerencias.setVisible(false); popupSugerencias.removeAll(); indexSugerencia = -1; if (texto.isEmpty()) return; boolean hay = false; for (Producto p : inventario) { if (p.getNombre().toLowerCase().contains(texto)) { JMenuItem item = new JMenuItem(p.getNombre() + " (Stock: " + p.getStock() + ")"); item.addActionListener(ev -> { isSelecting = true; txtBusqueda.setText(p.getNombre()); isSelecting = false; productoSeleccionadoActual = p; lblProdSelec.setText(p.getNombre()); lblPrecioSelec.setText(String.format("Precio Ref: $%.2f", p.getPrecio())); popupSugerencias.setVisible(false); txtCantidadVenta.requestFocus(); txtCantidadVenta.selectAll(); }); item.addKeyListener(new KeyAdapter() { public void keyPressed(KeyEvent ev) { if (ev.getKeyCode() == KeyEvent.VK_ENTER) { item.doClick(); } } }); popupSugerencias.add(item); hay = true; } } if (hay) { popupSugerencias.pack(); popupSugerencias.show(txtBusqueda, 0, txtBusqueda.getHeight()); txtBusqueda.requestFocus(); } }
    private void resaltarSugerencia(int index) { for (int i = 0; i < popupSugerencias.getComponentCount(); i++) { Component c = popupSugerencias.getComponent(i); if (c instanceof JMenuItem) { ((JMenuItem) c).setArmed(i == index); } } }
    private void actualizarTotales() { boolean iva = chkIncluyeIva.isSelected(); lblSubtotal.setText(String.format("$%.2f", gestionVentas.calcularImporteNeto())); lblImpuesto.setText(String.format("$%.2f", gestionVentas.calcularImpuesto(iva))); lblTotal.setText(String.format("$%.2f", gestionVentas.calcularTotal(iva))); calcularCambio(); }
    private void calcularCambio() { if (rbPendiente.isSelected()) { lblCambio.setText(" Vuelto: $0.00"); return; } try { String texto = txtMontoPagado.getText().trim(); if (texto.isEmpty()) texto = "0"; double pagado = Double.parseDouble(texto); double total = gestionVentas.calcularTotal(chkIncluyeIva.isSelected()); double cambio = pagado - total; lblCambio.setText(String.format(" Vuelto: $%.2f", Math.max(cambio, 0))); } catch (Exception e) { lblCambio.setText(" Vuelto: $0.00"); } }

    // ==========================================
    // PANEL HISTORIAL
    // ==========================================
    private JPanel crearPanelHistorial() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.setBackground(COLOR_BG_BLANCO);

        String[] cols = {"No. Factura", "Fecha", "Cliente Razón Social", "Estado", "IVA", "Total Neto"};
        modeloHistorial = new DefaultTableModel(cols, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        tablaHistorial = new JTable(modeloHistorial);
        estilarTabla(tablaHistorial);
        actualizarTablaHistorial();
        panel.add(new JScrollPane(tablaHistorial), BorderLayout.CENTER);

        JPanel pnlAccionesHist = new JPanel(new GridBagLayout());
        pnlAccionesHist.setBorder(crearBordeTitulo("Acciones de Documento"));
        pnlAccionesHist.setBackground(COLOR_BG_BLANCO);
        GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(10, 10, 10, 10); gbc.fill = GridBagConstraints.HORIZONTAL; gbc.gridx = 0;

        JButton btnVerDetalles = new JButton("👁️ VER DETALLES"); estilarBoton(btnVerDetalles, COLOR_PRIMARIO_RED, COLOR_TEXTO_HEADER, true);
        gbc.gridy = 0; pnlAccionesHist.add(btnVerDetalles, gbc);

        if (usuarioActual.getRol().equals("ADMIN")) {
            JButton btnEditarAdmin = new JButton("✏️ MODIFICAR (Admin)"); estilarBoton(btnEditarAdmin, COLOR_SECUNDARIO_YELLOW, Color.BLACK, true);
            JButton btnAnular = new JButton("❌ ANULAR / BORRAR"); estilarBoton(btnAnular, COLOR_PRIMARIO_RED, COLOR_TEXTO_HEADER, true);
            gbc.gridy = 1; pnlAccionesHist.add(btnEditarAdmin, gbc);
            gbc.gridy = 2; pnlAccionesHist.add(btnAnular, gbc);

            btnEditarAdmin.addActionListener(e -> { int fila = tablaHistorial.getSelectedRow(); if(fila >= 0) { Factura f = gestionVentas.getHistorialVentas().get(fila); JPanel pnlEdit = new JPanel(new GridLayout(5, 2, 5, 5)); pnlEdit.add(new JLabel("Total Documento:")); JLabel lblTotalEdit = new JLabel(); lblTotalEdit.setFont(new Font("Arial", Font.BOLD, 14)); lblTotalEdit.setForeground(COLOR_PRIMARIO_RED); pnlEdit.add(lblTotalEdit); pnlEdit.add(new JLabel("Estado:")); JComboBox<String> cbEstado = new JComboBox<>(new String[]{"Cancelado", "Pendiente de Pago"}); cbEstado.setSelectedItem(f.getEstado()); pnlEdit.add(cbEstado); pnlEdit.add(new JLabel("Aplica IVA (15%):")); JCheckBox chkIva = new JCheckBox(); chkIva.setSelected(f.isIncluyeIva()); pnlEdit.add(chkIva); pnlEdit.add(new JLabel("Monto Pagado:")); JTextField txtPago = new JTextField(String.format("%.2f", f.getMontoPagado())); if(f.getEstado().equals("Pendiente de Pago")) { txtPago.setEditable(false); txtPago.setText("0.00"); } pnlEdit.add(txtPago); pnlEdit.add(new JLabel("Cambio:")); JLabel lblCambioEdit = new JLabel(String.format("%.2f", f.getCambio())); lblCambioEdit.setForeground(Color.BLUE); pnlEdit.add(lblCambioEdit); Runnable updateMath = () -> { try { double impNeto = f.getSubtotal() - f.getDescuentoTotal(); double ivaCalc = chkIva.isSelected() ? impNeto * 0.15 : 0.0; double tot = impNeto + ivaCalc; lblTotalEdit.setText(String.format("$%.2f", tot)); if (cbEstado.getSelectedItem().equals("Pendiente de Pago")) { lblCambioEdit.setText("0.00"); } else { double pagado = Double.parseDouble(txtPago.getText().trim().isEmpty() ? "0" : txtPago.getText().trim()); lblCambioEdit.setText(String.format("%.2f", Math.max(pagado - tot, 0))); } } catch (Exception ex) { lblCambioEdit.setText("0.00"); } }; cbEstado.addActionListener(ev -> { if (cbEstado.getSelectedItem().equals("Pendiente de Pago")) { txtPago.setText("0.00"); txtPago.setEditable(false); } else { txtPago.setEditable(true); txtPago.setText(""); txtPago.requestFocus(); } updateMath.run(); }); chkIva.addActionListener(ev -> updateMath.run()); txtPago.getDocument().addDocumentListener(new DocumentListener() { public void changedUpdate(DocumentEvent ev) { updateMath.run(); } public void removeUpdate(DocumentEvent ev) { updateMath.run(); } public void insertUpdate(DocumentEvent ev) { updateMath.run(); } }); updateMath.run(); if (JOptionPane.showConfirmDialog(this, pnlEdit, "Edición Avanzada - Factura " + f.getNumero(), JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) { try { double finalPago = 0.0; double finalCambio = 0.0; double impNeto = f.getSubtotal() - f.getDescuentoTotal(); double ivaCalc = chkIva.isSelected() ? impNeto * 0.15 : 0.0; double tot = impNeto + ivaCalc; if (cbEstado.getSelectedItem().equals("Cancelado")) { finalPago = Double.parseDouble(txtPago.getText().trim().isEmpty() ? "0" : txtPago.getText().trim()); if (finalPago < tot) { JOptionPane.showMessageDialog(this, "Monto pagado inválido para estado Cancelado.", "Error", JOptionPane.ERROR_MESSAGE); return; } finalCambio = Math.max(finalPago - tot, 0); } gestionVentas.modificarFacturaAdmin(f, chkIva.isSelected(), cbEstado.getSelectedItem().toString(), finalPago, finalCambio); actualizarTablaHistorial(); JOptionPane.showMessageDialog(this, "Registro actualizado."); } catch(Exception ex) { JOptionPane.showMessageDialog(this, "Error en montos."); } } } else { JOptionPane.showMessageDialog(this, "Seleccione un documento."); } });
            btnAnular.addActionListener(e -> { int fila = tablaHistorial.getSelectedRow(); if(fila >= 0) { Factura f = gestionVentas.getHistorialVentas().get(fila); if(JOptionPane.showConfirmDialog(this, "¿Desea borrar permanentemente la factura "+f.getNumero()+"?\nEl stock NO se devolverá automáticamente.", "Anular", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION){ gestionVentas.eliminarFactura(f); actualizarTablaHistorial(); } } else { JOptionPane.showMessageDialog(this, "Seleccione un documento."); } });
        }

        panel.add(pnlAccionesHist, BorderLayout.EAST);
        btnVerDetalles.addActionListener(e -> { int fila = tablaHistorial.getSelectedRow(); if(fila >= 0) { mostrarDetalleFactura(gestionVentas.getHistorialVentas().get(fila)); } else { JOptionPane.showMessageDialog(this, "Seleccione un documento."); } });

        return panel;
    }

    private void actualizarTablaHistorial() { modeloHistorial.setRowCount(0); for(Factura f : gestionVentas.getHistorialVentas()) { modeloHistorial.addRow(new Object[]{ f.getNumero(), f.getFecha(), f.getCliente(), f.getEstado(), f.isIncluyeIva() ? "Sí" : "No", String.format("$%.2f", f.getTotal()) }); } }

    private void mostrarDetalleFactura(Factura f) {
        JDialog dialog = new JDialog(this, "Consulta de Documento - " + f.getNumero(), true);
        dialog.setSize(950, 580); dialog.setLocationRelativeTo(this); dialog.setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().setBackground(COLOR_BG_BLANCO);
        ((JPanel)dialog.getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel pnlCabDetalle = new JPanel(new GridLayout(1, 1));
        pnlCabDetalle.setBackground(COLOR_PRIMARIO_RED);
        JLabel lblTitDet = new JLabel("RESUMEN DE FACTURA: " + f.getNumero(), SwingConstants.CENTER);
        lblTitDet.setFont(new Font("Segoe UI", Font.BOLD, 16)); lblTitDet.setForeground(COLOR_TEXTO_HEADER);
        lblTitDet.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlCabDetalle.add(lblTitDet);
        dialog.add(pnlCabDetalle, BorderLayout.NORTH);

        JPanel pnlTop = new JPanel(new GridLayout(2, 4, 10, 10));
        pnlTop.setBorder(crearBordeTitulo("Información General")); pnlTop.setBackground(COLOR_BG_BLANCO);
        pnlTop.add(new JLabel("Fecha: " + f.getFecha()));
        pnlTop.add(new JLabel("Cliente: " + f.getCliente())); pnlTop.add(new JLabel("RUC/CI: " + f.getRuc()));
        pnlTop.add(new JLabel("Estado: " + f.getEstado()));
        pnlTop.add(new JLabel(String.format("Pagado: $%.2f", f.getMontoPagado())));
        pnlTop.add(new JLabel(String.format("Vuelto: $%.2f", f.getCambio())));

        JPanel pnlCentroDetalle = new JPanel(new BorderLayout(0, 10)); pnlCentroDetalle.setOpaque(false);
        pnlCentroDetalle.add(pnlTop, BorderLayout.NORTH);

        String[] cols = {"Ítem / Producto", "Cant.", "Precio U.", "Desc.", "Importe"};
        DefaultTableModel modelDetalle = new DefaultTableModel(cols, 0);
        for(DetalleVenta d : f.getDetalles()) { modelDetalle.addRow(new Object[]{ d.getProducto().getNombre(), d.getCantidad(), String.format("%.2f", d.getProducto().getPrecio()), String.format("%.2f", d.getDescuentoPorcentaje())+"%", String.format("%.2f", d.getImporte()) }); }
        JTable tblD = new JTable(modelDetalle); estilarTabla(tblD);
        pnlCentroDetalle.add(new JScrollPane(tblD), BorderLayout.CENTER);
        dialog.add(pnlCentroDetalle, BorderLayout.CENTER);

        JPanel pnlBottom = new JPanel(new BorderLayout(10,10)); pnlBottom.setBackground(COLOR_BG_BLANCO);
        pnlBottom.setBorder(BorderFactory.createMatteBorder(2, 0, 0, 0, COLOR_PRIMARIO_RED));

        JPanel pnlAccionesDet = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 15)); pnlAccionesDet.setOpaque(false);
        JButton btnImp = new JButton("🖨️ IMPRIMIR PDF"); estilarBoton(btnImp, COLOR_PRIMARIO_RED, COLOR_TEXTO_HEADER, true);
        JButton btnCerrar = new JButton("CERRAR"); estilarBoton(btnCerrar, Color.GRAY, COLOR_TEXTO_HEADER, false);
        pnlAccionesDet.add(btnImp); pnlAccionesDet.add(btnCerrar);
        pnlBottom.add(pnlAccionesDet, BorderLayout.WEST);

        JPanel pnlTotalesBox = new JPanel(new GridLayout(4, 2, 10, 5));
        pnlTotalesBox.setBackground(Color.BLACK);
        pnlTotalesBox.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        Font fT1 = new Font("Segoe UI", Font.PLAIN, 12); Color cT1 = Color.WHITE; Color cV1 = COLOR_SECUNDARIO_YELLOW;

        pnlTotalesBox.add(new JLabel(" SubTotal:", SwingConstants.LEFT)); ((JLabel)pnlTotalesBox.getComponent(pnlTotalesBox.getComponentCount()-1)).setForeground(cT1);
        pnlTotalesBox.add(new JLabel(String.format("$%.2f", f.getSubtotal()), SwingConstants.RIGHT)); ((JLabel)pnlTotalesBox.getComponent(pnlTotalesBox.getComponentCount()-1)).setForeground(cV1);
        pnlTotalesBox.add(new JLabel(" Descuento:", SwingConstants.LEFT)); ((JLabel)pnlTotalesBox.getComponent(pnlTotalesBox.getComponentCount()-1)).setForeground(cT1);
        pnlTotalesBox.add(new JLabel(String.format("-$%.2f", f.getDescuentoTotal()), SwingConstants.RIGHT)); ((JLabel)pnlTotalesBox.getComponent(pnlTotalesBox.getComponentCount()-1)).setForeground(cV1);
        pnlTotalesBox.add(new JLabel(" IVA (15%):", SwingConstants.LEFT)); ((JLabel)pnlTotalesBox.getComponent(pnlTotalesBox.getComponentCount()-1)).setForeground(cT1);
        pnlTotalesBox.add(new JLabel(String.format("$%.2f", f.getIva()), SwingConstants.RIGHT)); ((JLabel)pnlTotalesBox.getComponent(pnlTotalesBox.getComponentCount()-1)).setForeground(cV1);

        JLabel lblT = new JLabel(" TOTAL:", SwingConstants.LEFT); lblT.setFont(new Font("Arial", Font.BOLD, 14)); lblT.setForeground(cT1);
        JLabel lblTVal = new JLabel(String.format("$%.2f", f.getTotal()), SwingConstants.RIGHT); lblTVal.setFont(new Font("Arial", Font.BOLD, 16)); lblTVal.setForeground(Color.GREEN);
        pnlTotalesBox.add(lblT); pnlTotalesBox.add(lblTVal);

        pnlBottom.add(pnlTotalesBox, BorderLayout.EAST);
        dialog.add(pnlBottom, BorderLayout.SOUTH);

        btnImp.addActionListener(e -> { gestionVentas.generarPDF(f); JOptionPane.showMessageDialog(dialog, "Documento PDF generado en carpeta raíz."); });
        btnCerrar.addActionListener(e -> dialog.dispose());

        dialog.setVisible(true);
    }

    // ==========================================
    // PANEL INVENTARIO
    // ==========================================
    private JPanel crearPanelInventario() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.setBackground(COLOR_BG_BLANCO);

        JPanel pnlIzPinv = new JPanel(new GridBagLayout());
        pnlIzPinv.setBorder(crearBordeTitulo("Editor de Producto"));
        pnlIzPinv.setBackground(COLOR_BG_BLANCO);
        GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(5, 5, 5, 5); gbc.fill = GridBagConstraints.HORIZONTAL; gbc.gridx = 0;

        gbc.gridy = 0; pnlIzPinv.add(new JLabel("Código Único:"), gbc);
        gbc.gridy = 1; txtCodInv = new JTextField(12); pnlIzPinv.add(txtCodInv, gbc);
        gbc.gridy = 2; pnlIzPinv.add(new JLabel("Nombre / Descripción:"), gbc);
        gbc.gridy = 3; txtNomInv = new JTextField(12); pnlIzPinv.add(txtNomInv, gbc);
        gbc.gridy = 4; pnlIzPinv.add(new JLabel("Precio Venta ($):"), gbc);
        gbc.gridy = 5; txtPrecioInv = new JTextField(12); pnlIzPinv.add(txtPrecioInv, gbc);
        gbc.gridy = 6; pnlIzPinv.add(new JLabel("Stock Actual:"), gbc);
        gbc.gridy = 7; txtStockInv = new JTextField(12); pnlIzPinv.add(txtStockInv, gbc);

        JPanel pnlBotInv = new JPanel(new GridLayout(3, 1, 0, 10)); pnlBotInv.setOpaque(false);
        pnlBotInv.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));

        JButton btnNuevoInv = new JButton("📄 NUEVO / LIMPIAR"); estilarBoton(btnNuevoInv, COLOR_BG_BLANCO, Color.BLACK, false);
        JButton btnAgregar = new JButton("💾 GUARDAR / ACTUALIZAR"); estilarBoton(btnAgregar, COLOR_PRIMARIO_RED, COLOR_TEXTO_HEADER, true);
        JButton btnEliminar = new JButton("🗑️ ELIMINAR PROD."); estilarBoton(btnEliminar, COLOR_SECUNDARIO_YELLOW, Color.BLACK, true);

        if (usuarioActual.getRol().equals("ADMIN")) {
            pnlBotInv.add(btnNuevoInv); pnlBotInv.add(btnAgregar); pnlBotInv.add(btnEliminar);
        } else {
            txtCodInv.setEditable(false); txtNomInv.setEditable(false); txtPrecioInv.setEditable(false); txtStockInv.setEditable(false);
            pnlBotInv.add(new JLabel("<html><center>Solo lectura<br>para Vendedor</center></html>", SwingConstants.CENTER));
        }
        gbc.gridy = 8; pnlIzPinv.add(pnlBotInv, gbc);
        panel.add(pnlIzPinv, BorderLayout.WEST);

        String[] cols = {"Código Catálogo", "Descripción del Producto", "Precio $", "Stock Disponible"};
        modeloInventario = new DefaultTableModel(cols, 0);
        tablaInventario = new JTable(modeloInventario);
        estilarTabla(tablaInventario);
        actualizarTablaInventario();
        panel.add(new JScrollPane(tablaInventario), BorderLayout.CENTER);

        if (usuarioActual.getRol().equals("ADMIN")) {
            btnNuevoInv.addActionListener(e -> { txtCodInv.setText(""); txtNomInv.setText(""); txtPrecioInv.setText(""); txtStockInv.setText(""); tablaInventario.clearSelection(); txtCodInv.requestFocus(); });
            btnAgregar.addActionListener(e -> { try { Producto p = inventario.stream().filter(x -> x.getCodigo().equals(txtCodInv.getText())).findFirst().orElse(null); if(p!=null) { p.setNombre(txtNomInv.getText()); p.setPrecio(Double.parseDouble(txtPrecioInv.getText())); p.setStock(Integer.parseInt(txtStockInv.getText())); JOptionPane.showMessageDialog(this, "Producto actualizado."); } else { inventario.add(new Producto(txtCodInv.getText(), txtNomInv.getText(), Double.parseDouble(txtPrecioInv.getText()), Integer.parseInt(txtStockInv.getText()))); JOptionPane.showMessageDialog(this, "Producto registrado."); } actualizarTablaInventario(); guardarInventarioLocal(); } catch (Exception ex){ JOptionPane.showMessageDialog(this, "Error en formato de datos."); } });
            btnEliminar.addActionListener(e -> { int fila = tablaInventario.getSelectedRow(); if(fila>=0){ if(JOptionPane.showConfirmDialog(this, "¿Eliminar producto seleccionado?", "Eliminar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION){ inventario.remove(fila); actualizarTablaInventario(); guardarInventarioLocal(); txtCodInv.setText(""); txtNomInv.setText(""); txtPrecioInv.setText(""); txtStockInv.setText(""); } } });
            tablaInventario.getSelectionModel().addListSelectionListener(e -> { int fila = tablaInventario.getSelectedRow(); if(fila>=0){ txtCodInv.setText(modeloInventario.getValueAt(fila,0).toString()); txtNomInv.setText(modeloInventario.getValueAt(fila,1).toString()); txtPrecioInv.setText(modeloInventario.getValueAt(fila,2).toString()); txtStockInv.setText(modeloInventario.getValueAt(fila,3).toString()); } });
        }
        return panel;
    }

    private void actualizarTablaInventario() { modeloInventario.setRowCount(0); for(Producto p : inventario) { modeloInventario.addRow(new Object[]{p.getCodigo(), p.getNombre(), String.format("%.2f", p.getPrecio()), p.getStock()}); } }

    // ==========================================
    // PANEL USUARIOS
    // ==========================================
    private JPanel crearPanelUsuarios() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.setBackground(COLOR_BG_BLANCO);

        JPanel pnlIzPUser = new JPanel(new GridBagLayout());
        pnlIzPUser.setBorder(crearBordeTitulo("Gestor de Credenciales"));
        pnlIzPUser.setBackground(COLOR_BG_BLANCO);
        GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(8, 8, 8, 8); gbc.fill = GridBagConstraints.HORIZONTAL; gbc.gridx = 0;

        JTextField txtUser = new JTextField(12); JTextField txtPass = new JTextField(12); JComboBox<String> cbRol = new JComboBox<>(new String[]{"VENDEDOR", "ADMIN"});
        cbRol.setBackground(COLOR_BG_BLANCO);

        gbc.gridy = 0; pnlIzPUser.add(new JLabel("Nombre de Usuario:"), gbc);
        gbc.gridy = 1; pnlIzPUser.add(txtUser, gbc);
        gbc.gridy = 2; pnlIzPUser.add(new JLabel("Contraseña:"), gbc);
        gbc.gridy = 3; pnlIzPUser.add(txtPass, gbc);
        gbc.gridy = 4; pnlIzPUser.add(new JLabel("Rol de Sistema:"), gbc);
        gbc.gridy = 5; pnlIzPUser.add(cbRol, gbc);

        JPanel pnlBotU = new JPanel(new GridLayout(3, 1, 0, 10)); pnlBotU.setOpaque(false);
        pnlBotU.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        JButton btnAgregarU = new JButton("➕ REGISTRAR NUEVO"); estilarBoton(btnAgregarU, COLOR_PRIMARIO_RED, COLOR_TEXTO_HEADER, true);
        JButton btnEditarU = new JButton("✏️ MODIFICAR SELEC."); estilarBoton(btnEditarU, COLOR_SECUNDARIO_YELLOW, Color.BLACK, true);
        JButton btnEliminarU = new JButton("🗑️ BORRAR USUARIO"); estilarBoton(btnEliminarU, Color.BLACK, Color.WHITE, false);

        pnlBotU.add(btnAgregarU); pnlBotU.add(btnEditarU); pnlBotU.add(btnEliminarU);
        gbc.gridy = 6; pnlIzPUser.add(pnlBotU, gbc);
        panel.add(pnlIzPUser, BorderLayout.WEST);

        String[] cols = {"Username", "Password (Hashed)", "Rol Asignado"}; modeloUsuarios = new DefaultTableModel(cols, 0); tablaUsuarios = new JTable(modeloUsuarios); estilarTabla(tablaUsuarios); actualizarTablaUsuarios(); panel.add(new JScrollPane(tablaUsuarios), BorderLayout.CENTER);

        btnAgregarU.addActionListener(e -> { if(!txtUser.getText().isEmpty() && !txtPass.getText().isEmpty()) { if(gestionVentas.getListaUsuarios().stream().anyMatch(u -> u.getUsername().equals(txtUser.getText()))) { JOptionPane.showMessageDialog(this, "El nombre de usuario ya está en uso."); return; } gestionVentas.getListaUsuarios().add(new Usuario(txtUser.getText(), txtPass.getText(), cbRol.getSelectedItem().toString())); gestionVentas.guardarUsuarios(); actualizarTablaUsuarios(); txtUser.setText(""); txtPass.setText(""); JOptionPane.showMessageDialog(this, "Usuario creado."); } });
        btnEditarU.addActionListener(e -> { int fila = tablaUsuarios.getSelectedRow(); if(fila >= 0) { Usuario u = gestionVentas.getListaUsuarios().get(fila); if(u.getUsername().equals("admin")) { JOptionPane.showMessageDialog(this, "El administrador maestro no se puede editar aquí."); return; } JPanel pnlEditU = new JPanel(new GridLayout(2, 2, 5, 5)); pnlEditU.add(new JLabel("Nueva Contraseña:")); JTextField txtPassEdit = new JTextField(u.getPassword()); pnlEditU.add(txtPassEdit); pnlEditU.add(new JLabel("Rol:")); JComboBox<String> cbRolEdit = new JComboBox<>(new String[]{"VENDEDOR", "ADMIN"}); cbRolEdit.setSelectedItem(u.getRol()); pnlEditU.add(cbRolEdit); if(JOptionPane.showConfirmDialog(this, pnlEditU, "Editando Usuario: " + u.getUsername(), JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) { u.setPassword(txtPassEdit.getText()); u.setRol(cbRolEdit.getSelectedItem().toString()); gestionVentas.guardarUsuarios(); actualizarTablaUsuarios(); } } else { JOptionPane.showMessageDialog(this, "Seleccione un usuario de la lista."); } });
        btnEliminarU.addActionListener(e -> { int fila = tablaUsuarios.getSelectedRow(); if(fila>=0){ String user = modeloUsuarios.getValueAt(fila, 0).toString(); if(user.equals("admin") || user.equals(usuarioActual.getUsername())) { JOptionPane.showMessageDialog(this, "Acción inválida: No puede borrarse a sí mismo ni al admin maestro."); return; } if(JOptionPane.showConfirmDialog(this, "¿Eliminar permanentemente al usuario "+user+"?", "Eliminar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION){ gestionVentas.getListaUsuarios().remove(fila); gestionVentas.guardarUsuarios(); actualizarTablaUsuarios(); } } });
        return panel;
    }

    private void actualizarTablaUsuarios() { modeloUsuarios.setRowCount(0); for(Usuario u : gestionVentas.getListaUsuarios()) { modeloUsuarios.addRow(new Object[]{u.getUsername(), "********", u.getRol()}); } }

    // ==========================================
    // CUADRO DE LOGIN GIGANTE PERSONALIZADO
    // ==========================================
    private static Usuario mostrarLoginGigante(GestionVentas gestor) {
        Color rojoCarmesí = new Color(190, 0, 0);

        JDialog loginDialog = new JDialog((Frame) null, "Acceso Segurizado al Sistema", true);
        loginDialog.setSize(450, 320);
        loginDialog.setLocationRelativeTo(null);
        loginDialog.setLayout(new BorderLayout());
        loginDialog.setResizable(false);

        JPanel pnlTitulo = new JPanel();
        pnlTitulo.setBackground(rojoCarmesí);
        pnlTitulo.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));
        JLabel lblBienvenida = new JLabel("BIENVENIDO", SwingConstants.CENTER);
        lblBienvenida.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblBienvenida.setForeground(Color.WHITE);
        pnlTitulo.add(lblBienvenida);
        loginDialog.add(pnlTitulo, BorderLayout.NORTH);

        JPanel pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setBackground(Color.WHITE);
        pnlForm.setBorder(BorderFactory.createEmptyBorder(20, 40, 10, 40));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 5, 10, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        Font fontLabel = new Font("Segoe UI", Font.BOLD, 14);
        Font fontInput = new Font("Segoe UI", Font.PLAIN, 14);

        gbc.gridx = 0; gbc.gridy = 0;
        JLabel lU = new JLabel("Usuario:"); lU.setFont(fontLabel); pnlForm.add(lU, gbc);
        gbc.gridx = 1; JTextField txtU = new JTextField(15); txtU.setFont(fontInput); pnlForm.add(txtU, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        JLabel lP = new JLabel("Contraseña:"); lP.setFont(fontLabel); pnlForm.add(lP, gbc);
        gbc.gridx = 1; JPasswordField txtP = new JPasswordField(15); txtP.setFont(fontInput); pnlForm.add(txtP, gbc);

        loginDialog.add(pnlForm, BorderLayout.CENTER);

        JPanel pnlBotones = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 15));
        pnlBotones.setBackground(Color.WHITE);

        JButton btnEntrar = new JButton("INICIAR SESIÓN");
        btnEntrar.setBackground(rojoCarmesí); btnEntrar.setForeground(Color.WHITE);
        btnEntrar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnEntrar.setFocusPainted(false); btnEntrar.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton btnSalir = new JButton("CANCELAR");
        btnSalir.setBackground(Color.GRAY); btnSalir.setForeground(Color.WHITE);
        btnSalir.setFocusPainted(false); btnSalir.setCursor(new Cursor(Cursor.HAND_CURSOR));

        pnlBotones.add(btnEntrar); pnlBotones.add(btnSalir);
        loginDialog.add(pnlBotones, BorderLayout.SOUTH);

        final Usuario[] usuarioLogueado = {null};

        btnEntrar.addActionListener(e -> {
            String u = txtU.getText();
            String p = new String(txtP.getPassword());
            Usuario auth = gestor.autenticar(u, p);
            if (auth != null) {
                usuarioLogueado[0] = auth;
                loginDialog.dispose();
            } else {
                JLabel errorLbl = new JLabel("⚠️ Credenciales incorrectas");
                errorLbl.setForeground(Color.RED); errorLbl.setFont(new Font("Segoe UI", Font.ITALIC, 12));
                gbc.gridx = 1; gbc.gridy = 2; pnlForm.add(errorLbl, gbc);
                pnlForm.revalidate(); pnlForm.repaint();
                txtP.setText(""); txtP.requestFocus();
            }
        });

        btnSalir.addActionListener(e -> System.exit(0));

        txtP.addActionListener(e -> btnEntrar.doClick());

        loginDialog.setVisible(true);
        return usuarioLogueado[0];
    }

    public static void main(String[] args) {
        try { for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) { if ("Nimbus".equals(info.getName())) { UIManager.setLookAndFeel(info.getClassName()); break; } } } catch (Exception e) {}

        GestionVentas gestor = new GestionVentas();
        Usuario authUser = mostrarLoginGigante(gestor);

        if (authUser != null) {
            SwingUtilities.invokeLater(() -> new SistemaVentasUI(authUser, gestor).setVisible(true));
        } else {
            System.exit(0);
        }
    }
}