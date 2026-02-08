package com.example.payment_service.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.kafka.transaction.KafkaTransactionManager;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.util.backoff.FixedBackOff;

import jakarta.persistence.EntityManagerFactory;

@Configuration
@EnableKafka
public class KafkaConfig {
	
	private final Logger logger=LoggerFactory.getLogger(this.getClass());

	@Value("${spring.kafka.bootstrap-servers}")
	private String bootstrapServers;

	@Value("${payments.commands.topic.name}")
	private String paymentsCommandsTopic;

	@Value("${payments.events.topic.name}")
	private String paymentsEventsTopic;

	private static final int PARTITIONS = 3;
	private static final int REPLICATION = 3;
	private static final String DLT_SUFFIX = ".DLT";

	@Bean
	ProducerFactory<String, Object> producerFactory() {

		Map<String, Object> props = new HashMap<>();

		props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);

		props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);

		props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class);

		props.put(ProducerConfig.ACKS_CONFIG, "all");

		props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);

		props.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);

		props.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 120000);

		props.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 30000);

		props.put(ProducerConfig.LINGER_MS_CONFIG, 0);

		props.put(ProducerConfig.RETRIES_CONFIG, Integer.MAX_VALUE);

		DefaultKafkaProducerFactory<String, Object> factory = new DefaultKafkaProducerFactory<>(props);

		factory.setTransactionIdPrefix("payment-service-tx-");

		return factory;
	}

	@Bean
	KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> producerFactory) {

		KafkaTemplate<String, Object> template = new KafkaTemplate<>(producerFactory);

		template.setTransactionIdPrefix("payment-service-tx-");

		return template;
	}

	@Bean
	ConsumerFactory<String, Object> consumerFactory() {

		Map<String, Object> props = new HashMap<>();

		props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);

		props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

		props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);

		props.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JacksonJsonDeserializer.class);

		props.put(JacksonJsonDeserializer.TRUSTED_PACKAGES, "com.example.ws.core.*");

		props.put(ConsumerConfig.GROUP_ID_CONFIG, "payments-ms");

		props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

		props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

		// REQUIRED when using transactions
		props.put(ConsumerConfig.ISOLATION_LEVEL_CONFIG, "read_committed");

		return new DefaultKafkaConsumerFactory<>(props);
	}

	@Bean
	ConcurrentKafkaListenerContainerFactory<String, Object> kafkaListenerContainerFactory(
			ConsumerFactory<String, Object> consumerFactory, KafkaTemplate<String, Object> kafkaTemplate) {

		ConcurrentKafkaListenerContainerFactory<String, Object> factory = new ConcurrentKafkaListenerContainerFactory<>();

		factory.setConsumerFactory(consumerFactory);

		factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);

		DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
				(record, ex) -> new TopicPartition(record.topic() + DLT_SUFFIX, record.partition()));

		DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(5000, 3));
		errorHandler.addNotRetryableExceptions(IllegalArgumentException.class, NullPointerException.class);
		errorHandler.setRetryListeners((record, ex, deliveryAttempt) -> {
		    logger.warn("Retry attempt {} for topic={} partition={} offset={} error={}",
		        deliveryAttempt, record.topic(), record.partition(), record.offset(), ex.toString());
		});

		factory.setCommonErrorHandler(errorHandler);

		return factory;
	}

	@Bean
	KafkaTransactionManager<String, Object> kafkaTransactionManager(ProducerFactory<String, Object> producerFactory) {

		return new KafkaTransactionManager<>(producerFactory);
	}

	@Bean(name = "transactionManager")
	PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
		return new JpaTransactionManager(entityManagerFactory);
	}

	@Bean
	NewTopic paymentsCommandsTopic() {
		return TopicBuilder.name(paymentsCommandsTopic).partitions(PARTITIONS).replicas(REPLICATION).build();
	}

	@Bean
	NewTopic paymentsEventsTopic() {
		return TopicBuilder.name(paymentsEventsTopic).partitions(PARTITIONS).replicas(REPLICATION).build();
	}

	@Bean
	NewTopic paymentsCommandsDLT() {
		return TopicBuilder.name(paymentsCommandsTopic + DLT_SUFFIX).partitions(PARTITIONS).replicas(REPLICATION)
				.build();
	}

	@Bean
	NewTopic paymentsEventsDLT() {
		return TopicBuilder.name(paymentsEventsTopic + DLT_SUFFIX).partitions(PARTITIONS).replicas(REPLICATION).build();
	}

}
