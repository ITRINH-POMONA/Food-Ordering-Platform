package com.foodordering.order.api;

import com.foodordering.order.domain.InvalidTransitionException;
import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderRepository;
import com.foodordering.order.domain.OrderStatus;
import com.foodordering.order.facade.OrderFacade;
import com.foodordering.order.menu.MenuServiceUnavailableException;
import com.foodordering.order.support.TestOrders;
import com.foodordering.order.validation.InvalidOrderException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    private static final String BODY = """
            {"customerId":"cust-1", "items":[{"menuItemId":"m1", "quantity":2}],
             "paymentMethod":"CARD", "cardToken":"tok_ok"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderFacade facade;

    @MockitoBean
    private OrderRepository repository;

    @Test
    @Tag("FR-10")
    @DisplayName("FR-10: POST /api/orders returns 201 with the order id and status PENDING_PAYMENT")
    void placeOrderReturnsPending() throws Exception {
        Order order = TestOrders.newOrder();
        when(facade.placeOrder(any())).thenReturn(order);

        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(order.getOrderId()))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
    }

    @Test
    @Tag("FR-7")
    @DisplayName("FR-7: an invalid order gets 400 with the reason")
    void invalidOrderIs400() throws Exception {
        when(facade.placeOrder(any())).thenThrow(new InvalidOrderException("An order must contain at least one item"));

        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.reason").value("An order must contain at least one item"));
    }

    @Test
    @Tag("NFR-11")
    @DisplayName("NFR-11: malformed JSON is rejected with 400")
    void malformedJsonIs400() throws Exception {
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.reason").exists());
    }

    @Test
    @DisplayName("Menu Service down: 503, the order is not placed")
    void menuDownIs503() throws Exception {
        when(facade.placeOrder(any())).thenThrow(new MenuServiceUnavailableException("down", null));

        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    @Tag("FR-11")
    @DisplayName("FR-11: GET /api/orders/{id} shows the current status and the status history")
    void getOrderWithHistory() throws Exception {
        Order order = TestOrders.newOrder();
        order.onPaymentSucceeded();
        when(repository.findById(order.getOrderId())).thenReturn(Optional.of(order));

        mockMvc.perform(get("/api/orders/" + order.getOrderId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.history.length()").value(2))
                .andExpect(jsonPath("$.history[0].status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.items[0].name").value("Chicken Handi"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(13.00));
    }

    @Test
    @Tag("FR-11")
    @DisplayName("FR-11: GET /api/orders?customerId= lists that customer's orders")
    void listCustomerOrders() throws Exception {
        when(repository.findByCustomerIdOrderByCreatedAtDesc("cust-1"))
                .thenReturn(List.of(TestOrders.newOrder(), TestOrders.newOrder()));

        mockMvc.perform(get("/api/orders").param("customerId", "cust-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].customerId").value("cust-1"));
    }

    @Test
    @Tag("FR-12")
    @DisplayName("FR-12: POST /api/orders/{id}/cancel on a paid order returns 202 CANCEL_REQUESTED")
    void cancelAccepted() throws Exception {
        Order order = TestOrders.newOrder();
        order.onPaymentSucceeded();
        order.requestCancel();
        when(facade.cancelOrder(order.getOrderId())).thenReturn(order);

        mockMvc.perform(post("/api/orders/" + order.getOrderId() + "/cancel"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("CANCEL_REQUESTED"));
    }

    @Test
    @Tag("FR-13")
    @DisplayName("FR-13: cancelling in a state that does not allow it returns 409")
    void cancelRefusedIs409() throws Exception {
        when(facade.cancelOrder("o1")).thenThrow(new InvalidTransitionException(OrderStatus.READY, "be cancelled"));

        mockMvc.perform(post("/api/orders/o1/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.reason").value("Order in state READY can not be cancelled"));
    }

    @Test
    @DisplayName("Unknown order: 404")
    void unknownOrderIs404() throws Exception {
        when(repository.findById("x")).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/orders/x")).andExpect(status().isNotFound());
    }
}
