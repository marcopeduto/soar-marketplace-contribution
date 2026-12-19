package com.gemini.marketplace.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void newUser_shouldSetTypeFromClassNameAndInitializeFields() {
        User user = new User(
                "Alice",
                "alice@example.com",
                "hashedPwd",
                "Rue du Midi 2",
                "1003",
                "Lausanne",
                "Vaud",
                "CH"
        );

        assertEquals(0, user.getId());
        assertEquals("user", user.getType());
        assertEquals("Alice", user.getName());
        assertEquals("alice@example.com", user.getEmail());
        assertEquals("hashedPwd", user.getPassword());
        assertEquals("Rue du Midi 2", user.getStreet());
        assertEquals("1003", user.getPostalCode());
        assertEquals("Lausanne", user.getCity());
        assertEquals("Vaud", user.getRegion());
        assertEquals("CH", user.getCountry());
    }

    @Test
    void subclasses_shouldPopulateTypeInLowercase() {
        assertEquals("customer", new Customer().getType());
        assertEquals("producer", new Producer().getType());
        assertEquals("importer", new Importer().getType());
        assertEquals("supplier", new Supplier().getType());
    }

    @Test
    void replaceWith_shouldCopyAccountDetailsWithoutOverwritingIdOrType() {
        User target = new User(
                "Ancien Nom",
                "old@example.com",
                "oldHash",
                "Vieille Rue 1",
                "1000",
                "Lausanne",
                "Vaud",
                "CH"
        );
        target.setId(42);
        target.setType("custom-type");

        User source = new User(
                "Nouveau Nom",
                "new@example.com",
                "newHash",
                "Nouvelle Avenue 9",
                "1200",
                "Genève",
                "Genève",
                "CH"
        );
        source.setId(99);
        source.setType("ignored");

        target.replaceWith(source);

        assertEquals(42, target.getId());
        assertEquals("custom-type", target.getType());
        assertEquals("Nouveau Nom", target.getName());
        assertEquals("new@example.com", target.getEmail());
        assertEquals("newHash", target.getPassword());
        assertEquals("Nouvelle Avenue 9", target.getStreet());
        assertEquals("1200", target.getPostalCode());
        assertEquals("Genève", target.getCity());
        assertEquals("Genève", target.getRegion());
        assertEquals("CH", target.getCountry());
    }
}