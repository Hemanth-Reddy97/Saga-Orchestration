package com.example.order_service.service;

import com.example.order_service.dto.OrderHistory;
import com.example.ws.core.types.OrderStatus;

import java.util.List;
import java.util.UUID;

public interface OrderHistoryService {
    void add(UUID orderId, OrderStatus orderStatus);

    List<OrderHistory> findByOrderId(UUID orderId);
}
