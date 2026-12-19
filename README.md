# SOAR Marketplace (ESOOM) — Contribution Showcase

> **Note:** This repository showcases excerpts and test suites from my contribution to the **SOAR Marketplace (ESOOM)** group project, built for the *Software Architectures* course (Master in Information Systems – MScIS, HEC Lausanne / University of Lausanne). The full team repository (`Nemmcy/soar-marketplace`) remains private by mutual agreement.

---

## Project Context

**SOAR Marketplace (ESOOM)** is a marketplace for artisanal olive oils connecting **customers**, **producers**, and **importers**.

- **Customers:** browse and filter the catalogue, simulate costs in CHF and carbon footprint, place/track/cancel orders, and download PDF receipts.
- **Producers & importers:** manage listings, stock levels (including low-stock filtering and +50L restock), and producer partnerships.

---

## My Contribution

### Web Layer (`webapp` — Jakarta Faces / PrimeFaces & CDI Beans)
- `partners.xhtml` & `PartnerBean.java`: importer partner management (listing producers, adding/removing partners via `/service/users/{id}/partners`).
- `orders.xhtml` & `OrderBean.java`: order tracking, cancellation (`PUT /service/orders/{id}`), totals/CO₂ summaries, and server-side PDF receipt generation.
- `inventory.xhtml` & `OliveOilBean.java`: catalogue filtering/sorting, stock management, quick +50L restock, and CRUD dialogs.
- **Visual assets (`webapp/src/main/webapp/resources/images/`):** `esoom_logo.svg`, `esoom_logo_512x512.jpg`, `olives-scaled-1.jpg`, and `world_map.svg` (used across layout, About page, PDF receipts, and CO₂ map views).

### REST API (`service` — Jakarta REST)
- `OrderResource.java` & `OliveOilResource.java`: CRUD endpoints, stock validation on order creation, and `AppState` integration.

### Domain Model (`domain` — JPA Entities)
- `Order.java` & `OliveOil.java`: persistence mappings and relationships.

### JUnit 5 Test Suites
- **`domain` tests (`domain/src/test/java/com/gemini/marketplace/domain/`):** `CustomerTest.java`, `ImporterTest.java`, `OliveOilTest.java`, `OrderTest.java`, `ProducerTest.java`, `SupplierTest.java`, `UserTest.java`.
- **`service` tests (`service/src/test/java/com/gemini/marketplace/service/`):** `AppConfigTest.java`, `AppStateTest.java`, `HealthResourceTest.java`, `OliveOilResourceTest.java`, `OrderResourceTest.java`, `UserResourceTest.java`.

*(Shared team dependencies—such as `UserSession`, `AppState`, remaining entities, and Docker/Payara configuration—are omitted to respect team confidentiality.)*

---

## Tech Stack

- **Backend & API:** Java, Jakarta EE 10 (Jakarta REST / JAX-RS, CDI), Jakarta Persistence (JPA)
- **Frontend:** Jakarta Faces (JSF / Facelets), PrimeFaces 14
- **Testing & Runtime:** JUnit 5, Maven, Payara Server 6, Docker Compose
