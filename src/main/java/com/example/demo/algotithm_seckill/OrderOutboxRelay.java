package com.example.demo.algotithm_seckill;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.Limit;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "seckill.outbox.enabled", havingValue = "true", matchIfMissing = true)
public class OrderOutboxRelay {

    private final StringRedisTemplate redisTemplate;
    private final OrderPublisher publisher;

    @Scheduled(fixedDelayString = "${seckill.outbox.poll-delay-ms:1000}")
    public void publishPending() {
        try {
            List<MapRecord<String, String, String>> records = redisTemplate.<String, String>opsForStream()
                    .range(OrderMqConfig.OUTBOX, Range.unbounded(), Limit.limit().count(100));
            if (records == null) {
                return;
            }
            for (MapRecord<String, String, String> record : records) {
                Map<String, String> fields = record.getValue();
                OrderMessage order = new OrderMessage(fields.get("orderId"),
                        Integer.valueOf(fields.get("shopId")), Integer.valueOf(fields.get("userId")));
                publisher.sendConfirmed(order);
                // 只有 Broker 确认且未退回才删除；中途崩溃会重发，由数据库幂等兜底。
                redisTemplate.opsForStream().delete(OrderMqConfig.OUTBOX, record.getId());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // 当前批次停止，避免 MQ 故障时持续冲击；下一轮从未删除的记录继续。
            log.error("订单消息发送失败，保留 Redis Outbox，稍后重试", e);
        }
    }
}
