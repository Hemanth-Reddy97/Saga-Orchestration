package com.example.order_service.service.handler;

import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.order_service.service.OrderService;
import com.example.ws.core.dto.commands.ApproveOrderCommand;
import com.example.ws.core.dto.commands.RejectOrderCommand;

@KafkaListener(topics = "${orders.commands.topic.name}")
@Component
public class OrdersCommandsHandler {

	private final OrderService orderService;

	public OrdersCommandsHandler(OrderService orderService) {
		this.orderService = orderService;
	}

	@KafkaHandler
	@Transactional(transactionManager = "transactionManager")
	public void handleCommand(@Payload ApproveOrderCommand approveOrderCommand) {
		orderService.approveOrder(approveOrderCommand.getOrderid());
	}
	
	@KafkaHandler
	@Transactional(transactionManager = "transactionManager")
	public void handleCommand(@Payload RejectOrderCommand rejectOrderCommand) {
		orderService.rejectOrder(rejectOrderCommand.getOrderId());
	}

}
