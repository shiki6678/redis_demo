package com.example.demo.algotithm_seckill;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderConsumer {

    private final OrderWriteService orderWriteService;

    @RabbitListener(queues = OrderMqConfig.QUEUE)
    public void consume(OrderMessage order) {
        // 独立 Bean 的事务提交完成后才返回，容器随后 ACK。异常交给重试/死信机制。
        orderWriteService.createOrder(order);
    }
}
