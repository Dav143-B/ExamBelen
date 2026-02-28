package Program; // <-- Súper importante para tu estructura

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPCell; // <-- El import que faltaba
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class GestionVentas {
    private List<DetalleVenta> carrito = new ArrayList<>();
    private List<Factura> historialVentas = new ArrayList<>();
    private List<Usuario> listaUsuarios = new ArrayList<>();
    private int contadorFacturas = 1000;

    public GestionVentas() {
        cargarHistorial();
        cargarUsuarios();
    }

    private void cargarUsuarios() {
        File archivo = new File("usuarios.dat");
        if (archivo.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(archivo))) {
                listaUsuarios = (List<Usuario>) ois.readObject();
            } catch (Exception e) { e.printStackTrace(); }
        } else {
            listaUsuarios.add(new Usuario("admin", "admin123", "ADMIN"));
            guardarUsuarios();
        }
    }

    public void guardarUsuarios() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("usuarios.dat"))) {
            oos.writeObject(listaUsuarios);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public List<Usuario> getListaUsuarios() { return listaUsuarios; }

    public Usuario autenticar(String user, String pass) {
        return listaUsuarios.stream().filter(u -> u.getUsername().equals(user) && u.getPassword().equals(pass)).findFirst().orElse(null);
    }

    public void agregarAlCarrito(DetalleVenta detalle) { carrito.add(detalle); }
    public List<DetalleVenta> getCarrito() { return carrito; }
    public void limpiarCarrito() { carrito.clear(); }
    public List<Factura> getHistorialVentas() { return historialVentas; }

    public double calcularSubtotal() { return carrito.stream().mapToDouble(d -> d.getProducto().getPrecio() * d.getCantidad()).sum(); }
    public double calcularDescuentoTotal() { return carrito.stream().mapToDouble(DetalleVenta::getMontoDescontado).sum(); }
    public double calcularImporteNeto() { return carrito.stream().mapToDouble(DetalleVenta::getImporte).sum(); }
    public double calcularImpuesto(boolean incluyeIva) { return incluyeIva ? calcularImporteNeto() * 0.15 : 0.0; }
    public double calcularTotal(boolean incluyeIva) { return calcularImporteNeto() + calcularImpuesto(incluyeIva); }

    public Factura procesarVenta(String cliente, String ruc, boolean incluyeIva, String estado, double pagado, double cambio) {
        contadorFacturas++;
        String numFactura = "FAC-" + contadorFacturas;
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        List<DetalleVenta> detallesGuardados = new ArrayList<>(carrito);
        Factura nuevaFactura = new Factura(numFactura, fecha, cliente, ruc, detallesGuardados,
                calcularSubtotal(), calcularDescuentoTotal(), calcularImpuesto(incluyeIva),
                calcularTotal(incluyeIva), incluyeIva, estado, pagado, cambio);
        historialVentas.add(nuevaFactura);
        guardarHistorial();
        return nuevaFactura;
    }

    public void modificarFacturaAdmin(Factura f, boolean nuevoIva, String nuevoEstado, double pagado, double cambio) {
        f.setEstado(nuevoEstado);
        f.setIncluyeIva(nuevoIva);
        f.setMontoPagado(pagado);
        f.setCambio(cambio);

        double importeNetoFactura = f.getSubtotal() - f.getDescuentoTotal();
        double ivaCalculado = nuevoIva ? importeNetoFactura * 0.15 : 0.0;
        f.setIva(ivaCalculado);
        f.setTotal(importeNetoFactura + ivaCalculado);
        guardarHistorial();
    }

    public void eliminarFactura(Factura factura) {
        historialVentas.remove(factura);
        guardarHistorial();
    }

    private void guardarHistorial() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("historial.dat"))) { oos.writeObject(historialVentas); } catch (Exception e) { e.printStackTrace(); }
    }

    @SuppressWarnings("unchecked")
    private void cargarHistorial() {
        File archivo = new File("historial.dat");
        if (archivo.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(archivo))) {
                historialVentas = (List<Factura>) ois.readObject();
                contadorFacturas = 1000 + historialVentas.size();
            } catch (Exception e) { System.out.println("No hay historial."); }
        }
    }

    public void generarPDF(Factura factura) {
        try {
            Document documento = new Document();
            PdfWriter.getInstance(documento, new FileOutputStream(factura.getNumero() + ".pdf"));
            documento.open();

            Font fontTitulo = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD, BaseColor.RED);
            Paragraph titulo = new Paragraph("REPORTE DE VENTA OFICIAL", fontTitulo);
            titulo.setAlignment(Element.ALIGN_CENTER);
            documento.add(titulo);
            documento.add(new Paragraph(" "));

            Font fontInfo = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);
            Paragraph infoGral = new Paragraph(
                    "No. Documento: " + factura.getNumero() + "\n" +
                            "Fecha de Emisión: " + factura.getFecha() + "\n" +
                            "Estado de Pago: " + factura.getEstado().toUpperCase() + "\n\n",
                    fontInfo
            );
            documento.add(infoGral);

            Font fontClienteT = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
            documento.add(new Paragraph("DATOS DEL CLIENTE", fontClienteT));
            documento.add(new Paragraph("Nombres/Razón Social: " + factura.getCliente(), fontInfo));
            documento.add(new Paragraph("RUC/CI: " + factura.getRuc(), fontInfo));
            documento.add(new Paragraph(" "));

            PdfPTable tabla = new PdfPTable(5);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{40, 10, 15, 15, 20});

            Font fontHeaderTabla = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.WHITE);
            PdfPCell cell;
            String[] headers = {"Descripción Producto", "Cant.", "P. Unit", "Desc.", "Importe"};
            for (String h : headers) {
                cell = new PdfPCell(new Phrase(h, fontHeaderTabla));
                cell.setBackgroundColor(BaseColor.RED);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                cell.setPadding(5);
                tabla.addCell(cell);
            }

            for (DetalleVenta d : factura.getDetalles()) {
                tabla.addCell(new Phrase(d.getProducto().getNombre(), fontInfo));

                PdfPCell cCant = new PdfPCell(new Phrase(String.valueOf(d.getCantidad()), fontInfo));
                cCant.setHorizontalAlignment(Element.ALIGN_CENTER); tabla.addCell(cCant);

                PdfPCell cPre = new PdfPCell(new Phrase(String.format("$%.2f", d.getProducto().getPrecio()), fontInfo));
                cPre.setHorizontalAlignment(Element.ALIGN_RIGHT); tabla.addCell(cPre);

                PdfPCell cDesc = new PdfPCell(new Phrase(String.format("%.1f%%", d.getDescuentoPorcentaje()), fontInfo));
                cDesc.setHorizontalAlignment(Element.ALIGN_RIGHT); tabla.addCell(cDesc);

                PdfPCell cImp = new PdfPCell(new Phrase(String.format("$%.2f", d.getImporte()), fontInfo));
                cImp.setHorizontalAlignment(Element.ALIGN_RIGHT); tabla.addCell(cImp);
            }
            documento.add(tabla);

            documento.add(new Paragraph(" "));
            Font fontTotales = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);

            PdfPTable tablaTotales = new PdfPTable(2);
            tablaTotales.setWidthPercentage(40);
            tablaTotales.setHorizontalAlignment(Element.ALIGN_RIGHT);
            tablaTotales.getDefaultCell().setBorder(Rectangle.NO_BORDER);

            tablaTotales.addCell(new Phrase("Subtotal:", fontInfo));
            PdfPCell vSub = new PdfPCell(new Phrase(String.format("$%.2f", factura.getSubtotal()), fontInfo));
            vSub.setHorizontalAlignment(Element.ALIGN_RIGHT); vSub.setBorder(Rectangle.NO_BORDER); tablaTotales.addCell(vSub);

            if(factura.getDescuentoTotal() > 0) {
                tablaTotales.addCell(new Phrase("Desc. Total:", fontInfo));
                PdfPCell vDesc = new PdfPCell(new Phrase(String.format("-$%.2f", factura.getDescuentoTotal()), fontInfo));
                vDesc.setHorizontalAlignment(Element.ALIGN_RIGHT); vDesc.setBorder(Rectangle.NO_BORDER); tablaTotales.addCell(vDesc);
            }

            if(factura.isIncluyeIva()) {
                tablaTotales.addCell(new Phrase("IVA (15%):", fontInfo));
                PdfPCell vIva = new PdfPCell(new Phrase(String.format("$%.2f", factura.getIva()), fontInfo));
                vIva.setHorizontalAlignment(Element.ALIGN_RIGHT); vIva.setBorder(Rectangle.NO_BORDER); tablaTotales.addCell(vIva);
            }

            documento.add(tablaTotales);

            documento.add(new Paragraph(" "));
            Font fontTotalPagar = new Font(Font.FontFamily.HELVETICA, 13, Font.BOLD, BaseColor.RED);
            Paragraph totalPagar = new Paragraph(String.format("TOTAL A PAGAR: $%.2f", factura.getTotal()), fontTotalPagar);
            totalPagar.setAlignment(Element.ALIGN_RIGHT);
            documento.add(totalPagar);

            Font fontPago = new Font(Font.FontFamily.HELVETICA, 9, Font.ITALIC);
            Paragraph detallePago = new Paragraph(String.format("Monto Cancelado: $%.2f | Cambio: $%.2f", factura.getMontoPagado(), factura.getCambio()), fontPago);
            detallePago.setAlignment(Element.ALIGN_RIGHT);
            documento.add(detallePago);

            documento.close();
        } catch (Exception e) { e.printStackTrace(); }
    }
}