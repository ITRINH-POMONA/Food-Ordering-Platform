package com.foodordering.order.facade;

import com.foodordering.contracts.events.OrderPlacedEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.contracts.rest.MenuItemDto;
import com.foodordering.order.api.PlaceOrderRequest;
import com.foodordering.order.discount.BulkOrderDiscount;
import com.foodordering.order.discount.DiscountSelector;
import com.foodordering.order.discount.NoDiscount;
import com.foodordering.order.discount.PromoCodeDiscount;
import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderRepository;
import com.foodordering.order.domain.OrderStatus;
import com.foodordering.order.menu.MenuClient;
import com.foodordering.order.messaging.EventPublisher;
import com.foodordering.order.support.InMemoryOrders;
import com.foodordering.order.support.RecordingPublisher;
import com.foodordering.order.validation.AvailabilityValidator;
import com.foodordering.order.validation.CustomerDetailsValidator;
import com.foodordering.order.validation.InvalidOrderException;
import com.foodordering.order.validation.ItemsValidator;
import com.foodordering.order.validation.OrderContext;
import com.foodordering.order.validation.OrderLimitValidator;
import com.foodordering.order.validation.OrderValidator;
import com.foodordering.order.validation.PaymentMethodValidator;
import com.foodordering.order.validation.ValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.foodordering.order.support.TestOrders.line;
import static com.foodordering.order.support.TestOrders.menuItem;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderFacadeTest {

    private final Map<String, MenuItemDto> menu = new HashMap<>();
    private final MenuClient menuClient = id -> Optional.ofNullable(menu.get(id));
    private OrderRepository repository;
    private RecordingPublisher publisher;
    private OrderFacade facade;

    @BeforeEach
    void setUp() {
        menu.put("m1", menuItem("m1", "Chicken Handi", "13.00", true));
        menu.put("m2", menuItem("m2", "Fish Pie", "10.00", true));
        repository = InMemoryOrders.create();
        publisher = new RecordingPublisher();
        facade = new OrderFacade(chain(menuClient), selector(), repository, publisher);
    }

    private static OrderValidator chain(MenuClient menuClient) {
        OrderValidator head = new CustomerDetailsValidator();
        head.setNext(new PaymentMethodValidator()).setNext(new ItemsValidator())
                .setNext(new AvailabilityValidator(menuClient)).setNext(new OrderLimitValidator());
        return head;
    }

    private static DiscountSelector selector() {
        return new DiscountSelector(List.of(new NoDiscount(), new PromoCodeDiscount(), new BulkOrderDiscount()));
    }

    private static PlaceOrderRequest request(String promo, PlaceOrderRequest.Line... lines) {
        return new PlaceOrderRequest("cust-1", "Ada", List.of(lines), "card", "tok_ok", promo);
    }

    @Test
    @Tag("FR-6")
    @Tag("FR-10")
    @DisplayName("FR-6/FR-10: a valid order with items, quantities and a payment method is saved as PENDING_PAYMENT")
    void placesOrder() {
        Order order = facade.placeOrder(request(null, line("m1", 2), line("m2", 1)));

        assertThat(order.status()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(order.getItems()).hasSize(2);
        assertThat(order.getPaymentMethod()).isEqualTo("CARD");
        assertThat(order.getSubtotal()).isEqualByComparingTo("36.00");
        assertThat(order.getTotal()).isEqualByComparingTo("36.00");
        assertThat(repository.findById(order.getOrderId())).isPresent();
    }

    @Test
    @Tag("FR-10")
    @Tag("FR-14")
    @DisplayName("FR-10/FR-14: placing an order publishes order.placed with the total, method and card token")
    void publishesOrderPlaced() {
        Order order = facade.placeOrder(request("WELCOME10", line("m1", 1)));

        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.ORDER_PLACED);
        RecordingPublisher.Published p = publisher.published.get(0);
        assertThat(p.orderId()).isEqualTo(order.getOrderId());
        OrderPlacedEvent event = (OrderPlacedEvent) p.event();
        assertThat(event.amount()).isEqualByComparingTo("11.70");
        assertThat(event.paymentMethod()).isEqualTo("CARD");
        assertThat(event.cardToken()).isEqualTo("tok_ok");
    }

    @Test
    @Tag("FR-8")
    @DisplayName("FR-8: the order total has the best discount applied")
    void discountApplied() {
        Order order = facade.placeOrder(request(null, line("m2", 5)));

        assertThat(order.getSubtotal()).isEqualByComparingTo("50.00");
        assertThat(order.getDiscount()).isEqualByComparingTo("2.50");
        assertThat(order.getTotal()).isEqualByComparingTo("47.50");
    }

    @Test
    @Tag("FR-9")
    @DisplayName("FR-9: a later menu price change does not alter an existing order")
    void priceSnapshot() {
        Order order = facade.placeOrder(request(null, line("m1", 1)));
        menu.put("m1", menuItem("m1", "Chicken Handi Deluxe", "99.00", true));

        Order stored = repository.findById(order.getOrderId()).orElseThrow();
        assertThat(stored.getItems().get(0).getName()).isEqualTo("Chicken Handi");
        assertThat(stored.getItems().get(0).getUnitPrice()).isEqualByComparingTo("13.00");
        assertThat(stored.getTotal()).isEqualByComparingTo("13.00");
    }

    @Test
    @Tag("FR-7")
    @DisplayName("FR-7: an invalid order is rejected with the reason and nothing is saved or published")
    void invalidOrderSavesNothing() {
        assertThatThrownBy(() -> facade.placeOrder(request(null, line("unknown", 1))))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("Menu item unknown does not exist");

        assertThat(publisher.published).isEmpty();
        org.mockito.Mockito.verify(repository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    @DisplayName("Facade: validates, prices, saves and publishes, in that order")
    void stepsRunInOrder() {
        OrderValidator validator = mock(OrderValidator.class);
        DiscountSelector discounts = mock(DiscountSelector.class);
        OrderRepository repo = mock(OrderRepository.class);
        EventPublisher pub = mock(EventPublisher.class);
        when(validator.validate(any())).thenAnswer(inv -> {
            OrderContext ctx = inv.getArgument(0);
            ctx.addResolvedItem(menuItem("m1", "Chicken Handi", "13.00", true));
            return ValidationResult.ok();
        });
        when(discounts.bestDiscount(any())).thenReturn(BigDecimal.ZERO);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        new OrderFacade(validator, discounts, repo, pub).placeOrder(request(null, line("m1", 1)));

        InOrder inOrder = inOrder(validator, discounts, repo, pub);
        inOrder.verify(validator).validate(any());
        inOrder.verify(discounts).bestDiscount(any());
        inOrder.verify(repo).save(any());
        inOrder.verify(pub).publish(eq(RoutingKeys.ORDER_PLACED), anyString(), any());
    }

    @Test
    @Tag("NFR-10")
    @DisplayName("NFR-10: placing an order (excluding external calls) returns well within 500 ms")
    void placingIsFast() {
        facade.placeOrder(request(null, line("m1", 1))); // warm up
        assertTimeoutPreemptively(Duration.ofMillis(500), () -> {
            for (int i = 0; i < 20; i++) {
                facade.placeOrder(request(null, line("m1", 1), line("m2", 2)));
            }
        });
    }
}
