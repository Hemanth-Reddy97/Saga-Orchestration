package com.example.product_service.service.handler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.product_service.service.ProductService;
import com.example.ws.core.dto.Product;
import com.example.ws.core.dto.commands.CancelProductReservationCommand;
import com.example.ws.core.dto.commands.ProductReservationCancelledEvent;
import com.example.ws.core.dto.commands.ReserveProductCommand;
import com.example.ws.core.events.ProductReservationFailedEvent;
import com.example.ws.core.events.ProductReservedEvent;

@Component
@KafkaListener(topics = "${product.command.events.topic.name}")
public class ProductCommandHandler {

	private final Logger LOGGER = LoggerFactory.getLogger(this.getClass());

	private final ProductService productService;
	private final KafkaTemplate<String, Object> kafkaTemplate;
	private final String productEventsTopicName;

	public ProductCommandHandler(ProductService productService, KafkaTemplate<String, Object> kafkaTemplate,
			@Value("${products.events.topic.name}") String productEventsTopicName) {
		this.productService = productService;
		this.kafkaTemplate = kafkaTemplate;
		this.productEventsTopicName = productEventsTopicName;
	}

	@KafkaHandler
	@Transactional(transactionManager = "kafkaTransactionManager")
	public void handleCommand(@Payload ReserveProductCommand command) {

		try {
			Product desiredProduct = new Product(command.getProductId(), command.getProductQuantity());
			Product reservedProduct = productService.reserve(desiredProduct, command.getOrderId());
			ProductReservedEvent productReservedEvent = new ProductReservedEvent(command.getOrderId(),
					command.getProductId(), reservedProduct.getPrice(), command.getProductQuantity());
			kafkaTemplate.send(productEventsTopicName, productReservedEvent);
		} catch (Exception e) {
			LOGGER.error(e.getLocalizedMessage(), e);
			ProductReservationFailedEvent productReservationFailedEvent = new ProductReservationFailedEvent(command.getProductId(),command.getOrderId(), command.getProductQuantity());
			kafkaTemplate.send(productEventsTopicName,productReservationFailedEvent);
		}
		
	}
	
	@KafkaHandler
	@Transactional(transactionManager = "kafkaTransactionManager")
	public void handleCommand(@Payload CancelProductReservationCommand cancelProductReservationCommand) {
		
		Product productCancelled =new Product(cancelProductReservationCommand.getProductId(), cancelProductReservationCommand.getProductQuantity());
		productService.cancelReservation(productCancelled, cancelProductReservationCommand.getOrderId());
		
		ProductReservationCancelledEvent productReservationCancelledEvent = new ProductReservationCancelledEvent(cancelProductReservationCommand.getProductId(),cancelProductReservationCommand.getOrderId());
		kafkaTemplate.send(productEventsTopicName,productReservationCancelledEvent);
		
	}
}
