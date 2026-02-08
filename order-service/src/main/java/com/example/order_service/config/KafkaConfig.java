package com.example.order_service.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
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

import com.example.ws.core.errors.NonRetryableException;
import com.example.ws.core.errors.RetryableException;

import jakarta.persistence.EntityManagerFactory;

@Configuration
@EnableKafka
public class KafkaConfig {

	@Autowired
	Environment environment;

	@Value("${order.events.topic.name}")
	private String orderEventsTopicName;

	@Value("${product.command.events.topic.name}")
	private String productCommandEventTopicName;

	@Value("${payments.commands.topic.name}")
	private String paymentsCommandsTopicName;

	@Value("${orders.commands.topic.name}")
	private String ordersCommandsTopicName;

	@Value("${spring.kafka.bootstrap-servers}")
	private String BOOT_STRAP_SERVERS;

	private final static int TOPIC_REPLICATION_FACTOR = 3;
	private static final int TOPIC_PARTITION = 3;

	private static final String DLQ_SUFFIX = ".DLT";

	@Bean
	ProducerFactory<String, Object> producerFactory() {

		Map<String, Object> props = new HashMap<>();

		props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOT_STRAP_SERVERS);

		props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);

		props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class);

		props.put(ProducerConfig.ACKS_CONFIG, "all");

		props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);

		props.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);

		props.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 30000);

		props.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 120000);

		props.put(ProducerConfig.LINGER_MS_CONFIG, 0);

		props.put(ProducerConfig.RETRIES_CONFIG, 10);

		props.put(ProducerConfig.RETRIES_CONFIG, Integer.MAX_VALUE);

		props.put(ProducerConfig.RETRY_BACKOFF_MS_CONFIG, 1000);

//		props.put(JacksonJsonSerializer.ADD_TYPE_INFO_HEADERS, true);

		DefaultKafkaProducerFactory<String, Object> factory = new DefaultKafkaProducerFactory<>(props);

		factory.setTransactionIdPrefix("order-service-tx-");

		return factory;
	}

	@Bean
	KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> producerFactory) {

		KafkaTemplate<String, Object> template = new KafkaTemplate<>(producerFactory);

		template.setTransactionIdPrefix("order-service-tx-");

		return template;
	}

	@Bean
	ConsumerFactory<String, Object> consumerFactory() {

		Map<String, Object> config = new HashMap<>();

		config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOT_STRAP_SERVERS);

		config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

		config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);

		config.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JacksonJsonDeserializer.class);

		config.put(ConsumerConfig.GROUP_ID_CONFIG, environment.getProperty("spring.kafka.consumer.group-id"));

		config.put(JacksonJsonDeserializer.TRUSTED_PACKAGES,
				environment.getProperty("spring.kafka.consumer.properties.spring.json.trusted.packages"));

		config.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

		config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

		// Required for Kafka transactions
		config.put(ConsumerConfig.ISOLATION_LEVEL_CONFIG, "read_committed");

		return new DefaultKafkaConsumerFactory<>(config);
	}

	@Bean("kafkaListenerContainerFactory")
	ConcurrentKafkaListenerContainerFactory<String, Object> kafkaListenerContainerFactory(
			ConsumerFactory<String, Object> consumerFactory, KafkaTemplate<String, Object> kafkaTemplate) {

		ConcurrentKafkaListenerContainerFactory<String, Object> factory = new ConcurrentKafkaListenerContainerFactory<>();

		factory.setConsumerFactory(consumerFactory);

		factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
		

//		factory.setConcurrency(3);

		DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
				(record, ex) -> new TopicPartition(record.topic() + DLQ_SUFFIX, record.partition()));

		DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(5000L, 3));
		errorHandler.setRetryListeners((record, ex, deliveryAttempt) -> {
			System.err.println("FAILED record topic=" + record.topic() + " partition=" + record.partition() + " offset="
					+ record.offset() + " attempt=" + deliveryAttempt + " ex=" + ex.getClass() + " msg="
					+ ex.getMessage());
			ex.printStackTrace();
		});

		errorHandler.addNotRetryableExceptions(NonRetryableException.class);

		errorHandler.addRetryableExceptions(RetryableException.class);

		factory.setCommonErrorHandler(errorHandler);

		return factory;
	}

	@Bean(name = "kafkaTransactionManager")
	KafkaTransactionManager<String, Object> kafkaTransactionManager(ProducerFactory<String, Object> producerFactory) {
		return new KafkaTransactionManager<>(producerFactory);
	}

	@Bean(name = "transactionManager")
	PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
		return new JpaTransactionManager(entityManagerFactory);
	}

//	@Bean(name = "chainedTransactionManager")
//	PlatformTransactionManager chainedTransactionManager(
//	        KafkaTransactionManager<String, Object> kafkaTransactionManager,
//	        JpaTransactionManager jpaTransactionManager) {
//
//	    return new ChainedKafkaTransactionManager<>(kafkaTransactionManager, jpaTransactionManager);
//	}

	@Bean
	NewTopic createOrderEventsTopic() {

		return TopicBuilder.name(orderEventsTopicName).partitions(TOPIC_PARTITION).replicas(TOPIC_REPLICATION_FACTOR)
				.build();
	}

	@Bean
	NewTopic createProductsCommandsTopicName() {

		return TopicBuilder.name(productCommandEventTopicName).partitions(TOPIC_PARTITION)
				.replicas(TOPIC_REPLICATION_FACTOR).build();
	}

	@Bean
	NewTopic createOrderEventsDLT() {

		return TopicBuilder.name(orderEventsTopicName + DLQ_SUFFIX).partitions(TOPIC_PARTITION)
				.replicas(TOPIC_REPLICATION_FACTOR).build();
	}

	@Bean
	NewTopic createProductsCommandsDLT() {

		return TopicBuilder.name(productCommandEventTopicName + DLQ_SUFFIX).partitions(TOPIC_PARTITION)
				.replicas(TOPIC_REPLICATION_FACTOR).build();
	}

	@Bean
	NewTopic createPaymentsCommandsTopic() {
		return TopicBuilder.name(paymentsCommandsTopicName).partitions(TOPIC_PARTITION)
				.replicas(TOPIC_REPLICATION_FACTOR).build();
	}

	@Bean
	NewTopic createOrdersCommandsTopic() {
		return TopicBuilder.name(ordersCommandsTopicName).partitions(TOPIC_PARTITION).replicas(TOPIC_REPLICATION_FACTOR)
				.build();
	}

	@Bean
	NewTopic createOrdersCommandsTopicDLT() {
		return TopicBuilder.name(ordersCommandsTopicName + DLQ_SUFFIX).partitions(TOPIC_PARTITION)
				.replicas(TOPIC_REPLICATION_FACTOR).build();
	}

	@Bean
	NewTopic createProductsEventsDLT(@Value("${products.events.topic.name}") String productsEventsTopic) {
		return TopicBuilder.name(productsEventsTopic + DLQ_SUFFIX).partitions(TOPIC_PARTITION)
				.replicas(TOPIC_REPLICATION_FACTOR).build();
	}

	@Bean
	NewTopic createPaymentsEventsDLT(@Value("${payments.events.topic.name}") String paymentsEventsTopic) {
		return TopicBuilder.name(paymentsEventsTopic + DLQ_SUFFIX).partitions(TOPIC_PARTITION)
				.replicas(TOPIC_REPLICATION_FACTOR).build();
	}

}
