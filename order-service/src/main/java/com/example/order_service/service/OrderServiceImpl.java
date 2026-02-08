package com.example.order_service.service;

import java.rmi.AccessException;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import com.example.order_service.dao.jpa.entity.OrderEntity;
import com.example.order_service.dao.jpa.repository.OrderRepository;
import com.example.ws.core.dto.Order;
import com.example.ws.core.events.OrderApprovedEvent;
import com.example.ws.core.events.OrderCreatedEvent;
import com.example.ws.core.types.OrderStatus;


@Service
public class OrderServiceImpl implements OrderService {
	private final OrderRepository orderRepository;
	private final KafkaTemplate<String, Object> kafkaTemplate;
	private final String orderEventsTopicName;
	

	public OrderServiceImpl(OrderRepository orderRepository, KafkaTemplate<String, Object> kafkaTemplate,@Value("${order.events.topic.name}") String orderEventsTopicName) {
		this.orderRepository = orderRepository;
		this.kafkaTemplate = kafkaTemplate;
		this.orderEventsTopicName=orderEventsTopicName;
	}

	@Override
	@Transactional(transactionManager = "transactionManager",rollbackFor = AccessException.class)
	public Order placeOrder(Order order) {
		OrderEntity entity = new OrderEntity();
		entity.setCustomerId(order.getCustomerId());
		entity.setProductId(order.getProductId());
		entity.setProductQuantity(order.getProductQuantity());
		entity.setStatus(OrderStatus.CREATED);
		orderRepository.save(entity);

		OrderCreatedEvent placedOrder = new OrderCreatedEvent(entity.getId(), entity.getCustomerId(),
				entity.getProductId(), entity.getProductQuantity());
		
		
		try {
			kafkaTemplate.send(orderEventsTopicName,placedOrder);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			System.out.println("------- EXCEPTION ------ "+e.getMessage() );
			throw new RuntimeException("Failed to publish OrderCreatedEvent", e);
		}

		return new Order(entity.getId(), entity.getCustomerId(), entity.getProductId(), entity.getProductQuantity(),
				entity.getStatus());
	}

	@Override
	public void approveOrder(UUID orderid) {
		OrderEntity orderEntity =orderRepository.findById(orderid).orElse(null);
		Assert.notNull(orderEntity, " No  "+orderid+" in database table");
		orderEntity.setStatus(OrderStatus.APPROVED);
		orderRepository.save(orderEntity);
		OrderApprovedEvent approvedEvent=new OrderApprovedEvent(orderid);
		kafkaTemplate.send(orderEventsTopicName,approvedEvent);
		
	}

	@Override
	public void rejectOrder(UUID orderId) {
		OrderEntity orderEntity = orderRepository.findById(orderId).orElse(null);
		Assert.notNull(orderEntity, "no order found with id "+orderId);
		orderEntity.setStatus(OrderStatus.REJECTED);
		orderRepository.save(orderEntity);
		
		
	}

}
