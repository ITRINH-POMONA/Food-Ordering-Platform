package com.foodordering.acceptance;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static com.foodordering.acceptance.SystemUnderTest.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

/**
 * AT-1 to AT-10 from the requirements, against the whole system started with
 * docker compose (see docker-compose.test.yml). Each test is tagged with the
 * acceptance id and the requirement ids it checks.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AcceptanceTest {

    private static List<String> chicken;

    @BeforeAll
    static void systemIsUp() {
        requireTestOverlay();
        for (String url : List.of(MENU, ORDER, PAYMENT, KITCHEN)) {
            awaitHealthy(url);
        }
        chicken = chickenMenuIds();
        assertThat(chicken).hasSizeGreaterThanOrEqualTo(3);
    }

    @BeforeEach
    void kitchenHasCapacity() {
        awaitHealthy(KITCHEN);
        finishActiveTickets();
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://localhost:8081", "http://localhost:8082", "http://localhost:8083",
            "http://localhost:8084"})
    @Order(0)
    @Tag("FR-25")
    @Tag("NFR-8")
    @DisplayName("FR-25/NFR-8: after one docker compose up, every service's health endpoint reports UP")
    void healthEndpoints(String baseUrl) {
        json().get(baseUrl + "/actuator/health").then().statusCode(200).body("status", equalTo("UP"));
    }

    @Test
    @Order(1)
    @Tag("AT-1")
    @Tag("FR-1")
    @Tag("FR-3")
    @Tag("FR-4")
    @DisplayName("AT-1 (FR-1, FR-3, FR-4): imported meals appear with prices and can be searched and filtered")
    void at1Menu() {
        json().body(Map.of("category", "Seafood")).post(MENU + "/api/menu/import")
                .then().statusCode(200).body("imported", equalTo(2));

        json().get(MENU + "/api/menu").then().statusCode(200)
                .body("name", hasItem("Chicken Handi"))
                .body("name", hasItem("Cajun spiced fish tacos"))
                .body("price", not(hasItem((Object) null)));
        json().queryParam("name", "handi").get(MENU + "/api/menu").then()
                .body("name", equalTo(List.of("Chicken Handi")))
                .body("[0].price", equalTo(13.0f));
        json().queryParam("category", "Seafood").get(MENU + "/api/menu").then()
                .body("size()", equalTo(2))
                .body("category", everyItemIs("Seafood"));
    }

    @Test
    @Order(2)
    @Tag("AT-2")
    @Tag("FR-10")
    @Tag("FR-11")
    @Tag("FR-19")
    @Tag("FR-20")
    @Tag("FR-23")
    @Tag("NFR-4")
    @DisplayName("AT-2 (FR-10, FR-11, FR-19, FR-20, FR-23): PENDING_PAYMENT -> PAID -> PREPARING -> READY, all in the history")
    void at2HappyPath() {
        String customer = newCustomer();
        String orderId = placeOrder(orderBody(customer, "CARD", "tok_visa", null, List.of(line(chicken.get(0), 2))))
                .then().statusCode(201).body("status", equalTo("PENDING_PAYMENT"))
                .extract().path("orderId");

        awaitStatus(orderId, "PAID");
        String ticketId = awaitTicket(orderId, "QUEUED");
        json().post(KITCHEN + "/api/tickets/" + ticketId + "/start").then().statusCode(200);
        awaitStatus(orderId, "PREPARING");
        json().post(KITCHEN + "/api/tickets/" + ticketId + "/ready").then().statusCode(200);
        awaitStatus(orderId, "READY");

        getOrder(orderId).then().body("history.status",
                equalTo(List.of("PENDING_PAYMENT", "PAID", "PREPARING", "READY")));
        json().queryParam("customerId", customer).get(ORDER + "/api/orders").then()
                .body("orderId", equalTo(List.of(orderId)));
    }

    @Test
    @Order(3)
    @Tag("AT-3")
    @Tag("FR-7")
    @DisplayName("AT-3 (FR-7): an empty order, a quantity of 0 or an unknown item is rejected with a reason, and nothing is saved")
    void at3InvalidOrders() {
        String customer = newCustomer();
        placeOrder(orderBody(customer, "CARD", "tok", null, List.of())).then()
                .statusCode(400).body("reason", containsString("at least one item"));
        placeOrder(orderBody(customer, "CARD", "tok", null, List.of(line(chicken.get(0), 0)))).then()
                .statusCode(400).body("reason", containsString("from 1 to 10"));
        placeOrder(orderBody(customer, "CARD", "tok", null, List.of(line("no-such-item", 1)))).then()
                .statusCode(400).body("reason", containsString("does not exist"));

        json().queryParam("customerId", customer).get(ORDER + "/api/orders").then().body("size()", equalTo(0));
    }

    @Test
    @Order(4)
    @Tag("AT-4")
    @Tag("FR-16")
    @DisplayName("AT-4 (FR-16): a tok_fail card payment ends CANCELLED with PAYMENT_FAILED and never reaches the kitchen")
    void at4PaymentFailure() {
        String orderId = placeValidOrder("CARD", "tok_fail", List.of(line(chicken.get(0), 1)));

        awaitStatus(orderId, "CANCELLED");
        getOrder(orderId).then().body("cancellationReason", equalTo("PAYMENT_FAILED"));
        payment(orderId).then().statusCode(200).body("status", equalTo("FAILED"));
        assertThat(anyTicketFor(orderId)).isFalse();
    }

    @Test
    @Order(5)
    @Tag("AT-5")
    @Tag("FR-17")
    @Tag("FR-21")
    @DisplayName("AT-5 (FR-17, FR-21): a kitchen rejection ends CANCELLED and the payment is refunded")
    void at5KitchenRejection() {
        String orderId = placeValidOrder("WALLET", null, List.of(line(chicken.get(1), 1)));
        awaitStatus(orderId, "PAID");
        String ticketId = awaitTicket(orderId, "QUEUED");

        json().body(Map.of("reason", "Out of chicken")).post(KITCHEN + "/api/tickets/" + ticketId + "/reject")
                .then().statusCode(200);

        awaitStatus(orderId, "CANCELLED");
        await().atMost(EVENTUALLY)
                .until(() -> Boolean.TRUE.equals(getOrder(orderId).then().extract().path("refunded")));
        getOrder(orderId).then().body("cancellationReason", equalTo("KITCHEN_REJECTED"));
        payment(orderId).then().body("status", equalTo("REFUNDED"));
    }

    @Test
    @Order(6)
    @Tag("AT-6")
    @Tag("FR-12")
    @Tag("FR-22")
    @DisplayName("AT-6 (FR-12, FR-22): cancelling before preparation is refunded; after preparation starts it is refused")
    void at6Cancellation() {
        String early = placeValidOrder("CASH_ON_PICKUP", null, List.of(line(chicken.get(0), 1)));
        awaitStatus(early, "PAID");
        awaitTicket(early, "QUEUED");
        json().post(ORDER + "/api/orders/" + early + "/cancel").then().statusCode(202)
                .body("status", equalTo("CANCEL_REQUESTED"));
        awaitStatus(early, "CANCELLED");
        await().atMost(EVENTUALLY).until(() -> Boolean.TRUE.equals(getOrder(early).then().extract().path("refunded")));

        String late = placeValidOrder("CASH_ON_PICKUP", null, List.of(line(chicken.get(0), 1)));
        awaitStatus(late, "PAID");
        String ticketId = awaitTicket(late, "QUEUED");
        json().post(KITCHEN + "/api/tickets/" + ticketId + "/start").then().statusCode(200);
        awaitStatus(late, "PREPARING");
        json().post(ORDER + "/api/orders/" + late + "/cancel").then().statusCode(409);
        json().post(KITCHEN + "/api/tickets/" + ticketId + "/ready").then().statusCode(200);
        awaitStatus(late, "READY");
    }

    @Test
    @Order(7)
    @Tag("AT-7")
    @Tag("FR-8")
    @DisplayName("AT-7 (FR-8): WELCOME10 takes 10% off, five or more items 5% off, and they do not stack")
    void at7Discounts() {
        String item = chicken.get(0);
        double unit = price(item);

        double promo = placeOrder(orderBody(newCustomer(), "CASH_ON_PICKUP", null, "WELCOME10", List.of(line(item, 1))))
                .then().statusCode(201).extract().jsonPath().getDouble("discount");
        double bulk = placeOrder(orderBody(newCustomer(), "CASH_ON_PICKUP", null, null, List.of(line(item, 5))))
                .then().statusCode(201).extract().jsonPath().getDouble("discount");
        double both = placeOrder(orderBody(newCustomer(), "CASH_ON_PICKUP", null, "WELCOME10", List.of(line(item, 5))))
                .then().statusCode(201).extract().jsonPath().getDouble("discount");

        assertThat(promo).isEqualTo(round(unit * 0.10));
        assertThat(bulk).isEqualTo(round(unit * 5 * 0.05));
        assertThat(both).isEqualTo(round(unit * 5 * 0.10));
    }

    @Test
    @Order(8)
    @Tag("AT-8")
    @Tag("NFR-3")
    @DisplayName("AT-8 (NFR-3): with the Kitchen Service stopped, orders are accepted and paid, and the ticket appears after restart")
    void at8Resilience() {
        compose("stop", "kitchen-service");
        try {
            String orderId = placeValidOrder("CARD", "tok_visa", List.of(line(chicken.get(0), 1)));
            awaitStatus(orderId, "PAID");
            await().atMost(EVENTUALLY).until(() -> queueDepth("kitchen-service.queue") >= 1);

            compose("start", "kitchen-service");
            awaitHealthy(KITCHEN);
            awaitTicket(orderId, "QUEUED");
        } finally {
            compose("start", "kitchen-service");
            awaitHealthy(KITCHEN);
        }
    }

    @Test
    @Order(9)
    @Tag("AT-9")
    @Tag("FR-18")
    @Tag("NFR-5")
    @DisplayName("AT-9 (FR-18, NFR-5): the same order.placed sent twice results in one payment")
    void at9DuplicateDelivery() {
        String orderId = placeValidOrder("CARD", "tok_visa", List.of(line(chicken.get(0), 1)));
        awaitStatus(orderId, "PAID");
        String firstPayment = payment(orderId).then().statusCode(200).extract().path("paymentId");
        double total = getOrder(orderId).then().extract().jsonPath().getDouble("total");

        String duplicate = String.format(java.util.Locale.ROOT,
                "{\"orderId\":\"%s\",\"customerId\":\"x\",\"amount\":%.2f,\"paymentMethod\":\"CARD\","
                        + "\"cardToken\":\"tok_visa\",\"occurredAt\":\"2026-01-01T00:00:00Z\"}", orderId, total);
        publish("order.placed", orderId, duplicate);

        await().pollDelay(Duration.ofSeconds(3)).atMost(EVENTUALLY)
                .until(() -> queueDepth("payment-service.queue") == 0);
        payment(orderId).then().body("paymentId", equalTo(firstPayment)).body("status", equalTo("SUCCEEDED"));
        List<String> history = getOrder(orderId).then().extract().jsonPath().getList("history.status");
        assertThat(history).containsOnlyOnce("PAID");
    }

    @Test
    @Order(10)
    @Tag("AT-10")
    @Tag("FR-5")
    @DisplayName("AT-10 (FR-5): with TheMealDB unreachable, the stored menu is still served and an import returns a clear error")
    void at10ExternalOutage() {
        compose("stop", "mealdb-stub");
        try {
            json().body(Map.of("query", "beef")).post(MENU + "/api/menu/import").then()
                    .statusCode(503).body("reason", containsString("unavailable"));
            json().get(MENU + "/api/menu").then().statusCode(200).body("name", hasItem("Chicken Handi"));
        } finally {
            compose("start", "mealdb-stub");
        }
    }

    @Test
    @Order(11)
    @Tag("NFR-6")
    @DisplayName("NFR-6: the order id appears as the correlation id in the log lines of every service that handled it")
    void correlationIdInLogs() {
        String orderId = placeValidOrder("CARD", "tok_visa", List.of(line(chicken.get(0), 1)));
        awaitStatus(orderId, "PAID");
        awaitTicket(orderId, "QUEUED");

        for (String service : List.of("order-service", "payment-service", "kitchen-service")) {
            await().atMost(Duration.ofSeconds(10)).until(() ->
                    composeOutput("logs", "--no-color", service).contains("orderId=" + orderId));
        }
    }

    @Test
    @Order(12)
    @Tag("NFR-10")
    @DisplayName("NFR-10: placing an order returns within 500 ms")
    void placingIsFast() {
        placeValidOrder("CASH_ON_PICKUP", null, List.of(line(chicken.get(0), 1))); // warm up
        long start = System.nanoTime();
        String orderId = placeValidOrder("CASH_ON_PICKUP", null, List.of(line(chicken.get(0), 1)));
        long millis = (System.nanoTime() - start) / 1_000_000;

        assertThat(orderId).isNotNull();
        assertThat(millis).isLessThan(500);
    }

    @Test
    @Order(13)
    @Tag("FR-26")
    @DisplayName("FR-26: a message that can not be processed ends in the food.dead-letter queue")
    void deadLetterQueue() {
        int before = queueDepth("food.dead-letter");
        // An event for an order that does not exist can never be applied.
        publish("payment.succeeded", "no-such-order",
                "{\"orderId\":\"no-such-order\",\"paymentId\":\"p\",\"amount\":1.00,"
                        + "\"occurredAt\":\"2026-01-01T00:00:00Z\"}");

        await().atMost(EVENTUALLY).until(() -> queueDepth("food.dead-letter") > before);
        rabbit().get(RABBIT_MGMT + "/api/queues/%2F/food.dead-letter").then().body("messages", notNullValue());
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }

    private static org.hamcrest.Matcher<Iterable<? extends String>> everyItemIs(String value) {
        return org.hamcrest.Matchers.everyItem(equalTo(value));
    }
}
