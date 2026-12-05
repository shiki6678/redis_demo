package com.example.demo.algotithm_seckill;

import com.example.demo.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OrderWriteService {

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;

    @Transactional
    public void createOrder(OrderMessage order) {
        try {
            // 先插入并通过唯一索引抢占幂等键，重复消息不再扣减库存。
            jdbcTemplate.update("INSERT INTO seckill_order(id, shop_id, user_id) VALUES (?, ?, ?)",
                    order.orderId(), order.shopId(), order.userId());
        } catch (DuplicateKeyException e) {
            List<OrderMessage> sameId = jdbcTemplate.query(
                    "SELECT id, shop_id, user_id FROM seckill_order WHERE id = ?",
                    (rs, row) -> new OrderMessage(rs.getString("id"), rs.getInt("shop_id"), rs.getInt("user_id")),
                    order.orderId());
            if (!sameId.isEmpty()) {
                if (sameId.getFirst().equals(order)) {
                    return;
                }
                throw new IllegalStateException("订单 ID 与已有订单内容冲突", e);
            }
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM seckill_order WHERE shop_id = ? AND user_id = ?",
                    Integer.class, order.shopId(), order.userId());
            if (count != null && count > 0) {
                return;
            }
            throw e;
        }

        int updated = jdbcTemplate.update(
                "UPDATE seckill SET sum = sum - 1 WHERE id = ? AND sum > 0", order.shopId());
        if (updated != 1) {
            // 事务回滚订单插入；重试耗尽后进入死信队列，保留现场供对账处理。
            throw new IllegalStateException("数据库库存不足，shopId=" + order.shopId());
        }
    }

    public Result getOrder(Integer shopId, Integer userId) {
        if (shopId == null || shopId <= 0 || userId == null || userId <= 0) {
            return Result.error("shopId 和 userId 必须大于 0");
        }
        List<String> ids = jdbcTemplate.query(
                "SELECT id FROM seckill_order WHERE shop_id = ? AND user_id = ?",
                (rs, row) -> rs.getString("id"), shopId, userId);
        if (!ids.isEmpty()) {
            return Result.success(Map.of("orderId", ids.getFirst(), "status", "SUCCESS"));
        }
        Object orderId = redisTemplate.opsForHash().get(OrderMqConfig.orderIdsKey(shopId), userId.toString());
        if (orderId != null) {
            return Result.success(Map.of("orderId", orderId.toString(), "status", "PROCESSING"));
        }
        return Result.error("未找到该用户的订单");
    }
}
