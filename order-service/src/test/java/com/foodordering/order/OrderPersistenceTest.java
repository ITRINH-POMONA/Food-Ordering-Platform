package com.foodordering.order;

import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderRepository;
import com.foodordering.order.domain.OrderStatus;
import com.foodordering.order.support.TestOrders;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** The Order mapping round-trips through JPA (H2, no PostgreSQL needed). */
@DataJpaTest
@ActiveProfiles("test")
class OrderPersistenceTest {

    @Autowired
    private OrderRepository repository;

    @Autowired
    private TestEntityManager em;

    @Test
    @Tag("FR-9")
    @Tag("FR-11")
    @DisplayName("FR-9/FR-11: items (with price snapshot), status and history are stored and read back")
    void roundTrip() {
        Order order = TestOrders.newOrder();
        order.onPaymentSucceeded();
        repository.save(order);
        em.flush();
        em.clear();

        Order loaded = repository.findById(order.getOrderId()).orElseThrow();
        assertThat(loaded.status()).isEqualTo(OrderStatus.PAID);
        assertThat(loaded.getItems()).singleElement().satisfies(i -> {
            assertThat(i.getName()).isEqualTo("Chicken Handi");
            assertThat(i.getUnitPrice()).isEqualByComparingTo("13.00");
        });
        assertThat(loaded.getHistory()).hasSize(2);
        assertThat(repository.findByCustomerIdOrderByCreatedAtDesc("cust-1")).hasSize(1);
    }
}
