package com.gym.workload.messaging;

import jakarta.jms.ConnectionFactory;
import org.apache.activemq.RedeliveryPolicy;
import org.springframework.boot.activemq.autoconfigure.ActiveMQConnectionFactoryCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jms.autoconfigure.DefaultJmsListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.support.converter.JacksonJsonMessageConverter;
import org.springframework.jms.support.converter.MessageConverter;
import org.springframework.jms.support.converter.MessageType;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

@Configuration
@EnableConfigurationProperties(MessagingProperties.class)
public class MessagingConfig {

    @Bean
    public MessageConverter jmsMessageConverter(JsonMapper jsonMapper) {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter(jsonMapper);
        converter.setTargetType(MessageType.TEXT);
        converter.setTypeIdPropertyName(MessageProperties.TYPE);
        converter.setTypeIdMappings(Map.of(MessageProperties.WORKLOAD_TYPE, TrainerWorkloadMessage.class));
        return converter;
    }

    @Bean
    public ActiveMQConnectionFactoryCustomizer consumerPolicyCustomizer(MessagingProperties properties) {
        return factory -> {
            RedeliveryPolicy redeliveryPolicy = factory.getRedeliveryPolicy();
            redeliveryPolicy.setMaximumRedeliveries(properties.maxRetries());
            redeliveryPolicy.setInitialRedeliveryDelay(properties.retryDelay().toMillis());
            redeliveryPolicy.setRedeliveryDelay(properties.retryDelay().toMillis());
            factory.getPrefetchPolicy().setQueuePrefetch(properties.prefetch());
        };
    }

    @Bean
    public DefaultJmsListenerContainerFactory jmsListenerContainerFactory(
            DefaultJmsListenerContainerFactoryConfigurer configurer, ConnectionFactory connectionFactory,
            MessagingErrorHandler errorHandler) {
        DefaultJmsListenerContainerFactory factory = new DefaultJmsListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setErrorHandler(errorHandler);
        return factory;
    }
}
