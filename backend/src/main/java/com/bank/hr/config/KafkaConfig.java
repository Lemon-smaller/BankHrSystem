package com.bank.hr.config;

import com.bank.hr.dto.HrKafkaEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
public class KafkaConfig {
    public static final String ATTENDANCE_TOPIC = "attendance_raw";
    public static final String BANK_HR_RAW_TOPIC = "bank_hr";
    public static final String BANK_HR_TOPIC = "bank_hr_events";
    public static final String PERFORMANCE_LIVE_TOPIC = "performance_live_raw";

    @Bean
    public ProducerFactory<String, HrKafkaEvent> hrKafkaProducerFactory(KafkaProperties kafkaProperties) {
        Map<String, Object> props = new HashMap<String, Object>(kafkaProperties.buildProducerProperties());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        props.put(JsonSerializer.ADD_TYPE_INFO_HEADERS, false);
        return new DefaultKafkaProducerFactory<String, HrKafkaEvent>(props);
    }

    @Bean
    public KafkaTemplate<String, HrKafkaEvent> hrKafkaTemplate(ProducerFactory<String, HrKafkaEvent> producerFactory) {
        return new KafkaTemplate<String, HrKafkaEvent>(producerFactory);
    }

    @Bean
    public ConsumerFactory<String, HrKafkaEvent> hrKafkaConsumerFactory(KafkaProperties kafkaProperties) {
        Map<String, Object> props = new HashMap<String, Object>(kafkaProperties.buildConsumerProperties());
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "com.bank.hr.dto");
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, HrKafkaEvent.class.getName());
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        return new DefaultKafkaConsumerFactory<String, HrKafkaEvent>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, HrKafkaEvent> hrKafkaListenerContainerFactory(
            ConsumerFactory<String, HrKafkaEvent> consumerFactory) {
        ConcurrentKafkaListenerContainerFactory<String, HrKafkaEvent> factory =
                new ConcurrentKafkaListenerContainerFactory<String, HrKafkaEvent>();
        factory.setConsumerFactory(consumerFactory);
        return factory;
    }

    @Bean
    public ConsumerFactory<String, String> stringKafkaConsumerFactory(KafkaProperties kafkaProperties) {
        Map<String, Object> props = new HashMap<String, Object>(kafkaProperties.buildConsumerProperties());
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return new DefaultKafkaConsumerFactory<String, String>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> stringKafkaListenerContainerFactory(
            ConsumerFactory<String, String> stringKafkaConsumerFactory) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory =
                new ConcurrentKafkaListenerContainerFactory<String, String>();
        factory.setConsumerFactory(stringKafkaConsumerFactory);
        return factory;
    }

    @Bean
    public NewTopic bankHrTopic() {
        return new NewTopic(BANK_HR_TOPIC, 3, (short) 1);
    }

    @Bean
    public NewTopic bankHrRawTopic() {
        return new NewTopic(BANK_HR_RAW_TOPIC, 3, (short) 1);
    }

    @Bean
    public ProducerFactory<String, String> stringKafkaProducerFactory(KafkaProperties kafkaProperties) {
        Map<String, Object> props = new HashMap<String, Object>(kafkaProperties.buildProducerProperties());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        return new DefaultKafkaProducerFactory<String, String>(props);
    }

    @Bean
    public KafkaTemplate<String, String> stringKafkaTemplate(ProducerFactory<String, String> stringKafkaProducerFactory) {
        return new KafkaTemplate<String, String>(stringKafkaProducerFactory);
    }

    @Bean
    public NewTopic performanceLiveTopic() {
        return new NewTopic(PERFORMANCE_LIVE_TOPIC, 3, (short) 1);
    }
}
