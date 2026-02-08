package com.example.order_service.saga;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.order_service.service.OrderHistoryService;
import com.example.ws.core.dto.commands.ApproveOrderCommand;
import com.example.ws.core.dto.commands.CancelProductReservationCommand;
import com.example.ws.core.dto.commands.ProcessPaymentCommand;
import com.example.ws.core.dto.commands.ProductReservationCancelledEvent;
import com.example.ws.core.dto.commands.RejectOrderCommand;
import com.example.ws.core.dto.commands.ReserveProductCommand;
import com.example.ws.core.events.OrderApprovedEvent;
import com.example.ws.core.events.OrderCreatedEvent;
import com.example.ws.core.events.PaymentFailedEvent;
import com.example.ws.core.events.PaymentProcessedEvent;
import com.example.ws.core.events.ProductReservedEvent;
import com.example.ws.core.types.OrderStatus;

@Component
@KafkaListener(topics = { "${order.events.topic.name}", "${products.events.topic.name}",
		"${payments.events.topic.name}" }, groupId = "${spring.kafka.consumer.group-id}", containerFactory = "kafkaListenerContainerFactory")
public class OrderSaga {

	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	private final KafkaTemplate<String, Object> kafkaTemplate;
	private final String productsCommandTopicName;
	private final OrderHistoryService orderHistoryService;
	private final String paymentsCommandsTopicName;
	private final String orderCommandsTopicName;

	OrderSaga(KafkaTemplate<String, Object> kafkaTemplate,
			@Value("${product.command.events.topic.name}") String productsCommandTopicName,
			OrderHistoryService orderHistoryService,
			@Value("${payments.commands.topic.name}") String paymentsCommandsTopicName,
			@Value("${orders.commands.topic.name}") String orderCommandsTopicName) {
		this.kafkaTemplate = kafkaTemplate;
		this.productsCommandTopicName = productsCommandTopicName;
		this.orderHistoryService = orderHistoryService;
		this.paymentsCommandsTopicName = paymentsCommandsTopicName;
		this.orderCommandsTopicName = orderCommandsTopicName;
	}

	@KafkaHandler
	@Transactional(transactionManager = "transactionManager")
	public void handleEvent(@Payload OrderCreatedEvent createdEvent) {

		ReserveProductCommand command = new ReserveProductCommand(createdEvent.getProductId(),
				createdEvent.getProductQuantity(), createdEvent.getOrderId()

		);

		kafkaTemplate.send(productsCommandTopicName, command);
		orderHistoryService.add(createdEvent.getOrderId(), OrderStatus.CREATED);

	}

	@KafkaHandler
	@Transactional(transactionManager = "kafkaTransactionManager")
	public void handleEvent(@Payload ProductReservedEvent event) {

		ProcessPaymentCommand paymentCommand = new ProcessPaymentCommand(event.getProductId(),
				event.getProductQuantity(), event.getOrderId(), event.getProductPrice());
		kafkaTemplate.send(paymentsCommandsTopicName, paymentCommand);

	}

	@KafkaHandler
	@Transactional(transactionManager = "kafkaTransactionManager")
	public void handleEvent(@Payload PaymentProcessedEvent paymentProcessedEvent) {

		ApproveOrderCommand approveOrderCommand = new ApproveOrderCommand(paymentProcessedEvent.getOrderId());

		logger.info("{}-----------{}", paymentsCommandsTopicName, paymentProcessedEvent);

		kafkaTemplate.send(orderCommandsTopicName, approveOrderCommand);

	}

	@KafkaHandler
	@Transactional(transactionManager = "transactionManager")
	public void handleEvent(@Payload OrderApprovedEvent orderApprovedEvent) {

		orderHistoryService.add(orderApprovedEvent.getOrderId(), OrderStatus.APPROVED);

	}

	@KafkaHandler
	@Transactional(transactionManager = "kafkaTransactionManager")
	public void handleEvent(@Payload PaymentFailedEvent paymentFailedEvent) {

		CancelProductReservationCommand cancelProductReservationCommand = new CancelProductReservationCommand(
				paymentFailedEvent.getProductId(), paymentFailedEvent.getOrderId(),
				paymentFailedEvent.getProductQuantity());
		
		kafkaTemplate.send(productsCommandTopicName,cancelProductReservationCommand);

	}
	
	
	@KafkaHandler
	@Transactional(transactionManager = "transactionManager")
	public void handleEvent(@Payload ProductReservationCancelledEvent productReservationCancelledEvent) {
		RejectOrderCommand rejectOrderCommand = new RejectOrderCommand(productReservationCancelledEvent.getOrderId());
		kafkaTemplate.send(orderCommandsTopicName,rejectOrderCommand);
		orderHistoryService.add(productReservationCancelledEvent.getOrderId(), OrderStatus.REJECTED);
		
	}
}
