package com.foodordering.order.command;

import com.foodordering.order.domain.Order;

/** Command pattern: one customer action on an order. */
public interface OrderCommand {

    Order execute();
}
