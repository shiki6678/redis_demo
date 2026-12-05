package com.example.demo.algotithm_seckill;

import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class OrderPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final long confirmTimeoutMs;

    public OrderPublisher(RabbitTemplate rabbitTemplate,
                          @Value("${seckill.outbox.confirm-timeout-ms:5000}") long confirmTimeoutMs) {
        this.rabbitTemplate = rabbitTemplate;
        this.confirmTimeoutMs = confirmTimeoutMs;
    }

    public void sendConfirmed(OrderMessage order) throws Exception {
        // 重试仍使用原订单 ID；每次投递的 correlation ID 则保持唯一。
        CorrelationData correlation = new CorrelationData(order.orderId() + ":" + UUID.randomUUID());
        rabbitTemplate.convertAndSend(OrderMqConfig.EXCHANGE, OrderMqConfig.ROUTING_KEY, order,
                message -> {
                    message.getMessageProperties().setMessageId(order.orderId());
                    message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return message;
                }, correlation);

        CorrelationData.Confirm confirm = correlation.getFuture().get(confirmTimeoutMs, TimeUnit.MILLISECONDS);
        // Broker ACK 可能同时伴随 unroutable return，必须一起检查。
        if (!confirm.ack() || correlation.getReturned() != null) {
            throw new IllegalStateException("订单消息未送达队列: " + order.orderId());
        }
    }
}
