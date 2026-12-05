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

@Service
@RequiredArgsConstructor
@Transactional
public class SkillService {
    private final SkillMapper skillMapper;
    private final StringRedisTemplate stringRedisTemplate;

    private final static DefaultRedisScript<Long> isGet;

    static {
        isGet = new DefaultRedisScript<>();
        isGet.setLocation(new ClassPathResource("seckill.lua"));
        isGet.setResultType(Long.class);
    }

    public void addSeckill(Integer shopId) {
        Seckill seckill=new Seckill(shopId,100);
        skillMapper.insert(seckill);
        String stock="redis:seckill:"+shopId;
        stringRedisTemplate.opsForValue().set(stock,"100");
    }

    public Result getSeckill(Integer shopId,Integer userId) {
        String stock="redis:seckill:"+shopId,order="order:set:"+shopId;
        Long result= stringRedisTemplate.execute(
                isGet,
               List.of(stock,order),
                userId.toString()
        );
        int r=result.intValue();
        if(r!=1){
            return Result.error("重复下单或库存不足");
        }
        return Result.success("成功");
    }
}
