 package com.example.order_service.service;

import java.sql.Timestamp;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.order_service.dao.jpa.entity.OrderHistoryEntity;
import com.example.order_service.dao.jpa.repository.OrderHistoryRepository;
import com.example.order_service.dto.OrderHistory;
import com.example.ws.core.types.OrderStatus;

@Service
public class OrderHistoryServiceImpl implements OrderHistoryService {
    private final OrderHistoryRepository orderHistoryRepository;

    public OrderHistoryServiceImpl(OrderHistoryRepository orderHistoryRepository) {
        this.orderHistoryRepository = orderHistoryRepository;
    }

    @Override
    @Transactional(transactionManager = "transactionManager")
    public void add(UUID orderId, OrderStatus orderStatus) {
        try {
        	OrderHistoryEntity entity = new OrderHistoryEntity();
            entity.setOrderId(orderId);
            entity.setStatus(orderStatus);
            entity.setCreatedAt(new Timestamp(new Date().getTime()));
            orderHistoryRepository.save(entity);
		} catch (Exception e) {
			System.out.println(e.getMessage());
			
		}
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "transactionManager")
    public List<OrderHistory> findByOrderId(UUID orderId) {
        var entities = orderHistoryRepository.findByOrderId(orderId);
        System.out.println(entities.toString());
        return entities.stream().map(entity -> {
            OrderHistory orderHistory = new OrderHistory();
            BeanUtils.copyProperties(entity, orderHistory);
            return orderHistory;
        }).toList();
    }
}
