package com.example.payment_service.service.handler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.payment_service.service.PaymentService;
import com.example.ws.core.dto.Payment;
import com.example.ws.core.dto.commands.ProcessPaymentCommand;
import com.example.ws.core.events.PaymentFailedEvent;
import com.example.ws.core.events.PaymentProcessedEvent;
import com.example.ws.core.exceptions.CreditCardProcessorUnavailableException;

@Component
@KafkaListener(topics = "${payments.commands.topic.name}")
public class PaymentsCommandsHandler {

	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	private final PaymentService paymentService;
	
	private final KafkaTemplate<String, Object> kafkaTemplate ;
	
	private final String paymentsEventsTopicName;

	public PaymentsCommandsHandler(PaymentService paymentService,@Value("${payments.events.topic.name}") String paymentsEventsTopicName,KafkaTemplate<String, Object> kafkaTemplate) {
		this.paymentService = paymentService;
		this.kafkaTemplate=kafkaTemplate;
		this.paymentsEventsTopicName=paymentsEventsTopicName;
	}

	@KafkaHandler
	@Transactional(transactionManager = "kafkaTransactionManager")
	public void handleCommand(@Payload ProcessPaymentCommand processPaymentCommand) {

		try {
			Payment payment = new Payment(processPaymentCommand.getOrderId(), processPaymentCommand.getProductId(),
					processPaymentCommand.getProductprice(), processPaymentCommand.getProductQuantity());

			Payment processedPayment = paymentService.process(payment);
			PaymentProcessedEvent paymentProcessedEvent = new PaymentProcessedEvent(processedPayment.getOrderId(),processedPayment.getId());
			kafkaTemplate.send(paymentsEventsTopicName,paymentProcessedEvent);
		} catch (CreditCardProcessorUnavailableException e) {
			
			logger.info(e.getLocalizedMessage(),e);
			PaymentFailedEvent paymentFailedEvent = new PaymentFailedEvent(processPaymentCommand.getOrderId(),processPaymentCommand.getProductId(),processPaymentCommand.getProductQuantity());
			kafkaTemplate.send(paymentsEventsTopicName,paymentFailedEvent);
		}
	}

}
