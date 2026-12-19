package com.gemini.marketplace.webapp;

import com.gemini.marketplace.domain.Customer;
import com.gemini.marketplace.domain.OliveOil;
import com.gemini.marketplace.domain.Order;
import com.gemini.marketplace.domain.Supplier;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

@Named("orderBean")
@SessionScoped
public class OrderBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String BASE_URI = "http://localhost:8080/service";
    private static final String LOGO_RESOURCE_PATH = "/resources/images/esoom_logo_512x512.jpg";

    //*
    //* The logged-in user's session (only their orders are shown)
    //*

    @Inject
    private UserSession userSession;

    private Order newOrder = new Order();
    private List<Order> orders = new ArrayList<>();
    private List<OliveOil> availableOils = new ArrayList<>();

    private String selectedOilId;
    private String customerNameInput;

    @PostConstruct
    public void init() {
        resetNewOrder();
        loadAvailableOils();
        loadOrders();
    }

    private void resetNewOrder() {
        newOrder = new Order();
        newOrder.setStatus("PLACED");
    }

    public void loadAvailableOils() {
        try (Client client = ClientBuilder.newClient()) {
            Response response = client.target(BASE_URI)
                    .path("olive-oils")
                    .request(MediaType.APPLICATION_JSON)
                    .get();
            if (response.getStatus() == 200) {
                List<OliveOil> oils = response.readEntity(new GenericType<List<OliveOil>>() {});
                availableOils = (oils != null) ? oils : new ArrayList<>();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void loadOrders() {
        loadAvailableOils();
        try (Client client = ClientBuilder.newClient()) {
            Response response = client.target(BASE_URI)
                    .path("orders")
                    .request(MediaType.APPLICATION_JSON)
                    .get();
            if (response.getStatus() == 200) {
                List<Order> loaded = response.readEntity(new GenericType<List<Order>>() {});
                // The REST API returns every order: only the logged-in user's ones are kept
                orders = new ArrayList<>();
                if (loaded != null) {
                    for (Order order : loaded) {
                        if (isOrderOfLoggedInUser(order)) {
                            orders.add(order);
                        }
                    }
                }
            } else {
                addMessage(FacesMessage.SEVERITY_WARN, "Warning", "Unable to load orders (Status: " + response.getStatus() + ")");
            }
        } catch (Exception e) {
            e.printStackTrace();
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Unable to load orders.");
        }
    }

    public void createOrder() {
        OliveOil chosenOil = availableOils.stream()
                .filter(o -> o.getId() != null && o.getId().equals(selectedOilId))
                .findFirst()
                .orElse(null);

        if (chosenOil == null) {
            addMessage(FacesMessage.SEVERITY_WARN, "Warning", "Please select an olive oil.");
            return;
        }

        if (newOrder.getStatus() == null || newOrder.getStatus().isBlank()) {
            newOrder.setStatus("PLACED");
        }

        newOrder.setOliveOil(chosenOil);
        newOrder.setPricePerLiter(chosenOil.getPricePerLiter());

        Customer customer = new Customer();
        customer.setName(customerNameInput != null && !customerNameInput.isBlank()
                ? customerNameInput.trim()
                : "Anonymous Customer");
        newOrder.setCustomer(customer);
        newOrder.setOrderDate(new Date());

        try (Client client = ClientBuilder.newClient()) {
            Response response = client.target(BASE_URI)
                    .path("orders")
                    .request(MediaType.APPLICATION_JSON)
                    .post(Entity.entity(newOrder, MediaType.APPLICATION_JSON));

            if (response.getStatus() == 201 || response.getStatus() == 200) {
                addMessage(FacesMessage.SEVERITY_INFO, "Success", "Order placed successfully!");
                resetNewOrder();
                customerNameInput = "";
                selectedOilId = null;
                loadOrders();
            } else {
                addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Failed to create order (Status: " + response.getStatus() + ")");
            }
        } catch (Exception e) {
            e.printStackTrace();
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Error communicating with the server.");
        }
    }

    public void deleteOrder(String id) {
        if (id == null || id.isBlank()) {
            return;
        }
        try (Client client = ClientBuilder.newClient()) {
            Response response = client.target(BASE_URI)
                    .path("orders")
                    .path(id)
                    .request(MediaType.APPLICATION_JSON)
                    .delete();

            if (response.getStatus() == 204 || response.getStatus() == 200) {
                addMessage(FacesMessage.SEVERITY_INFO, "Deleted", "The order has been cancelled.");
                loadOrders();
            } else {
                addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Unable to delete order (Status: " + response.getStatus() + ")");
            }
        } catch (Exception e) {
            e.printStackTrace();
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Unable to delete order.");
        }
    }

    //*
    //* Cancel order method
    //* Called by the "Cancel" button of the orders page: the order is kept (in MySQL too),
    //* only its status becomes "CANCELLED", with PUT /service/orders/{id}
    //*

    public void cancelOrder(Order order) {
        if (order == null || order.getId() == null) {
            return;
        }
        String previousStatus = order.getStatus();
        order.setStatus("CANCELLED");

        try (Client client = ClientBuilder.newClient()) {
            Response response = client.target(BASE_URI)
                    .path("orders")
                    .path(order.getId())
                    .request(MediaType.APPLICATION_JSON)
                    .put(Entity.entity(order, MediaType.APPLICATION_JSON));

            if (response.getStatus() == 200) {
                addMessage(FacesMessage.SEVERITY_INFO, "Cancelled", "The order has been cancelled.");
                loadOrders();
            } else {
                order.setStatus(previousStatus);
                addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Unable to cancel order (Status: " + response.getStatus() + ")");
            }
        } catch (Exception e) {
            e.printStackTrace();
            order.setStatus(previousStatus);
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Unable to cancel order.");
        }
    }

    //*
    //* Helper: true if the order belongs to the logged-in user
    //* - Customer: the orders they placed
    //* - Producer or importer: the orders of the olive oils they sell
    //*

    private boolean isOrderOfLoggedInUser(Order order) {
        int userId = userSession.getUser().getId();
        if (userSession.getUser().getType().equals("customer")) {
            return order.getCustomer() != null && order.getCustomer().getId() == userId;
        }
        return order.getOliveOil() != null && order.getOliveOil().getSeller() != null && order.getOliveOil().getSeller().getId() == userId;
    }

    public Supplier getOrderSeller(Order order) {
        if (order == null || order.getOliveOil() == null) {
            return null;
        }
        return order.getOliveOil().getSeller();
    }

    public String getOrderSellerName(Order order) {
        Supplier seller = getOrderSeller(order);
        if (seller == null || seller.getName() == null || seller.getName().isBlank()) {
            return "N/A";
        }
        return seller.getName();
    }

    public void downloadOrderPdf(Order order) {
        if (order == null) {
            return;
        }
        FacesContext facesContext = FacesContext.getCurrentInstance();
        if (facesContext == null) {
            return;
        }
        ExternalContext externalContext = facesContext.getExternalContext();

        String orderId = (order.getId() != null && !order.getId().isBlank()) ? order.getId() : "N/A";
        String status = (order.getStatus() != null && !order.getStatus().isBlank()) ? order.getStatus() : "PLACED";
        String oilName = (order.getOliveOil() != null && order.getOliveOil().getName() != null && !order.getOliveOil().getName().isBlank())
                ? order.getOliveOil().getName() : "Olive Oil";
        String origin = (order.getOliveOil() != null && order.getOliveOil().getOrigin() != null && !order.getOliveOil().getOrigin().isBlank())
                ? order.getOliveOil().getOrigin() : "Mediterranean";
        String sellerName = getOrderSellerName(order);
        String customerName = (order.getCustomer() != null && order.getCustomer().getName() != null && !order.getCustomer().getName().isBlank())
                ? order.getCustomer().getName() : "Guest Customer";

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.ENGLISH);
        String formattedDate = (order.getOrderDate() != null)
                ? sdf.format(order.getOrderDate())
                : sdf.format(new Date());

        double unitPrice = order.getPricePerLiter();
        double qty = order.getQuantityInLiters();
        double totalChf = unitPrice * qty;
        double co2Kg = getOrderCo2Kg(order);

        LogoAsset logo = loadLogoAsset(externalContext);
        String contentStream = buildStyledPdfStream(
                logo != null,
                orderId,
                formattedDate,
                status,
                customerName,
                sellerName,
                oilName,
                origin,
                qty,
                unitPrice,
                totalChf,
                co2Kg
        );

        byte[] pdfBytes = buildPdfDocument(contentStream, logo);
        String safeFileName = orderId.replaceAll("[^a-zA-Z0-9._-]", "_");

        try {
            externalContext.responseReset();
            externalContext.setResponseContentType("application/pdf");
            externalContext.setResponseHeader("Content-Disposition",
                    "attachment; filename=\"Esoom-Order-" + safeFileName + ".pdf\"");
            externalContext.setResponseContentLength(pdfBytes.length);

            try (OutputStream out = externalContext.getResponseOutputStream()) {
                out.write(pdfBytes);
                out.flush();
            }
            facesContext.responseComplete();
        } catch (Exception e) {
            e.printStackTrace();
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Unable to generate PDF.");
        }
    }

    private LogoAsset loadLogoAsset(ExternalContext externalContext) {
        try (InputStream is = externalContext.getResourceAsStream(LOGO_RESOURCE_PATH)) {
            if (is == null) {
                return null;
            }
            byte[] jpegBytes = is.readAllBytes();
            BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(jpegBytes));
            if (image == null) {
                return null;
            }
            return new LogoAsset(jpegBytes, image.getWidth(), image.getHeight());
        } catch (Exception e) {
            return null;
        }
    }

    private String buildStyledPdfStream(
            boolean hasLogo,
            String orderId,
            String orderDate,
            String status,
            String customerName,
            String sellerName,
            String oilName,
            String origin,
            double qty,
            double unitPrice,
            double totalChf,
            double co2Kg
    ) {
        StringBuilder sb = new StringBuilder();

        // Palette sobre et professionnelle (A4 : 595 x 842 pt)
        // Top accent bar (vert olive fonce / charbon)
        sb.append("0.11 0.14 0.12 rg\n");
        sb.append("0 826 595 16 re f\n");

        // Logo a gauche en haut
        if (hasLogo) {
            sb.append("q\n");
            sb.append("44 0 0 44 50 762 cm\n");
            sb.append("/Im1 Do\n");
            sb.append("Q\n");
        }

        // Titre entreprise & document
        int textStartX = hasLogo ? 106 : 50;
        sb.append("BT\n");
        sb.append("/F2 18 Tf\n");
        sb.append("0.09 0.11 0.10 rg\n");
        sb.append(textStartX).append(" 790 Td\n");
        sb.append("(").append(sanitizePdfText("ESOOM MARKETPLACE")).append(") Tj\n");

        sb.append("/F1 9.5 Tf\n");
        sb.append("0.42 0.46 0.44 rg\n");
        sb.append("0 -14 Td\n");
        sb.append("(").append(sanitizePdfText("Artisanal Olive Oil Supply & Order Statement")).append(") Tj\n");
        sb.append("ET\n");

        // Bloc reference commande a droite
        sb.append("BT\n");
        sb.append("/F2 11 Tf\n");
        sb.append("0.09 0.11 0.10 rg\n");
        sb.append("390 792 Td\n");
        sb.append("(").append(sanitizePdfText("ORDER RECEIPT")).append(") Tj\n");

        sb.append("/F1 9.5 Tf\n");
        sb.append("0.25 0.28 0.27 rg\n");
        sb.append("0 -14 Td\n");
        sb.append("(").append(sanitizePdfText("Ref: " + orderId)).append(") Tj\n");
        sb.append("0 -13 Td\n");
        sb.append("(").append(sanitizePdfText("Date: " + orderDate)).append(") Tj\n");
        sb.append("0 -13 Td\n");
        sb.append("(").append(sanitizePdfText("Status: " + status)).append(") Tj\n");
        sb.append("ET\n");

        // Ligne de separation sous l'en-tete
        sb.append("0.84 0.86 0.85 RG\n");
        sb.append("0.8 w\n");
        sb.append("50 742 m 545 742 l S\n");

        // Section Client & Vendeur (deux colonnes)
        sb.append("0.97 0.98 0.97 rg\n");
        sb.append("50 662 235 64 re f\n");
        sb.append("310 662 235 64 re f\n");
        sb.append("0.88 0.90 0.89 RG\n");
        sb.append("0.6 w\n");
        sb.append("50 662 235 64 re S\n");
        sb.append("310 662 235 64 re S\n");

        sb.append("BT\n");
        sb.append("/F2 8.5 Tf\n");
        sb.append("0.42 0.46 0.44 rg\n");
        sb.append("62 708 Td\n");
        sb.append("(").append(sanitizePdfText("BILLED TO")).append(") Tj\n");
        sb.append("/F2 11 Tf\n");
        sb.append("0.09 0.11 0.10 rg\n");
        sb.append("0 -16 Td\n");
        sb.append("(").append(sanitizePdfText(customerName)).append(") Tj\n");
        sb.append("/F1 9 Tf\n");
        sb.append("0.38 0.42 0.40 rg\n");
        sb.append("0 -14 Td\n");
        sb.append("(").append(sanitizePdfText("Marketplace Customer Account")).append(") Tj\n");
        sb.append("ET\n");

        sb.append("BT\n");
        sb.append("/F2 8.5 Tf\n");
        sb.append("0.42 0.46 0.44 rg\n");
        sb.append("322 708 Td\n");
        sb.append("(").append(sanitizePdfText("PRODUCER / SELLER")).append(") Tj\n");
        sb.append("/F2 11 Tf\n");
        sb.append("0.09 0.11 0.10 rg\n");
        sb.append("0 -16 Td\n");
        sb.append("(").append(sanitizePdfText(sellerName)).append(") Tj\n");
        sb.append("/F1 9 Tf\n");
        sb.append("0.38 0.42 0.40 rg\n");
        sb.append("0 -14 Td\n");
        sb.append("(").append(sanitizePdfText("Origin: " + origin)).append(") Tj\n");
        sb.append("ET\n");

        // En-tete du tableau des articles
        sb.append("0.13 0.16 0.14 rg\n");
        sb.append("50 608 495 26 re f\n");

        sb.append("BT\n");
        sb.append("/F2 9 Tf\n");
        sb.append("1 1 1 rg\n");
        sb.append("62 617 Td\n");
        sb.append("(").append(sanitizePdfText("ITEM DESCRIPTION")).append(") Tj\n");
        sb.append("235 0 Td\n");
        sb.append("(").append(sanitizePdfText("VOLUME")).append(") Tj\n");
        sb.append("65 0 Td\n");
        sb.append("(").append(sanitizePdfText("UNIT PRICE")).append(") Tj\n");
        sb.append("75 0 Td\n");
        sb.append("(").append(sanitizePdfText("SUBTOTAL")).append(") Tj\n");
        sb.append("ET\n");

        // Ligne article principale
        sb.append("1 1 1 rg\n");
        sb.append("50 564 495 44 re f\n");
        sb.append("0.88 0.90 0.89 RG\n");
        sb.append("50 564 m 545 564 l S\n");

        String qtyFormatted = String.format(Locale.ROOT, "%.1f L", qty);
        String unitPriceFormatted = String.format(Locale.ROOT, "%.2f CHF", unitPrice);
        String totalFormatted = String.format(Locale.ROOT, "%.2f CHF", totalChf);

        sb.append("BT\n");
        sb.append("/F2 10 Tf\n");
        sb.append("0.09 0.11 0.10 rg\n");
        sb.append("62 588 Td\n");
        sb.append("(").append(sanitizePdfText(oilName)).append(") Tj\n");
        sb.append("/F1 8.5 Tf\n");
        sb.append("0.42 0.46 0.44 rg\n");
        sb.append("0 -13 Td\n");
        sb.append("(").append(sanitizePdfText("Origin: " + origin + "  |  Seller: " + sellerName)).append(") Tj\n");

        sb.append("/F1 9.5 Tf\n");
        sb.append("0.15 0.18 0.16 rg\n");
        sb.append("235 13 Td\n");
        sb.append("(").append(sanitizePdfText(qtyFormatted)).append(") Tj\n");
        sb.append("65 0 Td\n");
        sb.append("(").append(sanitizePdfText(unitPriceFormatted)).append(") Tj\n");
        sb.append("/F2 9.5 Tf\n");
        sb.append("75 0 Td\n");
        sb.append("(").append(sanitizePdfText(totalFormatted)).append(") Tj\n");
        sb.append("ET\n");

        // Bloc Total a droite
        sb.append("0.97 0.98 0.97 rg\n");
        sb.append("340 516 205 34 re f\n");
        sb.append("0.84 0.86 0.85 RG\n");
        sb.append("340 516 205 34 re S\n");

        sb.append("BT\n");
        sb.append("/F2 10 Tf\n");
        sb.append("0.15 0.18 0.16 rg\n");
        sb.append("352 529 Td\n");
        sb.append("(").append(sanitizePdfText("TOTAL AMOUNT")).append(") Tj\n");
        sb.append("/F2 12 Tf\n");
        sb.append("0.09 0.11 0.10 rg\n");
        sb.append("95 0 Td\n");
        sb.append("(").append(sanitizePdfText(totalFormatted)).append(") Tj\n");
        sb.append("ET\n");

        // Encadre Impact CO2 sobre
        sb.append("0.95 0.97 0.95 rg\n");
        sb.append("50 442 495 54 re f\n");
        sb.append("0.72 0.80 0.75 RG\n");
        sb.append("50 442 495 54 re S\n");

        String co2Formatted = String.format(Locale.ROOT, "~%.2f kg CO2", co2Kg);
        sb.append("BT\n");
        sb.append("/F2 9.5 Tf\n");
        sb.append("0.14 0.34 0.22 rg\n");
        sb.append("64 475 Td\n");
        sb.append("(").append(sanitizePdfText("SUSTAINABILITY & CARBON FOOTPRINT")).append(") Tj\n");
        sb.append("/F1 9.5 Tf\n");
        sb.append("0.22 0.26 0.24 rg\n");
        sb.append("0 -15 Td\n");
        sb.append("(").append(sanitizePdfText("Estimated supply & transport impact for this order: " + co2Formatted)).append(") Tj\n");
        sb.append("ET\n");

        // Pied de page
        sb.append("0.86 0.88 0.87 RG\n");
        sb.append("0.6 w\n");
        sb.append("50 72 m 545 72 l S\n");

        sb.append("BT\n");
        sb.append("/F1 8.5 Tf\n");
        sb.append("0.45 0.49 0.47 rg\n");
        sb.append("50 56 Td\n");
        sb.append("(").append(sanitizePdfText("Esoom Marketplace  •  Official Order Document  •  All amounts in CHF")).append(") Tj\n");
        sb.append("0 -12 Td\n");
        sb.append("(").append(sanitizePdfText("Order Reference: " + orderId + "  •  Generated on " + orderDate)).append(") Tj\n");
        sb.append("ET\n");

        return sb.toString();
    }

    private String sanitizePdfText(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)")
                .replaceAll("[^\\x20-\\x7E]", "-");
    }

    private byte[] buildPdfDocument(String contentStream, LogoAsset logo) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] streamBytes = contentStream.getBytes(StandardCharsets.ISO_8859_1);

            boolean includeLogo = (logo != null && logo.jpegBytes != null && logo.jpegBytes.length > 0);
            int objectCount = includeLogo ? 6 : 5;

            String resourcesDict = includeLogo
                    ? "/Resources << /Font << /F1 4 0 R /F2 5 0 R >> /XObject << /Im1 6 0 R >> >>"
                    : "/Resources << /Font << /F1 4 0 R /F2 5 0 R >> >>";

            String obj1 = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n";
            String obj2 = "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n";
            String obj3 = "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                    + resourcesDict + " /Contents 7 0 R >>\nendobj\n";
            String obj4 = "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n";
            String obj5 = "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n";

            String obj6Header = "";
            String obj6Footer = "\nendobj\n";
            if (includeLogo) {
                obj6Header = "6 0 obj\n<< /Type /XObject /Subtype /Image /Width " + logo.width
                        + " /Height " + logo.height
                        + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "
                        + logo.jpegBytes.length + " >>\nstream\n";
            }

            String obj7Header = "7 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n";
            String obj7Footer = "endstream\nendobj\n";

            // Numerotation sequentielle propre des objets 1..7
            int[] offsets = new int[8];
            writeAscii(baos, "%PDF-1.4\n");

            offsets[1] = baos.size();
            writeAscii(baos, obj1);

            offsets[2] = baos.size();
            writeAscii(baos, obj2);

            offsets[3] = baos.size();
            writeAscii(baos, obj3);

            offsets[4] = baos.size();
            writeAscii(baos, obj4);

            offsets[5] = baos.size();
            writeAscii(baos, obj5);

            offsets[6] = baos.size();
            if (includeLogo) {
                writeAscii(baos, obj6Header);
                baos.write(logo.jpegBytes);
                writeAscii(baos, obj6Footer);
            } else {
                writeAscii(baos, "6 0 obj\n<< >>\nendobj\n");
            }

            offsets[7] = baos.size();
            writeAscii(baos, obj7Header);
            baos.write(streamBytes);
            writeAscii(baos, obj7Footer);

            int xrefStart = baos.size();
            writeAscii(baos, "xref\n0 8\n");
            writeAscii(baos, "0000000000 65535 f \n");
            for (int i = 1; i <= 7; i++) {
                writeAscii(baos, String.format(Locale.ROOT, "%010d 00000 n \n", offsets[i]));
            }
            writeAscii(baos, "trailer\n<< /Size 8 /Root 1 0 R >>\nstartxref\n" + xrefStart + "\n%%EOF");

            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build PDF document", e);
        }
    }

    private void writeAscii(ByteArrayOutputStream baos, String text) {
        baos.writeBytes(text.getBytes(StandardCharsets.ISO_8859_1));
    }

    private static final class LogoAsset {
        private final byte[] jpegBytes;
        private final int width;
        private final int height;

        private LogoAsset(byte[] jpegBytes, int width, int height) {
            this.jpegBytes = jpegBytes;
            this.width = width;
            this.height = height;
        }
    }

    public int getOrdersCount() {
        return orders != null ? orders.size() : 0;
    }

    public double getTotalOrderedLiters() {
        if (orders == null || orders.isEmpty()) {
            return 0.0;
        }
        return orders.stream()
                .filter(o -> o != null && !"CANCELLED".equalsIgnoreCase(o.getStatus()))
                .mapToDouble(Order::getQuantityInLiters)
                .sum();
    }

    public double getTotalSpentChf() {
        if (orders == null || orders.isEmpty()) {
            return 0.0;
        }
        return orders.stream()
                .filter(o -> o != null && !"CANCELLED".equalsIgnoreCase(o.getStatus()))
                .mapToDouble(o -> o.getPricePerLiter() * o.getQuantityInLiters())
                .sum();
    }

    public double getOrderCo2Kg(Order order) {
        if (order == null || order.getOliveOil() == null) {
            return 0.0;
        }
        double factor = 0.12;
        OliveOil oil = order.getOliveOil();
        if (oil.getSeller() != null) {
            factor = switch (oil.getSeller().getId()) {
                case 1 -> 0.11;
                case 2 -> 0.19;
                case 3 -> 0.17;
                case 4 -> 0.02;
                default -> 0.12;
            };
        }
        return Math.max(0.0, order.getQuantityInLiters()) * factor;
    }

    public double getTotalEstimatedCo2Kg() {
        if (orders == null || orders.isEmpty()) {
            return 0.0;
        }
        return orders.stream()
                .filter(o -> o != null && !"CANCELLED".equalsIgnoreCase(o.getStatus()))
                .mapToDouble(this::getOrderCo2Kg)
                .sum();
    }

    private void addMessage(FacesMessage.Severity severity, String summary, String detail) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            context.addMessage(null, new FacesMessage(severity, summary, detail));
        }
    }

    public Order getNewOrder() { return newOrder; }
    public void setNewOrder(Order newOrder) { this.newOrder = newOrder; }
    public List<Order> getOrders() { return orders; }
    public List<OliveOil> getAvailableOils() { return availableOils; }
    public String getSelectedOilId() { return selectedOilId; }
    public void setSelectedOilId(String selectedOilId) { this.selectedOilId = selectedOilId; }
    public String getCustomerNameInput() { return customerNameInput; }
    public void setCustomerNameInput(String customerNameInput) { this.customerNameInput = customerNameInput; }
}