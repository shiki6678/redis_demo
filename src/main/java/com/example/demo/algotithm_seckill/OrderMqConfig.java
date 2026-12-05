package com.example.demo.algotithm_seckill;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class OrderMqConfig {

    public static final String EXCHANGE = "seckill.order.exchange";
    public static final String QUEUE = "seckill.order";
    public static final String ROUTING_KEY = "order.create";
    public static final String DEAD_EXCHANGE = "seckill.order.dead.exchange";
    public static final String DEAD_QUEUE = "seckill.order.dead";
    public static final String DEAD_ROUTING_KEY = "order.dead";
    public static final String OUTBOX = "seckill:order:outbox";

    public static String orderIdsKey(Integer shopId) {
        return "order:ids:" + shopId;
    }

    @Bean
    public Declarables orderTopology() {
        DirectExchange exchange = new DirectExchange(EXCHANGE, true, false);
        DirectExchange deadExchange = new DirectExchange(DEAD_EXCHANGE, true, false);
        Queue queue = QueueBuilder.durable(QUEUE)
                .deadLetterExchange(DEAD_EXCHANGE)
                .deadLetterRoutingKey(DEAD_ROUTING_KEY)
                .build();
        Queue deadQueue = QueueBuilder.durable(DEAD_QUEUE).build();
        return new Declarables(exchange, deadExchange, queue, deadQueue,
                BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY),
                BindingBuilder.bind(deadQueue).to(deadExchange).with(DEAD_ROUTING_KEY));
    }

    @Bean
    public JacksonJsonMessageConverter orderMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
