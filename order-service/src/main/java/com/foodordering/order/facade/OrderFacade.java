package com.foodordering.order.facade;

import com.foodordering.contracts.rest.MenuItemDto;
import com.foodordering.order.api.PlaceOrderRequest;
import com.foodordering.order.command.CancelOrderCommand;
import com.foodordering.order.command.PlaceOrderCommand;
import com.foodordering.order.discount.DiscountSelector;
import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderItem;
import com.foodordering.order.domain.OrderRepository;
import com.foodordering.order.logging.Correlation;
import com.foodordering.order.messaging.EventPublisher;
import com.foodordering.order.validation.InvalidOrderException;
import com.foodordering.order.validation.OrderContext;
import com.foodordering.order.validation.OrderValidator;
import com.foodordering.order.validation.ValidationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Facade: hides the steps of placing an order (validate, price, save, publish)
 * behind one method the controller calls.
 */
@Component
public class OrderFacade {

    private static final Logger log = LoggerFactory.getLogger(OrderFacade.class);

    private final OrderValidator validationChain;
    private final DiscountSelector discountSelector;
    private final OrderRepository repository;
    private final EventPublisher publisher;

    public OrderFacade(OrderValidator validationChain, DiscountSelector discountSelector,
                       OrderRepository repository, EventPublisher publisher) {
        this.validationChain = validationChain;
        this.discountSelector = discountSelector;
        this.repository = repository;
        this.publisher = publisher;
    }

    /**
     * FR-6 to FR-10. Throws InvalidOrderException with the first failing rule's reason;
     * in that case nothing is saved or published.
     */
    public Order placeOrder(PlaceOrderRequest request) {
        if (request == null) {
            throw new InvalidOrderException("Order request is missing");
        }
        OrderContext ctx = new OrderContext(request);
        ValidationResult result = validationChain.validate(ctx);
        if (!result.valid()) {
            log.info("Order rejected: {}", result.reason());
            throw new InvalidOrderException(result.reason());
        }

        Order order = new Order(request.customerId().trim(), request.customerName(),
                request.paymentMethod().trim().toUpperCase(), request.promoCode(),
                orderItems(ctx), ctx.subtotal(), discountSelector.bestDiscount(ctx));
        try (Correlation ignored = Correlation.of(order.getOrderId())) {
            Order saved = new PlaceOrderCommand(order, request.cardToken(), repository, publisher).execute();
            log.info("Order placed: total {} (discount {})", saved.getTotal(), saved.getDiscount());
            return saved;
        }
    }

    /** Copies name and price from the menu at order time, so later menu changes do not alter the order. */
    private static List<OrderItem> orderItems(OrderContext ctx) {
        return ctx.getRequest().items().stream().map(line -> {
            MenuItemDto menuItem = ctx.resolvedItem(line.menuItemId());
            return new OrderItem(menuItem.id(), menuItem.name(), menuItem.price(), line.quantity());
        }).toList();
    }

    /** FR-12: request cancellation of a paid order. */
    public Order cancelOrder(String orderId) {
        try (Correlation ignored = Correlation.of(orderId)) {
            Order order = new CancelOrderCommand(orderId, repository, publisher).execute();
            log.info("Cancellation requested");
            return order;
        }
    }
}
