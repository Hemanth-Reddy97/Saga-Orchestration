package com.example.product_service.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;

import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;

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

	// bootstrap servers
	@Value("${spring.kafka.bootstrap-servers}")
	private String bootstrapServers;

	// topics
	@Value("${product.command.events.topic.name}")
	private String productCommandsTopic;

	@Value("${products.events.topic.name}")
	private String productsEventsTopic;

	@Value("${spring.kafka.consumer.group-id}")
	private String groupId;

	private static final String DLQ_SUFFIX = ".DLT";

	@Bean
	ProducerFactory<String, Object> producerFactory() {

		Map<String, Object> config = new HashMap<>();

		config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);

		config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);

		config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class);

		config.put(ProducerConfig.ACKS_CONFIG, "all");

		config.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);

		config.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 120000);

		config.put(ProducerConfig.LINGER_MS_CONFIG, 0);

		config.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 30000);

		config.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);

		config.put(JacksonJsonSerializer.ADD_TYPE_INFO_HEADERS, true);

		DefaultKafkaProducerFactory<String, Object> factory = new DefaultKafkaProducerFactory<>(config);

		factory.setTransactionIdPrefix("product-service-tx-");

		return factory;
	}

	@Bean
	KafkaTemplate<String, Object> kafkaTemplate() {

		KafkaTemplate<String, Object> template = new KafkaTemplate<>(producerFactory());

		template.setTransactionIdPrefix("product-service-tx-");

		return template;
	}


	@Bean
	ConsumerFactory<String, Object> consumerFactory() {

		Map<String, Object> config = new HashMap<>();

		config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);

		config.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);

		config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

		config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JacksonJsonDeserializer.class);

		config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

		config.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

		config.put(ConsumerConfig.ISOLATION_LEVEL_CONFIG, "read_committed");

		config.put(JacksonJsonDeserializer.TRUSTED_PACKAGES, "com.example.ws.core.*");

		config.put(JacksonJsonDeserializer.USE_TYPE_INFO_HEADERS, true);


		return new DefaultKafkaConsumerFactory<>(config);
	}

	@Bean
	DefaultErrorHandler errorHandler(KafkaTemplate<String, Object> template) {

		DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
				(record, ex) -> new TopicPartition(record.topic() + DLQ_SUFFIX, record.partition()));

		FixedBackOff backOff = new FixedBackOff(2000L, // retry interval
				3 // retry count
		);

		return new DefaultErrorHandler(recoverer, backOff);
	}

	@Bean(name = "kafkaListenerContainerFactory")
	ConcurrentKafkaListenerContainerFactory<String, Object> kafkaListenerContainerFactory(
			DefaultErrorHandler errorHandler) {

		ConcurrentKafkaListenerContainerFactory<String, Object> factory = new ConcurrentKafkaListenerContainerFactory<>();

		factory.setConsumerFactory(consumerFactory());

		factory.setCommonErrorHandler(errorHandler);

		factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);

		factory.setConcurrency(3);

		return factory;
	}

	@Bean
	NewTopic productCommandsTopic() {

		return TopicBuilder.name(productCommandsTopic).partitions(3).replicas(1).build();
	}

	@Bean
	NewTopic productsEventsTopic() {

		return TopicBuilder.name(productsEventsTopic).partitions(3).replicas(1).build();
	}

	@Bean
	NewTopic productCommandsDLT() {

		return TopicBuilder.name(productCommandsTopic + DLQ_SUFFIX).partitions(3).replicas(1).build();
	}

	@Bean
	NewTopic productsEventsDLT() {

		return TopicBuilder.name(productsEventsTopic + DLQ_SUFFIX).partitions(3).replicas(1).build();
	}
	
	@Bean(name = "kafkaTransactionManager")
	KafkaTransactionManager<String, Object> kafkaTransactionManager() {
		return new KafkaTransactionManager<>(producerFactory());
	}

	@Bean(name = "transactionManager")
	PlatformTransactionManager transactionManager(EntityManagerFactory emf) {
		return new JpaTransactionManager(emf);
	}
}
