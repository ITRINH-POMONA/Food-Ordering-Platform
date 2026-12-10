package com.foodordering.order.api;

import com.foodordering.order.domain.OrderNotFoundException;
import com.foodordering.order.domain.OrderRepository;
import com.foodordering.order.facade.OrderFacade;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderFacade facade;
    private final OrderRepository repository;

    public OrderController(OrderFacade facade, OrderRepository repository) {
        this.facade = facade;
        this.repository = repository;
    }

    @PostMapping
    @Operation(summary = "Place an order; returns at once with status PENDING_PAYMENT (FR-6, FR-10)")
    public ResponseEntity<OrderResponse> placeOrder(@RequestBody PlaceOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderResponse.from(facade.placeOrder(request)));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get an order with its status history (FR-11)")
    @Transactional(readOnly = true)
    public OrderResponse getOrder(@PathVariable String orderId) {
        return repository.findById(orderId).map(OrderResponse::from)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    @GetMapping
    @Operation(summary = "List a customer's orders, newest first (FR-11)")
    @Transactional(readOnly = true)
    public List<OrderResponse> listOrders(@RequestParam String customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream().map(OrderResponse::from).toList();
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Request cancellation of a paid order (FR-12); 409 if not allowed now")
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable String orderId) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(OrderResponse.from(facade.cancelOrder(orderId)));
    }
}
