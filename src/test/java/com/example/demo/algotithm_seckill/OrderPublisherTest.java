package com.example.demo.algotithm_seckill;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OrderPublisherTest {

    private RabbitTemplate rabbit;
    private OrderPublisher publisher;
    private final OrderMessage order = new OrderMessage("order-1", 1, 1);

    @BeforeEach
    void setUp() {
        rabbit = mock(RabbitTemplate.class);
        publisher = new OrderPublisher(rabbit, 50);
    }

    @Test
    void sendsPersistentMessageAndWaitsForAck() throws Exception {
        reply(true, false);
        assertDoesNotThrow(() -> publisher.sendConfirmed(order));
    }

    @Test
    void nackIsNotConsideredDelivered() {
        reply(false, false);
        assertThrows(IllegalStateException.class, () -> publisher.sendConfirmed(order));
    }

    @Test
    void unroutableMessageWithAckIsNotConsideredDelivered() {
        reply(true, true);
        assertThrows(IllegalStateException.class, () -> publisher.sendConfirmed(order));
    }

    @Test
    void missingConfirmTimesOut() {
        assertThrows(TimeoutException.class, () -> publisher.sendConfirmed(order));
    }

    private void reply(boolean ack, boolean returned) {
        doAnswer(call -> {
            MessagePostProcessor postProcessor = call.getArgument(3);
            Message message = postProcessor.postProcessMessage(new Message(new byte[0], new MessageProperties()));
            assertEquals(order.orderId(), message.getMessageProperties().getMessageId());
            assertEquals(MessageDeliveryMode.PERSISTENT, message.getMessageProperties().getDeliveryMode());
            CorrelationData correlation = call.getArgument(4);
            if (returned) {
                correlation.setReturned(new ReturnedMessage(message, 312, "NO_ROUTE",
                        OrderMqConfig.EXCHANGE, OrderMqConfig.ROUTING_KEY));
            }
            correlation.getFuture().complete(new CorrelationData.Confirm(ack, null));
            return null;
        }).when(rabbit).convertAndSend(eq(OrderMqConfig.EXCHANGE), eq(OrderMqConfig.ROUTING_KEY),
                eq(order), any(MessagePostProcessor.class), any(CorrelationData.class));
    }
}
