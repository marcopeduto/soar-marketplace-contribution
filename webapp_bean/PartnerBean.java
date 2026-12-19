package com.gemini.marketplace.webapp;

import com.gemini.marketplace.domain.Producer;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.json.JsonArray;
import jakarta.json.JsonObject;
import jakarta.json.JsonValue;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.GenericType;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Named
@RequestScoped
public class PartnerBean {

    private static final String SERVICE_URL = "http://localhost:8080/service";
    private static final Client SERVICE_CLIENT = ClientBuilder.newClient();

    @Inject
    private UserSession userSession;

    private List<Producer> allProducers = new ArrayList<>();
    private List<Producer> partners = new ArrayList<>();
    private String message;

    @PostConstruct
    public void init() {
        if (userSession == null || !userSession.isLoggedIn() || userSession.getUser() == null
                || !"importer".equals(userSession.getUser().getType())) {
            message = "Log in as an importer to manage producer partners.";
            return;
        }
        loadData();
    }

    public void loadData() {
        int importerId = userSession.getUser().getId();
        try {
            Response usersResp = SERVICE_CLIENT.target(SERVICE_URL + "/users")
                    .request(MediaType.APPLICATION_JSON)
                    .get();

            List<Producer> producers = new ArrayList<>();
            if (usersResp.getStatus() == 200) {
                JsonArray usersArray = usersResp.readEntity(JsonArray.class);
                if (usersArray != null) {
                    for (JsonValue val : usersArray) {
                        if (val instanceof JsonObject obj && "producer".equals(obj.getString("type", ""))) {
                            Producer p = new Producer();
                            p.setId(obj.getInt("id", 0));
                            p.setName(obj.getString("name", ""));
                            p.setEmail(obj.getString("email", ""));
                            p.setStreet(obj.getString("street", ""));
                            p.setPostalCode(obj.getString("postalCode", ""));
                            p.setCity(obj.getString("city", ""));
                            p.setRegion(obj.getString("region", ""));
                            p.setCountry(obj.getString("country", ""));
                            if (obj.containsKey("oliveGroveSurfaceArea") && !obj.isNull("oliveGroveSurfaceArea")) {
                                p.setOliveGroveSurfaceArea(obj.getJsonNumber("oliveGroveSurfaceArea").doubleValue());
                            }
                            producers.add(p);
                        }
                    }
                }
            }
            usersResp.close();
            producers.sort(Comparator.comparing(Producer::getName, String.CASE_INSENSITIVE_ORDER));
            this.allProducers = producers;

            Response partnersResp = SERVICE_CLIENT.target(SERVICE_URL + "/users/" + importerId + "/partners")
                    .request(MediaType.APPLICATION_JSON)
                    .get();
            if (partnersResp.getStatus() == 200) {
                List<Producer> loadedPartners = partnersResp.readEntity(new GenericType<List<Producer>>() {});
                this.partners = (loadedPartners != null) ? loadedPartners : new ArrayList<>();
                this.partners.sort(Comparator.comparing(Producer::getName, String.CASE_INSENSITIVE_ORDER));
            } else {
                this.partners = new ArrayList<>();
            }
            partnersResp.close();
        } catch (Exception e) {
            message = "Unable to load producers and partners.";
        }
    }

    public void addPartner(int producerId) {
        if (userSession == null || !userSession.isLoggedIn() || userSession.getUser() == null) {
            return;
        }
        int importerId = userSession.getUser().getId();
        try (Response response = SERVICE_CLIENT.target(SERVICE_URL + "/users/" + importerId + "/partners/" + producerId)
                .request(MediaType.APPLICATION_JSON)
                .post(Entity.json("{}"))) {
            if (response.getStatus() == 200) {
                loadData();
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Producer added to your partners.", null));
            } else {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Could not add partner (status " + response.getStatus() + ").", null));
            }
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error communicating with the service.", null));
        }
    }

    public void removePartner(int producerId) {
        if (userSession == null || !userSession.isLoggedIn() || userSession.getUser() == null) {
            return;
        }
        int importerId = userSession.getUser().getId();
        try (Response response = SERVICE_CLIENT.target(SERVICE_URL + "/users/" + importerId + "/partners/" + producerId)
                .request(MediaType.APPLICATION_JSON)
                .delete()) {
            if (response.getStatus() == 200) {
                loadData();
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Producer removed from your partners.", null));
            } else {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Could not remove partner (status " + response.getStatus() + ").", null));
            }
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error communicating with the service.", null));
        }
    }

    public String getFullCountryName(String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            return "";
        }
        String trimmed = countryCode.trim();
        if (trimmed.length() == 2) {
            String display = new Locale("", trimmed.toUpperCase(Locale.ROOT)).getDisplayCountry(Locale.ENGLISH);
            return (display != null && !display.isBlank()) ? display : trimmed;
        }
        return trimmed;
    }

    public boolean isPartner(int producerId) {
        Set<Integer> partnerIds = new HashSet<>();
        for (Producer p : partners) {
            partnerIds.add(p.getId());
        }
        return partnerIds.contains(producerId);
    }

    public String getMessage() {
        return message;
    }

    public List<Producer> getAllProducers() {
        return allProducers;
    }

    public List<Producer> getPartners() {
        return partners;
    }
}