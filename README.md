# Food Ordering Platform

An event-driven food ordering system: customers browse a menu, place a pickup order, and follow it through payment and preparation. It is built as four Spring Boot services that coordinate through RabbitMQ events (a choreographed saga) and each own a PostgreSQL database.

| Service | Port | Owns | Swagger UI |
|---|---|---|---|
| Menu | 8081 | menu items, price rule | http://localhost:8081/swagger-ui.html |
| Order | 8082 | orders, item snapshots, status history | http://localhost:8082/swagger-ui.html |
| Payment | 8083 | payments and refunds | http://localhost:8083/swagger-ui.html |
| Kitchen | 8084 | tickets, unavailable items | http://localhost:8084/swagger-ui.html |

RabbitMQ management page: http://localhost:15672 (user and password from `.env`).

## Run it

Requirements: **Docker** with Compose v2, **or Podman** with a compose provider. You need Java 21 and Maven 3.9 only to run the tests and demos outside containers.

```bash
./compose.sh up --build       # NFR-8: one command starts everything
```

`compose.sh` uses `docker compose` if Docker is installed, and otherwise `podman compose` (or `podman-compose`). It passes all arguments through unchanged, and on first use it creates `.env` from `.env.example`, which is where the passwords live (NFR-11). You can also call `docker compose` or `podman compose` directly. In the rest of this README, `docker compose ...` works the same as `./compose.sh ...`.

Every service exposes `GET /actuator/health` (FR-25).

### On Podman (Fedora Atomic, Bazzite, Silverblue)

These systems ship Podman instead of Docker. The compose files work with Podman as they are: images use full `docker.io/...` names, and bind mounts carry the SELinux `z` label. Podman still needs a compose provider. If `./compose.sh` reports "No compose tool found", install one once:

```bash
brew install docker-compose      # Homebrew comes with Bazzite and other Universal Blue images
```

Without Homebrew, put the single Docker Compose binary in your home folder instead:

```bash
mkdir -p ~/.local/bin
curl -fL -o ~/.local/bin/docker-compose \
  https://github.com/docker/compose/releases/latest/download/docker-compose-linux-$(uname -m)
chmod +x ~/.local/bin/docker-compose
```

Then run `./compose.sh up --build`. If an earlier run failed with `.erlang.cookie: eacces`, run `./compose.sh down -v` once first to remove the old RabbitMQ volume. RabbitMQ now keeps its data in memory and takes its Erlang cookie from `RABBITMQ_ERLANG_COOKIE` in `.env`, which `compose.sh` adds for you if it is missing. The script turns on Podman's API socket (`systemctl --user enable --now podman.socket`) and points Docker Compose at it, so the containers run under rootless Podman.

The acceptance tests also find Podman on their own when AT-8 and AT-10 stop and start containers. To force a tool, pass `-Dcompose.command="podman compose"`.

### A quick demo through the APIs

```bash
# 1. Kitchen staff import meals from TheMealDB (FR-1)
curl -X POST localhost:8081/api/menu/import -H 'Content-Type: application/json' -d '{"query":"chicken"}'
curl 'localhost:8081/api/menu?category=Chicken'                  # copy an item id

# 2. A customer places an order (FR-6). It returns at once as PENDING_PAYMENT (FR-10).
curl -X POST localhost:8082/api/orders -H 'Content-Type: application/json' -d '{
  "customerId":"ada", "items":[{"menuItemId":"<id>","quantity":2}],
  "paymentMethod":"CARD", "cardToken":"tok_visa", "promoCode":"WELCOME10"}'

# 3. Payment happens through events, so the order becomes PAID a moment later.
curl localhost:8082/api/orders/<orderId>

# 4. Kitchen staff work the ticket (FR-20)
curl 'localhost:8084/api/tickets?status=QUEUED'
curl -X POST localhost:8084/api/tickets/<ticketId>/start
curl -X POST localhost:8084/api/tickets/<ticketId>/ready

# 5. The order is READY, with every step in its history (FR-11)
curl localhost:8082/api/orders/<orderId>
```

Use `"cardToken":"tok_fail"` to see a payment failure (FR-16). Use `WALLET` with a total over $100 to see a wallet decline. Use `POST /api/orders/{id}/cancel` on a PAID order to see a cancellation and refund (FR-12).

## See the saga in action

`demo/` holds a small console program, `HappyPathDemo`, that walks one order through the whole saga against the running system. It uses only the public REST APIs and prints each step as it happens:
- it imports the menu, places an order with WELCOME10, and waits for payment
- it finds the kitchen ticket, starts it and marks it ready
- it shows every event hop (`Order --> RabbitMQ order.placed`, and so on), the time each status change took, and the final status history

At the end it writes the run as a PlantUML sequence diagram to `demo/target/happy-path-run.puml`. The PlantUML plugin in IntelliJ, or any PlantUML viewer, draws it.

Start the system first, then run either of these:
- **IntelliJ:** "Demo > Demo - happy path". "Demo - happy path (step by step)" waits for Enter before each kitchen action, so you can watch the order in Swagger UI or messages move on the RabbitMQ management page (http://localhost:15672) in between.
- **Terminal:** `mvn -q -pl demo -am install -DskipTests` once, then `mvn -q -pl demo exec:java` (add `-Dexec.args=--step` for step-by-step).

Sample output:

```
2. A customer places an order (FR-6, FR-7, FR-8, FR-10)
2 x Chicken Alfredo Primavera, paid by CARD, promo code WELCOME10
Subtotal $26.00, discount $2.60, total $23.40
Answered in 48 ms with status PENDING_PAYMENT  (NFR-10: under 500 ms; the rest happens through events)
  Customer --> Order    POST /api/orders -> 201 PENDING_PAYMENT
  Order    --> RabbitMQ order.placed

3. Payment runs asynchronously (FR-14)
  RabbitMQ --> Payment  order.placed
  Payment  --> RabbitMQ payment.succeeded
  RabbitMQ --> Order    payment.succeeded -> PAID
  [+  388 ms] Order is now PAID
...
Status history:
  +     0 ms  PENDING_PAYMENT     Order placed
  +   291 ms  PAID                Payment succeeded
  +  1785 ms  PREPARING           Kitchen started preparing
  +  3031 ms  READY               Ready for pickup
```

### Paths that do not end READY

`FailurePathsDemo` runs the same kind of walkthrough for six scenarios. Each one writes its own diagram to `demo/target/<scenario>-run.puml`:

| Scenario | What happens | Ends as |
|---|---|---|
| `payment-declined` | Card paid with test token `tok_fail` (A-4, FR-16) | CANCELLED, PAYMENT_FAILED. The kitchen never sees it. |
| `wallet-limit` | Wallet payment over $100 (A-4, FR-16) | CANCELLED, PAYMENT_FAILED |
| `kitchen-rejects` | Staff reject a queued ticket (FR-21, FR-17) | CANCELLED, KITCHEN_REJECTED, refunded |
| `item-unavailable` | The kitchen has marked the dish unavailable, so it rejects the paid order on arrival (FR-21) | CANCELLED, KITCHEN_REJECTED, refunded |
| `customer-cancels` | The customer cancels a paid order before the kitchen starts (FR-12, FR-22) | CANCELLED, CUSTOMER_CANCELLED, refunded |
| `invalid-order` | Empty order, quantity 0 or 11, unknown item, over $200 (FR-7) | 400 with a reason; no order is created |

- **IntelliJ:** "Demo > Demo - failure paths (all)", or "Demo - failure: <scenario>" for one scenario.
- **Terminal:** `mvn -q -pl demo exec:java -Dexec.mainClass=com.foodordering.demo.FailurePathsDemo`. Add `-Dexec.args=kitchen-rejects` for one scenario, or `"--step kitchen-rejects"` to pause before each staff or customer action.

The run ends with a summary:

```
  payment-declined   CANCELLED, PAYMENT_FAILED, no kitchen ticket
  wallet-limit       CANCELLED, PAYMENT_FAILED (wallet limit), no kitchen ticket
  kitchen-rejects    CANCELLED, KITCHEN_REJECTED, refunded
  item-unavailable   CANCELLED, KITCHEN_REJECTED (item unavailable), refunded
  customer-cancels   CANCELLED, CUSTOMER_CANCELLED, refunded
  invalid-order      refused with 400 and a reason, no order created
```

## Open and run it in IntelliJ IDEA

Community and Ultimate editions both work.

1. **Open:** use File > Open and pick the root `pom.xml`, then choose "Open as Project". IntelliJ imports the parent and all seven modules (`contracts`, the four services, `acceptance-tests` and `demo`). If it asks, trust the project and let Maven finish importing.
2. **JDK:** set File > Project Structure > Project > SDK to a Java 21 JDK. If you have none, IntelliJ can download one from the same menu (for example Eclipse Temurin 21). Leave the language level at "SDK default".
3. **Start the infrastructure** (PostgreSQL and RabbitMQ) in Docker, from a terminal in the project folder:
   ```bash
   ./compose.sh up -d postgres rabbitmq      # Docker or Podman
   ```
4. **Run the services:** shared run configurations in `.run/` show up automatically in the run menu at the top right.

   | Run configuration | What it does |
   |---|---|
   | Services > Menu / Order / Payment / Kitchen Service | Starts one service on the host (ports 8081 to 8084) against the Docker infrastructure. The configuration already sets the environment variables. |
   | Services > All Services | Starts all four at once |
   | Tests > JUnit - <service> tests | All JUnit 5 tests of one service, in the IDE test runner |
   | Tests > JUnit - Order Service tests by requirement tag | Tests tagged with one ID (FR-7 by default). Edit the configuration to change the tag or module. |
   | Tests > Maven - all unit tests | `mvn clean verify` across every service (228 tests) |
   | Tests > Maven - tests for one requirement | `mvn verify -Dgroups=FR-7` across all services. Edit `FR-7` to pick another ID. |
   | Demo > Demo - happy path | Runs the happy path demo (see "See the saga in action") |
   | Demo > Demo - failure paths (all) / failure: <scenario> | Runs the non-happy paths, all or one at a time |
   | Tests > Start system for acceptance tests | Runs `./acceptance-stack.sh up`: a fresh start of the system with the TheMealDB stub |
   | Tests > Maven - acceptance tests | AT-1 to AT-10. Run "Start system for acceptance tests" first (see Acceptance tests below). |

   You can also click the green arrow next to any test class or method to run it directly.

The run configurations use the example credentials from `.env.example` (`food` / `change-me`). If you change them in `.env`, change them in the run configurations too (Run > Edit Configurations > Environment variables).

The code follows IntelliJ's default Java style: 4-space indents, a 120-column margin, and imports ordered as other, then `java.*`, then static. An `.editorconfig` file pins these settings, so Code > Reformat Code leaves the files unchanged.

## Repository layout

```
contracts/          event records, routing keys, MenuItemDto (the only shared code, NFR-1)
menu-service/       Adapter (TheMealDB), price rule, menu API
order-service/      Facade, Command, Chain of Responsibility, Strategy, State
payment-service/    Factory Method (payment creators and processors), idempotent payments
kitchen-service/    Command (ticket actions), ticket limit, cancellation handling
acceptance-tests/   AT-1 to AT-10 against the running system (REST Assured)
demo/               HappyPathDemo and FailurePathsDemo: walk orders through the saga step by step
docker/             Postgres init script, recorded TheMealDB responses for the test stub
docker-compose.yml        the system (NFR-8)
docker-compose.test.yml   overlay that swaps TheMealDB for a WireMock stub
TRACEABILITY.md     every requirement ID and the tests that check it
REFACTORING.md      what the refactor changed and why
.run/               shared IntelliJ IDEA run configurations
.editorconfig       code style (matches IntelliJ defaults)
```

Each service builds on its own with `mvn -pl <service> -am package`, and its Dockerfile compiles only that service and the contracts (NFR-1). `.dockerignore` keeps `target/` folders and `.env` out of the image build.

## Tests

All tests use JUnit 5. A test that checks a system requirement carries the requirement's ID twice: as a JUnit tag (`@Tag("FR-7")`) and at the start of its display name (`"FR-7: ..."`). **[TRACEABILITY.md](TRACEABILITY.md) lists every FR, NFR and AT ID with the tests that cover it. All 47 IDs are covered.**

### Unit and requirement tests (228 tests)

```bash
mvn verify                       # all four services
mvn verify -Dgroups=FR-7         # only the tests for one requirement
mvn verify -Dgroups='NFR-5|FR-18'
```

These tests need no broker, database or internet (NFR-9):
- The database is in-memory H2, used by `@DataJpaTest` and the context tests.
- Events go to a recording test double instead of RabbitMQ.
- TheMealDB is replaced by recorded JSON responses served by WireMock.

They cover method correctness for every pattern in the design (State, Chain of Responsibility, Strategy, Adapter, Factory Method, Command, Facade) and idempotency. They also cover system requirements that can be checked inside one service, for example:
- the full order lifecycle table (FR-13, 60 transition cases)
- duplicate deliveries (NFR-5, FR-18)
- durable queues and dead-lettering (NFR-3, FR-26)
- the exact routing keys from the topology diagram (FR-24)
- no cross-service imports or databases (NFR-1, NFR-2)
- credentials only from environment variables (NFR-11)

### Acceptance tests (17 tests, AT-1 to AT-10 plus FR-25, FR-26, NFR-6, NFR-8, NFR-10)

These tests run against the whole system and use only the public REST APIs, the RabbitMQ management API and `docker compose`:

They need the system started **with the test overlay** (`docker-compose.test.yml`), which swaps the real TheMealDB for a stub with recorded meals. A plain `./compose.sh up` is not enough: AT-1 would import the real TheMealDB's meals and AT-10 would have no stub to stop. If the overlay is missing, the tests stop at once and say how to start it.

```bash
./acceptance-stack.sh up                      # fresh start of the test setup (Docker or Podman), waits until all services are UP
mvn -pl acceptance-tests -Pacceptance verify  # or in IntelliJ: Tests > Maven - acceptance tests
./acceptance-stack.sh down                    # stop it and remove its data
```

In IntelliJ, run **Tests > Start system for acceptance tests** first, then **Tests > Maven - acceptance tests**. `./acceptance-stack.sh up` removes this stack's containers and data before it starts, so menu items from an earlier run against the real TheMealDB can't affect the tests. `./acceptance-stack.sh test` does both steps when Maven is on your PATH.

The test overlay serves TheMealDB from recorded responses, so no internet is needed. AT-8 stops and restarts the Kitchen Service, and AT-10 stops the TheMealDB stub, so run these tests on a machine where they may control Docker.

## Design decisions and deviations from the first proposal

These are choices the diagrams left open, or small changes made so a requirement holds exactly:

1. **Payment methods are names, not an enum.** The class diagram shows a `PaymentMethod` enum. Adding an enum constant means editing an existing class, which FR-15 and NFR-7 forbid. So each `PaymentCreator` reports its own method name, and `PaymentCreatorRegistry` collects every creator bean. A new method is one creator class plus one processor class. `PaymentMethods` holds the built-in names as constants.
2. **New rules are picked up automatically.** Validators are linked into the chain in `@Order` order, and every `DiscountStrategy` bean is used. Adding a rule is therefore one new class (NFR-7).
3. **The Kitchen keeps its own unavailable-items list** (`PUT/DELETE /api/kitchen/unavailable-items/{menuItemId}`). FR-21 needs the kitchen to reject unavailable items, and FR-24 allows synchronous calls only from Order to Menu. So the kitchen decides from its own data (NFR-2).
4. **Menu availability can be toggled** with `PATCH /api/menu/{id}/availability`, because FR-7 checks availability and something has to set it.
5. **The $200 limit (FR-7) is checked on the subtotal.** Validation runs before discounts in the place-order sequence.
6. **"Five or more items" (FR-8) counts quantities**, so 2 x A + 3 x B qualifies.
7. **A card payment with no token is declined**, alongside `tok_fail` (A-4).
8. **Cancelling an order still in PENDING_PAYMENT returns 409.** This follows the cancel-order sequence diagram, since FR-12 covers paid orders only.
9. **All kitchen events share one shape** (`KitchenEvent`). The routing key says what happened. `ticketStatus` carries PREPARING or READY for `kitchen.cancel_refused`.
10. **Rejected tickets are stored**, as REJECTED. That way a duplicate `order.paid` or a later cancel request for the same order is recognised and ignored.
11. **Listeners read the raw message and dispatch on the routing key.** Each listener has a small table from routing key to event type and handler, and a test checks that the table matches the queue's bindings. Only the publishing template uses the JSON converter, so no class name from a message header is ever trusted.
12. **Saving and publishing are two steps.** This matches the note in `Sequence_PlaceOrder.puml`. A transactional outbox is the natural next step if you need them to be atomic.
13. **Unknown or unprocessable messages** are retried 3 times (1s, 2s), then go to `food.dead-letter` (FR-26). An event that the order's state does not allow, such as a duplicate or a late event, is logged and acknowledged instead (NFR-5).

Not built (MVP scope): the optional `AutoModeScheduler` from the Kitchen class diagram.

14. **Some small classes repeat in the Order, Payment and Kitchen services** (`Correlation`, `EventPublisher`, `RabbitEventPublisher`, `RabbitConfig`). NFR-1 allows no shared code beyond the event and REST contracts, so each service keeps its own copy instead of using a shared library. See `REFACTORING.md`.

## Verification notes

- The unit build (`mvn verify`, 228 tests) and the acceptance suite (17 tests) both pass. The acceptance suite ran against the system in Docker Compose with the test overlay.
- The recorded TheMealDB responses (`menu-service/src/test/resources/mealdb`) were written by hand in TheMealDB's v1 JSON format, because TheMealDB was not reachable from the build environment. To record real ones, save `https://www.themealdb.com/api/json/v1/1/search.php?s=chicken` over `search-chicken.json`.
- The multi-stage Dockerfiles have been test-built. The acceptance run itself used jars built on the host, because containers in the build environment could not reach Maven Central.
- The project uses Spring Boot 3.5.16. Open-source support for 3.5 ended in mid-2026, and moving to 4.x is a small change if needed.
