package com.foodordering.demo;

import com.fasterxml.jackson.databind.JsonNode;

import java.nio.file.Path;
import java.util.List;

/**
 * Walks one order through the happy path against the running system and prints
 * every step as it happens:
 *
 * <pre>
 *   import menu -> place order -> payment -> PAID -> kitchen ticket -> PREPARING -> READY
 * </pre>
 *
 * Start the system first (docker compose up, or the "All Services" run configuration
 * with Postgres and RabbitMQ in Docker). Options:
 * <ul>
 *   <li>{@code --step}: wait for Enter before each kitchen action</li>
 *   <li>{@code --no-color}: plain output</li>
 * </ul>
 * Service addresses can be changed with -Dmenu.url, -Dorder.url, -Dpayment.url, -Dkitchen.url.
 * At the end the run is written as a PlantUML sequence diagram to target/happy-path-run.puml.
 *
 * @see FailurePathsDemo for the paths that end CANCELLED or are refused
 */
public final class HappyPathDemo extends DemoSupport {

    private HappyPathDemo(List<String> args) {
        super(args);
    }

    public static void main(String[] args) throws Exception {
        new HappyPathDemo(List.of(args)).run();
    }

    private void run() throws Exception {
        banner("Food Ordering Platform: happy path demo");
        checkServicesUp();
        newRun();

        heading("1. Kitchen staff import meals from TheMealDB (FR-1, FR-3)");
        JsonNode menu = chickenMenu();
        for (int i = 0; i < Math.min(3, menu.size()); i++) {
            JsonNode item = menu.get(i);
            line(String.format("  %-32s $%6.2f", item.path("name").asText(), item.path("price").asDouble()));
        }
        JsonNode dish = menu.get(0);

        heading("2. A customer places an order (FR-6, FR-7, FR-8, FR-10)");
        line("2 x " + dish.path("name").asText() + ", paid by CARD, promo code WELCOME10");
        String orderId = placeOrder(orderRequest(dish.path("id").asText(), 2, "CARD", "tok_visa", "WELCOME10"));
        line(dim("  (NFR-10: answered at once; the rest happens through events)"));

        heading("3. Payment runs asynchronously (FR-14)");
        arrow("RabbitMQ", "Payment", "order.placed");
        awaitStatus(orderId, "PAID", "payment.succeeded", "Payment");
        showPayment(orderId);
        arrow("Order", "RabbitMQ", "order.paid (carries the items)");

        heading("4. The kitchen receives a ticket (FR-19)");
        arrow("RabbitMQ", "Kitchen", "order.paid");
        String ticketId = awaitTicket(orderId, "QUEUED").path("ticketId").asText();

        heading("5. Kitchen staff start preparing (FR-20, FR-23)");
        pause("start preparing");
        post(KITCHEN + "/api/tickets/" + ticketId + "/start", null, 200);
        arrow("Staff", "Kitchen", "POST /api/tickets/{id}/start");
        awaitStatus(orderId, "PREPARING", "kitchen.preparing", "Kitchen");

        heading("6. Kitchen staff mark it ready (FR-20, FR-23)");
        pause("mark it ready");
        post(KITCHEN + "/api/tickets/" + ticketId + "/ready", null, 200);
        arrow("Staff", "Kitchen", "POST /api/tickets/{id}/ready");
        awaitStatus(orderId, "READY", "kitchen.ready", "Kitchen");

        heading("7. The customer checks the order (FR-11)");
        showHistory(orderId);

        Path puml = writeDiagram("happy-path-run.puml", "Happy path run for order " + orderId.substring(0, 8));
        banner("Done: order is READY. Sequence diagram of this run: " + puml);
    }
}
