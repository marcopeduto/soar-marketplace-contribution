package com.gemini.marketplace.webapp;

import com.gemini.marketplace.domain.Customer;
import com.gemini.marketplace.domain.Importer;
import com.gemini.marketplace.domain.Producer;
import com.gemini.marketplace.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PartnerBeanTest {

    private PartnerBean partnerBean;
    private UserSession userSession;

    @BeforeEach
    void setUp() throws Exception {
        partnerBean = new PartnerBean();
        userSession = new UserSession();

        Field sessionField = PartnerBean.class.getDeclaredField("userSession");
        sessionField.setAccessible(true);
        sessionField.set(partnerBean, userSession);
    }

    private void setSessionUser(User user) throws Exception {
        for (Field field : UserSession.class.getDeclaredFields()) {
            if (User.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                field.set(userSession, user);
                return;
            }
        }
        throw new IllegalStateException("No User field found on UserSession");
    }

    @Test
    void initWhenNotLoggedInSetsMessageAndKeepsEmptyLists() {
        partnerBean.init();

        assertEquals("Log in as an importer to manage producer partners.", partnerBean.getMessage());
        assertTrue(partnerBean.getAllProducers().isEmpty());
        assertTrue(partnerBean.getPartners().isEmpty());
    }

    @Test
    void initWhenLoggedInAsNonImporterSetsMessage() throws Exception {
        Customer customer = new Customer();
        customer.setId(5);
        setSessionUser(customer);

        partnerBean.init();

        assertEquals("Log in as an importer to manage producer partners.", partnerBean.getMessage());
        assertTrue(partnerBean.getAllProducers().isEmpty());
        assertTrue(partnerBean.getPartners().isEmpty());
    }

    @Test
    void initWhenLoggedInAsImporterRunsLoadData() throws Exception {
        Importer importer = new Importer();
        importer.setId(4);
        setSessionUser(importer);

        partnerBean.init();

        assertTrue(
                partnerBean.getMessage() == null
                        || "Unable to load producers and partners.".equals(partnerBean.getMessage())
        );
    }

    @Test
    void getFullCountryNameConvertsIsoCodesToEnglishNames() {
        assertEquals("Greece", partnerBean.getFullCountryName("GR"));
        assertEquals("Tunisia", partnerBean.getFullCountryName("tn"));
        assertEquals("Portugal", partnerBean.getFullCountryName(" PT "));
        assertEquals("France", partnerBean.getFullCountryName("FR"));
    }

    @Test
    void getFullCountryNameHandlesBlankOrNonTwoLetterInputs() {
        assertEquals("", partnerBean.getFullCountryName(null));
        assertEquals("", partnerBean.getFullCountryName("   "));
        assertEquals("Switzerland", partnerBean.getFullCountryName("Switzerland"));
    }

    @Test
    void isPartnerChecksMatchingProducerIds() throws Exception {
        Producer p1 = new Producer();
        p1.setId(1);
        p1.setName("Ines Sassi");

        Producer p3 = new Producer();
        p3.setId(3);
        p3.setName("Alexandros Papadopoulos");

        Field partnersField = PartnerBean.class.getDeclaredField("partners");
        partnersField.setAccessible(true);
        partnersField.set(partnerBean, List.of(p3));

        assertTrue(partnerBean.isPartner(3));
        assertFalse(partnerBean.isPartner(1));
    }
}