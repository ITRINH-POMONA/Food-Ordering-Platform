package com.foodordering.demo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Shared plumbing for the demos: HTTP calls to the public REST APIs, waiting for
 * asynchronous status changes, console output and the PlantUML diagram of a run.
 */
abstract class DemoSupport {

    static final String MENU = System.getProperty("menu.url", "http://localhost:8081");
    static final String ORDER = System.getProperty("order.url", "http://localhost:8082");
    static final String PAYMENT = System.getProperty("payment.url", "http://localhost:8083");
    static final String KITCHEN = System.getProperty("kitchen.url", "http://localhost:8084");

    static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper json = new ObjectMapper();
    private final boolean step;
    private final boolean color;
    private final Scanner in = new Scanner(System.in);
    private List<String> diagram = new ArrayList<>();
    private long start = System.nanoTime();

    DemoSupport(List<String> args) {
        this.step = args.contains("--step");
        this.color = !args.contains("--no-color");
    }

    /** Starts recording a new run: resets the clock and the diagram. */
    void newRun() {
        start = System.nanoTime();
        diagram = new ArrayList<>();
    }

    // ---------------------------------------------------------------- common steps

    void checkServicesUp() {
        heading("Check that every service is up (FR-25)");
        Map<String, String> services = new LinkedHashMap<>();
        services.put("Menu", MENU);
        services.put("Order", ORDER);
        services.put("Payment", PAYMENT);
        services.put("Kitchen", KITCHEN);
        for (var s : services.entrySet()) {
            String status = healthOf(s.getValue());
            line(("UP".equals(status) ? green("UP  ") : red(status + " "))
                    + String.format("%-16s", s.getKey() + " Service") + dim(s.getValue()));
            if (!"UP".equals(status)) {
                line(red("Start the system first (see README), then run this demo again."));
                System.exit(1);
            }
        }
    }

    /** Makes sure chicken dishes are on the menu and returns them. */
    JsonNode chickenMenu() throws Exception {
        JsonNode menu = get(MENU + "/api/menu?category=Chicken");
        if (menu.isEmpty()) {
            JsonNode imported = post(MENU + "/api/menu/import", Map.of("query", "chicken"), 200);
            line("Imported " + bold(imported.path("imported").asText()) + " meals from TheMealDB");
            arrow("Staff", "Menu", "POST /api/menu/import");
            menu = get(MENU + "/api/menu?category=Chicken");
        }
        return menu;
    }

    Map<String, Object> orderRequest(String menuItemId, int quantity, String method, String cardToken,
                                     String promoCode) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("customerId", "demo-" + System.currentTimeMillis());
        request.put("customerName", "Demo Customer");
        request.put("items", List.of(Map.of("menuItemId", menuItemId, "quantity", quantity)));
        request.put("paymentMethod", method);
        request.put("cardToken", cardToken);
        request.put("promoCode", promoCode);
        return request;
    }

    /** Places an order, prints the answer and returns the order id. */
    String placeOrder(Map<String, Object> request) throws Exception {
        long t0 = System.nanoTime();
        JsonNode order = post(ORDER + "/api/orders", request, 201);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        String orderId = order.path("orderId").asText();
        line(String.format("Subtotal $%.2f, discount $%.2f, total %s",
                order.path("subtotal").asDouble(), order.path("discount").asDouble(),
                bold(String.format("$%.2f", order.path("total").asDouble()))));
        line("Order " + bold(orderId));
        line("Answered in " + ms + " ms with status " + status(order.path("status").asText()));
        arrow("Customer", "Order", "POST /api/orders -> 201 PENDING_PAYMENT");
        arrow("Order", "RabbitMQ", "order.placed");
        return orderId;
    }

    /**
     * Waits until the order has reached a status, drawing the event that caused it.
     *
     * @return the order as it is then
     */
    JsonNode awaitStatus(String orderId, String expected, String event, String from) throws Exception {
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            JsonNode order = get(ORDER + "/api/orders/" + orderId);
            // Look in the history, not just the current status: a fast saga can move
            // past a status (PAID -> CANCELLED) between two polls.
            boolean reached = false;
            for (JsonNode h : order.path("history")) {
                reached |= expected.equals(h.path("status").asText());
            }
            if (reached) {
                arrow(from, "RabbitMQ", event);
                arrow("RabbitMQ", "Order", event + " -> " + expected);
                String reason = "CANCELLED".equals(expected) ? order.path("cancellationReason").asText("") : "";
                line(elapsed() + "Order is now " + status(expected)
                        + (reason.isEmpty() || "null".equals(reason) ? "" : " with reason " + bold(reason)));
                return order;
            }
            Thread.sleep(200);
        }
        throw new IllegalStateException("Order did not reach " + expected + " within " + TIMEOUT.toSeconds() + "s");
    }

    /** Waits until the refund is recorded on the order (payment.refunded). */
    void awaitRefund(String orderId) throws Exception {
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            if (get(ORDER + "/api/orders/" + orderId).path("refunded").asBoolean()) {
                arrow("Payment", "RabbitMQ", "payment.refunded");
                arrow("RabbitMQ", "Order", "payment.refunded (recorded in history)");
                line(elapsed() + "Refund recorded on the order");
                return;
            }
            Thread.sleep(200);
        }
        throw new IllegalStateException("No refund recorded within " + TIMEOUT.toSeconds() + "s");
    }

    /** Waits for the order's ticket to appear with a status, and returns it. */
    JsonNode awaitTicket(String orderId, String ticketStatus) throws Exception {
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            for (JsonNode t : get(KITCHEN + "/api/tickets?status=" + ticketStatus)) {
                if (orderId.equals(t.path("orderId").asText())) {
                    line(elapsed() + "Kitchen ticket " + bold(t.path("ticketId").asText().substring(0, 8))
                            + " is " + status(ticketStatus));
                    return t;
                }
            }
            Thread.sleep(200);
        }
        throw new IllegalStateException("No " + ticketStatus + " ticket within " + TIMEOUT.toSeconds() + "s");
    }

    /** Returns the order's ticket in any status, or null if the kitchen never saw the order. */
    JsonNode findTicket(String orderId) throws Exception {
        for (String s : List.of("QUEUED", "PREPARING", "READY", "REJECTED", "CANCELLED")) {
            for (JsonNode t : get(KITCHEN + "/api/tickets?status=" + s)) {
                if (orderId.equals(t.path("orderId").asText())) {
                    return t;
                }
            }
        }
        return null;
    }

    void showPayment(String orderId) throws Exception {
        JsonNode p = get(PAYMENT + "/api/payments/order/" + orderId);
        String reason = p.path("reason").asText("");
        line(String.format("Payment record: %s by %s, $%.2f%s", status(p.path("status").asText()),
                p.path("method").asText(), p.path("amount").asDouble(),
                reason.isEmpty() || "null".equals(reason) ? "" : dim("  (" + reason + ")")));
        arrow("Customer", "Payment", "GET /api/payments/order/{id} -> " + p.path("status").asText());
    }

    void showHistory(String orderId) throws Exception {
        JsonNode order = get(ORDER + "/api/orders/" + orderId);
        arrow("Customer", "Order", "GET /api/orders/{id} -> " + order.path("status").asText());
        line("Status history:");
        String first = null;
        for (JsonNode h : order.path("history")) {
            String ts = h.path("timestamp").asText();
            first = first == null ? ts : first;
            long offset = Duration.between(Instant.parse(first), Instant.parse(ts)).toMillis();
            line(String.format("  +%6d ms  %-28s %s", offset, status(h.path("status").asText()),
                    dim(h.path("note").asText())));
        }
    }

    void pause(String action) throws InterruptedException {
        if (step) {
            System.out.print(dim("  Press Enter to " + action + "... "));
            in.nextLine();
        } else {
            Thread.sleep(1000);
        }
    }

    // ---------------------------------------------------------------- HTTP

    String healthOf(String baseUrl) {
        try {
            return get(baseUrl + "/actuator/health").path("status").asText("DOWN");
        } catch (Exception e) {
            return "DOWN";
        }
    }

    JsonNode get(String url) throws IOException, InterruptedException {
        HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(5))
                .header("Accept", "application/json").GET().build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() >= 400) {
            throw new IllegalStateException("GET " + url + " -> " + r.statusCode() + " " + r.body());
        }
        return json.readTree(r.body());
    }

    JsonNode post(String url, Object body, int expectedStatus) throws IOException, InterruptedException {
        HttpResponse<String> r = send("POST", url, body);
        if (r.statusCode() != expectedStatus) {
            throw new IllegalStateException("POST " + url + " -> " + r.statusCode() + " " + r.body());
        }
        return r.body().isBlank() ? json.createObjectNode() : json.readTree(r.body());
    }

    /** Sends a request and returns the raw response, whatever its status. */
    HttpResponse<String> send(String method, String url, Object body) throws IOException, InterruptedException {
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
        return http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json").header("Accept", "application/json")
                .method(method, publisher).build(), HttpResponse.BodyHandlers.ofString());
    }

    JsonNode parse(String body) throws IOException {
        return json.readTree(body);
    }

    // ---------------------------------------------------------------- output

    void arrow(String from, String to, String label) {
        diagram.add(from + " -> " + to + " : " + label);
        line(cyan(String.format("  %-8s --> %-8s", from, to)) + " " + label);
    }

    void note(String text) {
        diagram.add("note over Order : " + text);
        line(yellow("  ! " + text));
    }

    /** Writes the recorded run as a PlantUML sequence diagram and returns its path. */
    Path writeDiagram(String fileName, String title) throws IOException {
        StringBuilder sb = new StringBuilder("@startuml\ntitle ").append(title).append("\nautonumber\n")
                .append("actor Customer\nactor \"Kitchen Staff\" as Staff\nparticipant \"Menu Service\" as Menu\n")
                .append("participant \"Order Service\" as Order\nqueue RabbitMQ\n")
                .append("participant \"Payment Service\" as Payment\nparticipant \"Kitchen Service\" as Kitchen\n");
        diagram.forEach(d -> sb.append(d).append('\n'));
        sb.append("@enduml\n");
        Path dir = Path.of("target");
        if (!Files.isDirectory(dir)) {
            dir = Path.of("demo", "target");
        }
        Files.createDirectories(dir);
        Path file = dir.resolve(fileName).toAbsolutePath();
        Files.writeString(file, sb);
        return file;
    }

    String elapsed() {
        return dim(String.format("  [+%5d ms] ", (System.nanoTime() - start) / 1_000_000));
    }

    static void line(String s) {
        System.out.println(s);
    }

    void heading(String s) {
        System.out.println();
        System.out.println(bold(s));
    }

    void banner(String s) {
        String bar = "=".repeat(Math.min(s.length() + 4, 100));
        System.out.println();
        System.out.println(bold(bar));
        System.out.println(bold("  " + s));
        System.out.println(bold(bar));
    }

    String status(String s) {
        return switch (s) {
            case "READY", "SUCCEEDED" -> green(s);
            case "CANCELLED", "FAILED", "REJECTED", "REFUNDED" -> red(s);
            default -> yellow(s);
        };
    }

    private String ansi(String code, String s) {
        return color ? "\u001B[" + code + "m" + s + "\u001B[0m" : s;
    }

    String bold(String s) {
        return ansi("1", s);
    }

    String dim(String s) {
        return ansi("2", s);
    }

    String green(String s) {
        return ansi("32", s);
    }

    String red(String s) {
        return ansi("31", s);
    }

    String yellow(String s) {
        return ansi("33", s);
    }

    String cyan(String s) {
        return ansi("36", s);
    }
}
