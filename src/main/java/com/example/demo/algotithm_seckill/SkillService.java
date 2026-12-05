package com.example.demo.algotithm_seckill;

import com.example.demo.common.Result;
import com.example.demo.common.Seckill;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SkillService {
    private final SkillMapper skillMapper;
    private final StringRedisTemplate stringRedisTemplate;

    private final static DefaultRedisScript<Long> isGet;

    static {
        isGet = new DefaultRedisScript<>();
        isGet.setLocation(new ClassPathResource("seckill.lua"));
        isGet.setResultType(Long.class);
    }

    @Transactional
    public void addSeckill(Integer shopId) {
        if (shopId == null || shopId <= 0) {
            throw new IllegalArgumentException("shopId 必须大于 0");
        }
        Seckill seckill=new Seckill(shopId,100);
        skillMapper.insert(seckill);
        String stock="redis:seckill:"+shopId;
        stringRedisTemplate.opsForValue().set(stock,"100");
    }

    public Result getSeckill(Integer shopId,Integer userId) {
        if (shopId == null || shopId <= 0 || userId == null || userId <= 0) {
            return Result.error("shopId 和 userId 必须大于 0");
        }
        String orderId = UUID.randomUUID().toString();
        String stock="redis:seckill:"+shopId,order="order:set:"+shopId;
        Long result= stringRedisTemplate.execute(
                isGet,
                List.of(stock, order, OrderMqConfig.OUTBOX, OrderMqConfig.orderIdsKey(shopId)),
                userId.toString(), shopId.toString(), orderId
        );
        if (result == null) {
            return Result.error("秒杀处理失败，请查询订单后重试");
        }
        return switch (result.intValue()) {
            case 1 -> Result.success(Map.of("orderId", orderId, "status", "PROCESSING"));
            case 0 -> Result.error("库存不足");
            case 2 -> Result.error("不能重复下单，可查询已有订单");
            case -1 -> Result.error("秒杀活动尚未初始化");
            default -> Result.error("秒杀处理失败");
        };
    }
}
