package com.example.demo;

import io.netty.util.internal.StringUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.TimeUnit;

@RestController
@RequiredArgsConstructor
@RequestMapping("/shop")
public class Add_Redis_Demo {
    //为店铺加入缓存
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    @GetMapping("/detail")
    public Result getDetail(@RequestParam Integer shopId) {
        String Key = "Shop:detail" + shopId;
        String shopJson = stringRedisTemplate.opsForValue().get(Key);

        //找到了就返回数据
        if (StringUtils.hasText(shopJson)) {
            objectMapper.readValue(shopJson, Shop.class);
        }
        /*
        找不到找数据库，数据库找到了就写入缓存，找不到抛错误
         */


        //查找逻辑,不存在返回错误，存在写入redis,再返回
       /* Shop shop=Mapper.GetById(shopId);
        if(shop==null){
            return Result.error("不存在");
        }

        stringRedisTemplate.opsForValue().set(Key,objectMapper.writeValueAsString(shop),30L, TimeUnit.MINUTES);

    */
        return Result.success(null);//应为shop，为了编译通过写入null
    }
}