package com.gemini.marketplace.webapp;

import com.gemini.marketplace.domain.Customer;
import com.gemini.marketplace.domain.Importer;
import com.gemini.marketplace.domain.OliveOil;
import com.gemini.marketplace.domain.Order;
import com.gemini.marketplace.domain.Producer;
import com.gemini.marketplace.domain.Supplier;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

@Named("oliveOilBean")
@SessionScoped
public class OliveOilBean implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String BASE_URL = "http://localhost:8080/service/olive-oils";
    private static final String ORDERS_URL = "http://localhost:8080/service/orders";

    @Inject
    private UserSession userSession;

    private List<OliveOil> allOliveOils = new ArrayList<>();
    private List<OliveOil> oliveOils = new ArrayList<>();
    private OliveOil newOil = new OliveOil();
    private OliveOil selectedOil;
    private String searchOrigin = "";
    private String selectedType = "ALL";
    private String sortOrder = "NONE";
    private boolean lowStockOnly = false;
    private boolean sortByCo2 = false;

    private double orderQuantityLiters = 1.0;

    @PostConstruct
    public void init() {
        loadOliveOils();
    }

    public void loadOliveOils() {
        try (Client client = ClientBuilder.newClient()) {
            List<OliveOil> fetched = client.target(BASE_URL)
                    .request(MediaType.APPLICATION_JSON)
                    .get(new GenericType<List<OliveOil>>() {});
            allOliveOils = (fetched != null) ? fetched : new ArrayList<>();
            applyViewFiltersAndSort();
        } catch (Exception e) {
            e.printStackTrace();
            allOliveOils = new ArrayList<>();
            oliveOils = new ArrayList<>();
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Unable to load olive oils from the server.");
        }
    }

    public String addOliveOil() {
        // MySQL refuses an olive oil without seller and producer: the logged-in supplier sells it
        if (userSession.getUser() instanceof Producer producer) {
            newOil.setSeller(producer);
            newOil.setProducer(producer);
        }
        else if (userSession.getUser() instanceof Importer importer) {
            // An importer sells the olive oil of its partner producers: the first partner is used as producer
            if (importer.getPartnerProducers().isEmpty()) {
                addMessage(FacesMessage.SEVERITY_WARN, "No partner", "Add a partner producer first: an importer sells the olive oil of its partners.");
                return null;
            }
            newOil.setSeller(importer);
            newOil.setProducer(importer.getPartnerProducers().get(0));
        }

        try (Client client = ClientBuilder.newClient()) {
            Response response = client.target(BASE_URL)
                    .request(MediaType.APPLICATION_JSON)
                    .post(Entity.entity(newOil, MediaType.APPLICATION_JSON));

            if (response.getStatus() == 200 || response.getStatus() == 201) {
                loadOliveOils();
                newOil = new OliveOil();
                addMessage(FacesMessage.SEVERITY_INFO, "Success", "Olive oil added!");
            } else {
                addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Failed to add olive oil (Status: " + response.getStatus() + ")");
            }
        } catch (Exception e) {
            e.printStackTrace();
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Error connecting to the Web Service.");
        }
        return null;
    }

    public void selectOilForManage(OliveOil oil) {
        if (oil != null) {
            this.selectedOil = new OliveOil();
            this.selectedOil.setId(oil.getId());
            this.selectedOil.setName(oil.getName());
            this.selectedOil.setType(oil.getType());
            this.selectedOil.setOliveVariety(oil.getOliveVariety());
            this.selectedOil.setOrigin(oil.getOrigin());
            this.selectedOil.setPricePerLiter(oil.getPricePerLiter());
            this.selectedOil.setAvailableLiters(oil.getAvailableLiters());
            this.selectedOil.setProducer(oil.getProducer());
            this.selectedOil.setSeller(oil.getSeller());
            this.orderQuantityLiters = 1.0;
        }
    }

    public void restockSelectedOil50L() {
        if (selectedOil == null) {
            return;
        }
        double updatedStock = selectedOil.getAvailableLiters() + 50.0;
        selectedOil.setAvailableLiters(updatedStock);
    }

    public String getCurrentCustomerName() {
        if (userSession != null && userSession.isLoggedIn() && userSession.getUser() != null) {
            String name = userSession.getUser().getName();
            if (name != null && !name.isBlank()) {
                return name;
            }
        }
        return "Guest";
    }

    public void confirmOrderFromCatalog() {
        if (selectedOil == null || selectedOil.getId() == null) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "No olive oil selected.");
            return;
        }
        if (orderQuantityLiters <= 0) {
            addMessage(FacesMessage.SEVERITY_WARN, "Invalid quantity", "Quantity must be greater than 0 liters.");
            return;
        }
        if (orderQuantityLiters > selectedOil.getAvailableLiters()) {
            addMessage(FacesMessage.SEVERITY_WARN, "Insufficient stock", "Requested quantity exceeds available stock.");
            return;
        }

        // No id: the REST API gives the new order a UUID, like the sample orders
        Order order = new Order();
        order.setOliveOil(selectedOil);
        order.setQuantityInLiters(orderQuantityLiters);
        order.setPricePerLiter(selectedOil.getPricePerLiter());
        order.setOrderDate(new Date());
        order.setStatus("PLACED");

        if (userSession != null && userSession.isLoggedIn() && userSession.getUser() instanceof Customer loggedCustomer) {
            order.setCustomer(loggedCustomer);
        } else {
            Customer customer = new Customer();
            customer.setName(getCurrentCustomerName());
            order.setCustomer(customer);
        }

        try (Client client = ClientBuilder.newClient()) {
            Response response = client.target(ORDERS_URL)
                    .request(MediaType.APPLICATION_JSON)
                    .post(Entity.entity(order, MediaType.APPLICATION_JSON));

            if (response.getStatus() == 200 || response.getStatus() == 201) {
                loadOliveOils();
                selectedOil = null;
                orderQuantityLiters = 1.0;
                addMessage(FacesMessage.SEVERITY_INFO, "Order confirmed", "Your order has been confirmed.");
            } else {
                addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Unable to place order (Status: " + response.getStatus() + ")");
            }
        } catch (Exception e) {
            e.printStackTrace();
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Error connecting to the order service.");
        }
    }

    public void updateOliveOil() {
        if (selectedOil == null || selectedOil.getId() == null) {
            return;
        }
        try (Client client = ClientBuilder.newClient()) {
            Response response = client.target(BASE_URL + "/" + selectedOil.getId())
                    .request(MediaType.APPLICATION_JSON)
                    .put(Entity.entity(selectedOil, MediaType.APPLICATION_JSON));

            if (response.getStatus() == 200) {
                loadOliveOils();
                selectedOil = null;
                addMessage(FacesMessage.SEVERITY_INFO, "Updated", "Olive oil listing updated.");
            } else {
                addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Failed to update listing (Status: " + response.getStatus() + ")");
            }
        } catch (Exception e) {
            e.printStackTrace();
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Error while updating olive oil.");
        }
    }

    public void deleteOliveOil(String id) {
        try (Client client = ClientBuilder.newClient()) {
            Response response = client.target(BASE_URL + "/" + id)
                    .request()
                    .delete();

            if (response.getStatus() == 200 || response.getStatus() == 204) {
                loadOliveOils();
                if (selectedOil != null && id != null && id.equals(selectedOil.getId())) {
                    selectedOil = null;
                }
                addMessage(FacesMessage.SEVERITY_INFO, "Deleted", "Olive oil deleted.");
            } else {
                addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Unable to delete olive oil (Status: " + response.getStatus() + ")");
            }
        } catch (Exception e) {
            e.printStackTrace();
            addMessage(FacesMessage.SEVERITY_ERROR, "Error", "Error while deleting olive oil.");
        }
    }

    public void filterByOrigin() {
        applyViewFiltersAndSort();
        if (oliveOils.isEmpty() && searchOrigin != null && !searchOrigin.trim().isEmpty()) {
            addMessage(FacesMessage.SEVERITY_WARN, "Info", "No results found for this origin.");
        }
    }

    public void filterByType(String type) {
        this.selectedType = (type == null || type.isBlank()) ? "ALL" : type;
        applyViewFiltersAndSort();
    }

    public void toggleSortByCo2() {
        this.sortByCo2 = !this.sortByCo2;
        if (this.sortByCo2) {this.sortOrder = "NONE";}
        applyViewFiltersAndSort();
    }

    public void toggleLowStockOnly() {
        this.lowStockOnly = !this.lowStockOnly;
        applyViewFiltersAndSort();
    }

    public void sortByPrice() {
        if (!"NONE".equals(this.sortOrder)) {this.sortByCo2 = false;}
        applyViewFiltersAndSort();}

    public void resetFilter() {
        this.searchOrigin = "";
        this.selectedType = "ALL";
        this.sortOrder = "NONE";
        this.lowStockOnly = false;
        this.sortByCo2 = false;
        applyViewFiltersAndSort();
    }

    private void applyViewFiltersAndSort() {
        List<OliveOil> result = new ArrayList<>();
        String originQuery = (searchOrigin != null) ? searchOrigin.trim().toLowerCase() : "";
        String typeQuery = (selectedType != null) ? selectedType.trim().toLowerCase() : "all";

        for (OliveOil oil : allOliveOils) {
            if (oil == null) {
                continue;
            }
            // Inventory: a producer or importer only sees the olive oils it sells (customers see them all in the catalogue)
            if (userSession.getUser() instanceof Supplier supplier && (oil.getSeller() == null || oil.getSeller().getId() != supplier.getId())) {
                continue;
            }
            if (!originQuery.isEmpty()) {
                String oilOrigin = oil.getOrigin() != null ? oil.getOrigin().toLowerCase() : "";
                if (!oilOrigin.contains(originQuery)) {
                    continue;
                }
            }
            if (!"all".equals(typeQuery)) {
                String oilType = oil.getType() != null ? oil.getType().toLowerCase() : "";
                if (!oilType.equals(typeQuery)) {
                    continue;
                }
            }
            if (lowStockOnly && oil.getAvailableLiters() >= 20.0) {
                continue;
            }
            result.add(oil);
        }

        if (sortByCo2) {
            result.sort(Comparator.comparingDouble(this::getCo2FactorPerLiter));
        } else if ("ASC".equals(sortOrder)) {
            result.sort(Comparator.comparingDouble(OliveOil::getPricePerLiter));
        } else if ("DESC".equals(sortOrder)) {
            result.sort(Comparator.comparingDouble(OliveOil::getPricePerLiter).reversed());
        }

        this.oliveOils = result;
    }

    public boolean isInStock(OliveOil oil) {
        return oil != null && oil.getAvailableLiters() > 0;
    }

    public double getCo2FactorPerLiter(OliveOil oil) {
        if (oil == null || oil.getSeller() == null) {
            return 0.12;
        }
        return switch (oil.getSeller().getId()) {
            case 1 -> 0.11;
            case 2 -> 0.19;
            case 3 -> 0.17;
            case 4 -> 0.02;
            default -> 0.12;
        };
    }

    public String getCo2Info(OliveOil oil) {
        if (oil == null || oil.getSeller() == null) {
            return "N/A";
        }
        return switch (oil.getSeller().getId()) {
            case 1 -> "0.11 kg CO2 / kg (delivery)";
            case 2 -> "0.19 kg CO2 / kg (delivery)";
            case 3 -> "0.17 kg CO2 / kg (delivery)";
            case 4 -> "0.02 kg CO2 / kg (delivery)";
            default -> "N/A";
        };
    }

    public double getEstimatedCo2Kg() {
        if (selectedOil == null) {
            return 0.0;
        }
        double qty = Math.max(0.0, orderQuantityLiters);
        return qty * getCo2FactorPerLiter(selectedOil);
    }

    public double getEquivalentCarKm() {
        return getEstimatedCo2Kg() / 0.12;
    }

    public boolean isLowCarbonOrigin(OliveOil oil) {
        return oil != null && getCo2FactorPerLiter(oil) <= 0.05;
    }

    public int getOliveOilCount() {
        return oliveOils != null ? oliveOils.size() : 0;
    }

    public double getTotalAvailableLiters() {
        if (oliveOils == null || oliveOils.isEmpty()) {
            return 0.0;
        }
        return oliveOils.stream()
                .mapToDouble(OliveOil::getAvailableLiters)
                .sum();
    }

    private void addMessage(FacesMessage.Severity severity, String summary, String detail) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            context.addMessage(null, new FacesMessage(severity, summary, detail));
        }
    }

    public List<OliveOil> getOliveOils() {
        return oliveOils;
    }

    public void setOliveOils(List<OliveOil> oliveOils) {
        this.oliveOils = oliveOils;
    }

    public OliveOil getNewOil() {
        return newOil;
    }

    public void setNewOil(OliveOil newOil) {
        this.newOil = newOil;
    }

    public OliveOil getSelectedOil() {
        return selectedOil;
    }

    public void setSelectedOil(OliveOil selectedOil) {
        this.selectedOil = selectedOil;
    }

    public String getSearchOrigin() {
        return searchOrigin;
    }

    public void setSearchOrigin(String searchOrigin) {
        this.searchOrigin = searchOrigin;
    }

    public String getSelectedType() {
        return selectedType;
    }

    public void setSelectedType(String selectedType) {
        this.selectedType = selectedType;
    }

    public String getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(String sortOrder) {
        this.sortOrder = sortOrder;
    }

    public boolean isLowStockOnly() {
        return lowStockOnly;
    }

    public void setLowStockOnly(boolean lowStockOnly) {
        this.lowStockOnly = lowStockOnly;
    }

    public double getOrderQuantityLiters() {
        return orderQuantityLiters;
    }

    public void setOrderQuantityLiters(double orderQuantityLiters) {
        this.orderQuantityLiters = orderQuantityLiters;
    }
    public boolean isSortByCo2() {
        return sortByCo2;
    }
    public void setSortByCo2(boolean sortByCo2) {
        this.sortByCo2 = sortByCo2;
    }
}