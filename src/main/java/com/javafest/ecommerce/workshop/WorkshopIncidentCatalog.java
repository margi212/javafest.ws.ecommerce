package com.javafest.ecommerce.workshop;

import java.util.List;
import java.util.Optional;

public final class WorkshopIncidentCatalog {

    private static final String SWAGGER = "Swagger: POST /api/workshop/incidents/{id}/trigger";
    private static final String GRAFANA = "Grafana: E-Commerce dashboard";
    private static final String KIBANA = "Kibana: ecommerce-logs-* filtered by workshop.incident";

    private static final List<String[]> ENTRIES = List.of(
            new String[]{"INC-ECOM-001", "Product listing latency grows with catalogue size"},
            new String[]{"INC-ECOM-002", "CPU saturates during search traffic"},
            new String[]{"INC-ECOM-003", "Heap usage climbs steadily under traffic"},
            new String[]{"INC-ECOM-004", "Requests time out waiting for database connections"},
            new String[]{"INC-ECOM-005", "Product reads return outdated stock after updates"},
            new String[]{"INC-ECOM-006", "Carts reach zero total after repeated coupons"},
            new String[]{"INC-ECOM-007", "Order totals differ from expected amounts"},
            new String[]{"INC-ECOM-008", "Conflicting writes are accepted for one record"},
            new String[]{"INC-ECOM-009", "Stock counts disagree with units sold"},
            new String[]{"INC-ECOM-010", "Multi-item orders fail with database lock errors"},
            new String[]{"INC-ECOM-011", "Reads right after writes return older data"},
            new String[]{"INC-ECOM-012", "Cart requests fail after coupon is applied"},
            new String[]{"INC-ECOM-013", "Request latency spikes while threads sit idle"},
            new String[]{"INC-ECOM-014", "Customers charged more than once for one payment"},
            new String[]{"INC-ECOM-015", "Scheduled job executes more than once per cycle"},
            new String[]{"INC-ECOM-016", "Order events arrive out of sequence"},
            new String[]{"INC-ECOM-017", "Payment failures keep hitting the gateway"},
            new String[]{"INC-ECOM-018", "Failed calls produce bursts of repeated requests"},
            new String[]{"INC-ECOM-019", "Cancelled orders leave stock unavailable"},
            new String[]{"INC-ECOM-020", "Order event processing falls behind"},
            new String[]{"INC-ECOM-021", "Assistant quotes prices and offers that the catalogue does not hold"},
            new String[]{"INC-ECOM-022", "Search returns unrelated products with no errors"},
            new String[]{"INC-ECOM-023", "Refunds are issued to accounts that do not own the orders"},
            new String[]{"INC-ECOM-024", "Automated responder changes consumer offsets during a lag alert"},
            new String[]{"INC-ECOM-025", "Checkout stalls while failures are being analysed"}
    );

    private static final List<WorkshopIncidentInfo> INCIDENTS = ENTRIES.stream()
            .map(e -> new WorkshopIncidentInfo(e[0], e[1], SWAGGER, GRAFANA, KIBANA))
            .toList();

    private WorkshopIncidentCatalog() {
    }

    public static List<WorkshopIncidentInfo> all() {
        return INCIDENTS;
    }

    public static Optional<WorkshopIncidentInfo> find(String rawId) {
        return normalize(rawId).flatMap(id -> INCIDENTS.stream()
                .filter(i -> i.id().equals(id))
                .findFirst());
    }

    public static Optional<String> normalize(String rawId) {
        if (rawId == null) {
            return Optional.empty();
        }
        String value = rawId.trim().toUpperCase();
        if (value.startsWith("INC-ECOM-")) {
            value = value.substring("INC-ECOM-".length());
        }
        if (value.isEmpty() || value.length() > 3 || !value.chars().allMatch(Character::isDigit)) {
            return Optional.empty();
        }
        int number = Integer.parseInt(value);
        if (number < 1 || number > 25) {
            return Optional.empty();
        }
        return Optional.of(String.format("INC-ECOM-%03d", number));
    }
}
