package com.example.demo.algotithm_seckill;

public record OrderMessage(String orderId, Integer shopId, Integer userId) {

    public OrderMessage {
        if (orderId == null || orderId.isBlank() || orderId.length() > 36
                || shopId == null || shopId <= 0 || userId == null || userId <= 0) {
            throw new IllegalArgumentException("无效的订单消息");
        }
    }
}
