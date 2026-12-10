package com.foodordering.acceptance;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;

/**
 * Talks to the running system through its public REST APIs and the RabbitMQ
 * management API. Addresses can be overridden with system properties.
 */
final class SystemUnderTest {

    static final String MENU = prop("menu.url", "http://localhost:8081");
    static final String ORDER = prop("order.url", "http://localhost:8082");
    static final String PAYMENT = prop("payment.url", "http://localhost:8083");
    static final String KITCHEN = prop("kitchen.url", "http://localhost:8084");
    static final String RABBIT_MGMT = prop("rabbit.url", "http://localhost:15672");

    /** Repository root, where the compose files and .env live. */
    static final Path ROOT = Path.of(prop("project.root", "..")).toAbsolutePath().normalize();

    /**
     * The compose command. Detected automatically ("docker compose", else "podman compose",
     * else "podman-compose"); override with -Dcompose.command="...".
     */
    static final String COMPOSE = prop("compose.command", detectCompose());

    static final Duration EVENTUALLY = Duration.ofSeconds(30);

    private static final Map<String, String> ENV = readEnvFile();

    private SystemUnderTest() {
    }

    private static String prop(String key, String fallback) {
        return System.getProperty(key, fallback);
    }

    static RequestSpecification json() {
        return RestAssured.given().contentType(ContentType.JSON).accept(ContentType.JSON);
    }

    static String newCustomer() {
        return "cust-" + UUID.randomUUID();
    }

    // ---------- menu ----------

    /** Makes sure the recorded chicken meals are on the menu and returns their ids. */
    static List<String> chickenMenuIds() {
        json().body(Map.of("query", "chicken")).post(MENU + "/api/menu/import").then().statusCode(200);
        return json().queryParam("category", "Chicken").get(MENU + "/api/menu")
                .then().statusCode(200).extract().jsonPath().getList("id", String.class);
    }

    static double price(String menuItemId) {
        return json().get(MENU + "/api/menu/" + menuItemId).then().statusCode(200)
                .extract().jsonPath().getDouble("price");
    }

    // ---------- orders ----------

    static Map<String, Object> line(String menuItemId, int quantity) {
        return Map.of("menuItemId", menuItemId, "quantity", quantity);
    }

    static Map<String, Object> orderBody(String customerId, String method, String token, String promo,
                                         List<Map<String, Object>> lines) {
        Map<String, Object> body = new HashMap<>();
        body.put("customerId", customerId);
        body.put("customerName", "Acceptance Test");
        body.put("items", lines);
        body.put("paymentMethod", method);
        body.put("cardToken", token);
        body.put("promoCode", promo);
        return body;
    }

    static Response placeOrder(Map<String, Object> body) {
        return json().body(body).post(ORDER + "/api/orders");
    }

    /** Places a valid order and returns its id. */
    static String placeValidOrder(String method, String token, List<Map<String, Object>> lines) {
        return placeOrder(orderBody(newCustomer(), method, token, null, lines))
                .then().statusCode(201).extract().path("orderId");
    }

    static Response getOrder(String orderId) {
        return json().get(ORDER + "/api/orders/" + orderId);
    }

    static String status(String orderId) {
        return getOrder(orderId).then().statusCode(200).extract().path("status");
    }

    static void awaitStatus(String orderId, String expected) {
        await().atMost(EVENTUALLY).pollInterval(Duration.ofMillis(300))
                .until(() -> expected.equals(status(orderId)));
    }

    // ---------- kitchen ----------

    /** Finds the ticket for an order among tickets with the given status, waiting for it to appear. */
    static String awaitTicket(String orderId, String ticketStatus) {
        String[] id = new String[1];
        await().atMost(EVENTUALLY).pollInterval(Duration.ofMillis(300)).until(() -> {
            List<Map<String, Object>> tickets = json().queryParam("status", ticketStatus)
                    .get(KITCHEN + "/api/tickets").then().statusCode(200).extract().jsonPath().getList("$");
            return tickets.stream().filter(t -> orderId.equals(t.get("orderId"))).findFirst()
                    .map(t -> id[0] = (String) t.get("ticketId")).isPresent();
        });
        return id[0];
    }

    /**
     * Finishes every active ticket, so tickets left by earlier tests never push the
     * kitchen to its limit of active tickets (FR-21) and reject a later test's order.
     */
    static void finishActiveTickets() {
        List<Map<String, Object>> active = json().get(KITCHEN + "/api/tickets").then().statusCode(200)
                .extract().jsonPath().getList("$");
        for (Map<String, Object> t : active) {
            String id = (String) t.get("ticketId");
            if ("QUEUED".equals(t.get("status"))) {
                json().post(KITCHEN + "/api/tickets/" + id + "/start");
            }
            json().post(KITCHEN + "/api/tickets/" + id + "/ready");
        }
    }

    static boolean anyTicketFor(String orderId) {
        for (String s : List.of("QUEUED", "PREPARING", "READY", "REJECTED", "CANCELLED")) {
            List<Map<String, Object>> tickets = json().queryParam("status", s).get(KITCHEN + "/api/tickets")
                    .then().extract().jsonPath().getList("$");
            if (tickets.stream().anyMatch(t -> orderId.equals(t.get("orderId")))) {
                return true;
            }
        }
        return false;
    }

    // ---------- payment ----------

    static Response payment(String orderId) {
        return json().get(PAYMENT + "/api/payments/order/" + orderId);
    }

    // ---------- RabbitMQ management API ----------

    static RequestSpecification rabbit() {
        // The vhost "/" must stay encoded as %2F, so REST Assured must not encode it again.
        return json().urlEncodingEnabled(false)
                .auth().preemptive().basic(env("RABBITMQ_USER"), env("RABBITMQ_PASSWORD"));
    }

    static int queueDepth(String queue) {
        Integer depth = rabbit().get(RABBIT_MGMT + "/api/queues/%2F/" + queue).then().statusCode(200)
                .extract().path("messages");
        return depth == null ? 0 : depth;
    }

    /** Publishes a raw JSON message to food.events, as a service would. */
    static void publish(String routingKey, String orderId, String jsonPayload) {
        Map<String, Object> props = Map.of("correlation_id", orderId, "content_type", "application/json",
                "delivery_mode", 2);
        rabbit().body(Map.of("properties", props, "routing_key", routingKey, "payload", jsonPayload,
                        "payload_encoding", "string"))
                .post(RABBIT_MGMT + "/api/exchanges/%2F/food.events/publish")
                .then().statusCode(200);
    }

    // ---------- docker compose ----------

    /**
     * The acceptance tests need the TheMealDB stub from docker-compose.test.yml: AT-1 counts the
     * recorded meals and AT-10 stops the stub. Against the real TheMealDB they fail in confusing
     * ways, so check this first and say how to start the right setup.
     */
    static void requireTestOverlay() {
        String url = composeOutput("exec", "-T", "menu-service", "printenv", "MEALDB_BASE_URL").trim();
        if (!url.contains("mealdb-stub")) {
            throw new IllegalStateException("""

                    The system is not running with the test overlay, so the Menu Service is using the real
                    TheMealDB (MEALDB_BASE_URL=%s). The acceptance tests need the recorded stub.
                    Start the test setup from the project folder, then run the tests again:

                        ./acceptance-stack.sh up

                    (or: ./compose.sh -f docker-compose.yml -f docker-compose.test.yml down -v
                         ./compose.sh -f docker-compose.yml -f docker-compose.test.yml up -d --build)
                    """.formatted(url.isEmpty() ? "not set" : url));
        }
        // A run stopped in the middle of AT-10 can leave the stub stopped.
        compose("start", "mealdb-stub");
    }


    static void compose(String... args) {
        List<String> cmd = new ArrayList<>(List.of(COMPOSE.split(" ")));
        cmd.addAll(List.of("-f", "docker-compose.yml", "-f", "docker-compose.test.yml"));
        cmd.addAll(List.of(args));
        try {
            Process p = new ProcessBuilder(cmd).directory(ROOT.toFile()).inheritIO().start();
            if (!p.waitFor(180, TimeUnit.SECONDS) || p.exitValue() != 0) {
                throw new IllegalStateException("Command failed: " + cmd);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    static String composeOutput(String... args) {
        List<String> cmd = new ArrayList<>(List.of(COMPOSE.split(" ")));
        cmd.addAll(List.of("-f", "docker-compose.yml", "-f", "docker-compose.test.yml"));
        cmd.addAll(List.of(args));
        try {
            Process p = new ProcessBuilder(cmd).directory(ROOT.toFile()).redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes());
            p.waitFor(60, TimeUnit.SECONDS);
            return out;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static String detectCompose() {
        for (String candidate : List.of("docker compose", "podman compose", "podman-compose", "docker-compose")) {
            List<String> cmd = new ArrayList<>(List.of(candidate.split(" ")));
            cmd.add("version");
            try {
                Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
                p.getInputStream().readAllBytes();
                if (p.waitFor(20, TimeUnit.SECONDS) && p.exitValue() == 0) {
                    return candidate;
                }
            } catch (IOException e) {
                // not installed; try the next one
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return "docker compose";
    }

    static void awaitHealthy(String baseUrl) {
        await().atMost(Duration.ofSeconds(120)).pollInterval(Duration.ofSeconds(1)).ignoreExceptions()
                .until(() -> "UP".equals(json().get(baseUrl + "/actuator/health").then().extract().path("status")));
    }

    static String env(String key) {
        String v = System.getenv(key);
        return v != null ? v : ENV.getOrDefault(key, "guest");
    }

    private static Map<String, String> readEnvFile() {
        Map<String, String> map = new HashMap<>();
        Path env = Path.of(System.getProperty("project.root", "..")).resolve(".env");
        if (Files.exists(env)) {
            try {
                for (String line : Files.readAllLines(env)) {
                    int eq = line.indexOf('=');
                    if (!line.startsWith("#") && eq > 0) {
                        map.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        return map;
    }
}
