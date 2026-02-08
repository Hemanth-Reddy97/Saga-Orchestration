package com.example.order_service.service;

import java.util.UUID;

import com.example.ws.core.dto.Order;

public interface OrderService {
    Order placeOrder(Order order);

	void approveOrder(UUID orderid);

	void rejectOrder(UUID orderId);
}
