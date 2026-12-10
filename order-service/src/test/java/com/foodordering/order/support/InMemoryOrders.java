package com.foodordering.order.support;

import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

/** A Mockito OrderRepository backed by a map, so tests need no database (NFR-9). */
public final class InMemoryOrders {

    private InMemoryOrders() {
    }

    public static OrderRepository create() {
        Map<String, Order> store = new HashMap<>();
        OrderRepository repo = mock(OrderRepository.class);
        lenient().when(repo.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            store.put(o.getOrderId(), o);
            return o;
        });
        lenient().when(repo.findById(anyString()))
                .thenAnswer(inv -> Optional.ofNullable(store.get(inv.getArgument(0))));
        return repo;
    }
}
