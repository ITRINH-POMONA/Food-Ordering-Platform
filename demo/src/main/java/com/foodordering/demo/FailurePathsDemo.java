package com.foodordering.demo;

import com.fasterxml.jackson.databind.JsonNode;

import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Demos of the paths that do not end READY. Each scenario runs against the live system
 * through the public REST APIs, prints every step and writes its own PlantUML diagram
 * to target/&lt;scenario&gt;-run.puml.
 *
 * <pre>
 *   payment-declined   card token tok_fail            -> CANCELLED (PAYMENT_FAILED), kitchen never sees it
 *   wallet-limit       wallet payment over $100       -> CANCELLED (PAYMENT_FAILED)
 *   kitchen-rejects    staff reject the ticket        -> CANCELLED (KITCHEN_REJECTED) + refund
 *   item-unavailable   kitchen can not make an item   -> CANCELLED (KITCHEN_REJECTED) + refund
 *   customer-cancels   cancel before preparation      -> CANCELLED (CUSTOMER_CANCELLED) + refund
 *   invalid-order      empty, bad quantity, unknown   -> 400 with a reason, no order is created
 * </pre>
 *
 * Run one scenario by name, or none for all of them. Options: {@code --step}, {@code --no-color}.
 */
public final class FailurePathsDemo extends DemoSupport {

    private final Map<String, Scenario> scenarios = new LinkedHashMap<>();
    private String dishId;
    private String dishName;

    @FunctionalInterface
    private interface Scenario {
        String run() throws Exception;
    }

    private FailurePathsDemo(List<String> args) {
        super(args);
        scenarios.put("payment-declined", this::paymentDeclined);
        scenarios.put("wallet-limit", this::walletLimit);
        scenarios.put("kitchen-rejects", this::kitchenRejects);
        scenarios.put("item-unavailable", this::itemUnavailable);
        scenarios.put("customer-cancels", this::customerCancels);
        scenarios.put("invalid-order", this::invalidOrder);
    }

    public static void main(String[] args) throws Exception {
        new FailurePathsDemo(List.of(args)).run(List.of(args));
    }

    private void run(List<String> args) throws Exception {
        List<String> chosen = new ArrayList<>(args.stream().filter(a -> !a.startsWith("--")).toList());
        for (String name : chosen) {
            if (!scenarios.containsKey(name)) {
                line("Unknown scenario '" + name + "'. Choose from: " + String.join(", ", scenarios.keySet()));
                System.exit(2);
            }
        }
        if (chosen.isEmpty()) {
            chosen.addAll(scenarios.keySet());
        }

        banner("Food Ordering Platform: paths that do not end READY");
        checkServicesUp();
        JsonNode dish = chickenMenu().get(0);
        dishId = dish.path("id").asText();
        dishName = dish.path("name").asText();

        List<String> summary = new ArrayList<>();
        for (String name : chosen) {
            newRun();
            String outcome = scenarios.get(name).run();
            Path puml = writeDiagram(name + "-run.puml", "Scenario: " + name);
            line(dim("  Diagram: " + puml));
            summary.add(String.format("  %-18s %s", name, outcome));
        }

        banner("Summary");
        summary.forEach(DemoSupport::line);
    }

    // ---------------------------------------------------------------- scenarios

    /** FR-16, A-4: a card with token tok_fail is declined. */
    private String paymentDeclined() throws Exception {
        banner("Scenario payment-declined: the card is declined (FR-16)");

        heading("1. The customer pays by CARD with the test token tok_fail (A-4)");
        String orderId = placeOrder(orderRequest(dishId, 1, "CARD", "tok_fail", null));

        heading("2. The Payment Service declines the card");
        arrow("RabbitMQ", "Payment", "order.placed");
        awaitStatus(orderId, "CANCELLED", "payment.failed", "Payment");
        showPayment(orderId);

        heading("3. The kitchen never hears about the order");
        kitchenNeverSawIt(orderId);
        showHistory(orderId);
        return "CANCELLED, PAYMENT_FAILED, no kitchen ticket";
    }

    /** FR-16, A-4: a wallet payment over $100 is declined. */
    private String walletLimit() throws Exception {
        banner("Scenario wallet-limit: wallet payments over $100 are declined (FR-16)");

        heading("1. The customer orders 10 x " + dishName + " and pays by WALLET");
        line(dim("  (10 items earn the 5% bulk discount, but the total is still over $100)"));
        String orderId = placeOrder(orderRequest(dishId, 10, "WALLET", null, null));

        heading("2. The Payment Service declines the wallet payment");
        arrow("RabbitMQ", "Payment", "order.placed");
        awaitStatus(orderId, "CANCELLED", "payment.failed", "Payment");
        showPayment(orderId);

        heading("3. The kitchen never hears about the order");
        kitchenNeverSawIt(orderId);
        showHistory(orderId);
        return "CANCELLED, PAYMENT_FAILED (wallet limit), no kitchen ticket";
    }

    /** FR-21, FR-17: staff reject a paid order; it is cancelled and refunded. */
    private String kitchenRejects() throws Exception {
        banner("Scenario kitchen-rejects: kitchen staff reject the ticket (FR-21, FR-17)");

        heading("1. The customer places and pays for an order");
        String orderId = placeOrder(orderRequest(dishId, 2, "CARD", "tok_visa", null));
        arrow("RabbitMQ", "Payment", "order.placed");
        awaitStatus(orderId, "PAID", "payment.succeeded", "Payment");
        arrow("Order", "RabbitMQ", "order.paid");
        arrow("RabbitMQ", "Kitchen", "order.paid");
        String ticketId = awaitTicket(orderId, "QUEUED").path("ticketId").asText();

        heading("2. Kitchen staff reject the ticket");
        pause("reject the ticket");
        post(KITCHEN + "/api/tickets/" + ticketId + "/reject", Map.of("reason", "Out of chicken"), 200);
        arrow("Staff", "Kitchen", "POST /api/tickets/{id}/reject \"Out of chicken\"");

        heading("3. Compensation: the order is cancelled and the payment refunded");
        note("kitchen.rejected goes to both Order and Payment");
        awaitStatus(orderId, "CANCELLED", "kitchen.rejected", "Kitchen");
        arrow("RabbitMQ", "Payment", "kitchen.rejected -> refund");
        awaitRefund(orderId);
        showPayment(orderId);
        showHistory(orderId);
        return "CANCELLED, KITCHEN_REJECTED, refunded";
    }

    /** FR-21: the kitchen automatically rejects an order with an item it can not make. */
    private String itemUnavailable() throws Exception {
        banner("Scenario item-unavailable: the kitchen can not make an item (FR-21)");

        heading("1. Kitchen staff mark " + dishName + " as unavailable in the kitchen");
        send("PUT", KITCHEN + "/api/kitchen/unavailable-items/" + dishId, null);
        arrow("Staff", "Kitchen", "PUT /api/kitchen/unavailable-items/{id}");
        try {
            heading("2. A customer orders it anyway and pays");
            line(dim("  (The menu still lists it, so ordering is allowed; only the kitchen knows)"));
            String orderId = placeOrder(orderRequest(dishId, 1, "CASH_ON_PICKUP", null, null));
            arrow("RabbitMQ", "Payment", "order.placed");
            awaitStatus(orderId, "PAID", "payment.succeeded", "Payment");
            arrow("Order", "RabbitMQ", "order.paid");
            arrow("RabbitMQ", "Kitchen", "order.paid");

            heading("3. The kitchen rejects the order when the ticket would be created");
            JsonNode ticket = awaitTicket(orderId, "REJECTED");
            line("Rejection reason: " + bold(ticket.path("rejectionReason").asText()));
            awaitStatus(orderId, "CANCELLED", "kitchen.rejected", "Kitchen");
            arrow("RabbitMQ", "Payment", "kitchen.rejected -> refund");
            awaitRefund(orderId);
            showPayment(orderId);
            showHistory(orderId);
        } finally {
            send("DELETE", KITCHEN + "/api/kitchen/unavailable-items/" + dishId, null);
            line(dim("  (Cleanup: " + dishName + " is available in the kitchen again)"));
        }
        return "CANCELLED, KITCHEN_REJECTED (item unavailable), refunded";
    }

    /** FR-12, FR-22: the customer cancels a paid order before preparation starts. */
    private String customerCancels() throws Exception {
        banner("Scenario customer-cancels: cancel before the kitchen starts (FR-12, FR-22)");

        heading("1. The customer places and pays for an order");
        String orderId = placeOrder(orderRequest(dishId, 1, "WALLET", null, "WELCOME10"));
        arrow("RabbitMQ", "Payment", "order.placed");
        awaitStatus(orderId, "PAID", "payment.succeeded", "Payment");
        arrow("Order", "RabbitMQ", "order.paid");
        arrow("RabbitMQ", "Kitchen", "order.paid");
        awaitTicket(orderId, "QUEUED");

        heading("2. The customer changes their mind and cancels");
        pause("cancel the order");
        HttpResponse<String> r = send("POST", ORDER + "/api/orders/" + orderId + "/cancel", null);
        line("Answered " + bold(String.valueOf(r.statusCode())) + " with status "
                + status(parse(r.body()).path("status").asText()));
        arrow("Customer", "Order", "POST /api/orders/{id}/cancel -> 202 CANCEL_REQUESTED");
        arrow("Order", "RabbitMQ", "order.cancel_requested");
        arrow("RabbitMQ", "Kitchen", "order.cancel_requested");

        heading("3. The ticket is still QUEUED, so the kitchen confirms; Payment refunds");
        awaitTicket(orderId, "CANCELLED");
        awaitStatus(orderId, "CANCELLED", "kitchen.cancel_confirmed", "Kitchen");
        arrow("RabbitMQ", "Payment", "kitchen.cancel_confirmed -> refund");
        awaitRefund(orderId);
        showPayment(orderId);
        showHistory(orderId);
        return "CANCELLED, CUSTOMER_CANCELLED, refunded";
    }

    /** FR-7, AT-3: invalid orders are refused with the reason of the first failing rule. */
    private String invalidOrder() throws Exception {
        banner("Scenario invalid-order: orders that fail validation (FR-7)");
        Map<String, Object> base = orderRequest(dishId, 1, "CARD", "tok_visa", null);
        String customer = (String) base.get("customerId");

        List<Object[]> cases = List.of(
                new Object[] {"No items", List.of()},
                new Object[] {"Quantity 0", List.of(Map.of("menuItemId", dishId, "quantity", 0))},
                new Object[] {"Quantity 11", List.of(Map.of("menuItemId", dishId, "quantity", 11))},
                new Object[] {"Unknown item", List.of(Map.of("menuItemId", "no-such-item", "quantity", 1))},
                new Object[] {"Over $200", List.of(Map.of("menuItemId", dishId, "quantity", 10),
                        Map.of("menuItemId", dishId, "quantity", 10))});
        int i = 1;
        for (Object[] c : cases) {
            heading(i++ + ". " + c[0]);
            Map<String, Object> request = new LinkedHashMap<>(base);
            request.put("items", c[1]);
            HttpResponse<String> r = send("POST", ORDER + "/api/orders", request);
            line("Answered " + red(String.valueOf(r.statusCode())) + ": " + parse(r.body()).path("reason").asText());
            arrow("Customer", "Order", "POST /api/orders (" + c[0] + ") -> " + r.statusCode());
        }

        heading(i + ". Nothing was saved or published");
        int orders = get(ORDER + "/api/orders?customerId=" + customer).size();
        line("Orders stored for this customer: " + bold(String.valueOf(orders)));
        note("no order.placed was published, so Payment and Kitchen saw nothing");
        return "refused with 400 and a reason, no order created";
    }

    // ---------------------------------------------------------------- helpers

    private void kitchenNeverSawIt(String orderId) throws Exception {
        Thread.sleep(500);
        JsonNode ticket = findTicket(orderId);
        if (ticket == null) {
            line("Kitchen tickets for this order: " + bold("none") + dim("  (order.paid was never published)"));
            note("no order.paid, so the kitchen never sees this order");
        } else {
            line(red("Unexpected: the kitchen has a ticket for this order"));
        }
    }
}
