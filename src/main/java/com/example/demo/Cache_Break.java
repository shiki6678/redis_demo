package com.example.demo;

import com.example.demo.common.Result;

import com.example.demo.common.Shop;
import lombok.RequiredArgsConstructor;
import org.apache.catalina.Executor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/hot")
@RequiredArgsConstructor
public class Cache_Break {
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final ExecutorService executorService = Executors.newFixedThreadPool(10);

    @GetMapping("/shop")
    public Result getHot(@RequestParam Integer shopId) {
        String Key = "Hot:shop" + shopId;
        String shopJson = stringRedisTemplate.opsForValue().get(Key);
        if (!StringUtils.hasText(shopJson)) {
            return Result.error("缓存未预热或数据不存在");
        }
        Shop shop = objectMapper.readValue(shopJson, Shop.class);
        /*
        if(...){
        return Result.success(shop);
        }
        填入过期判断逻辑，没过期直接返回
         */

        String Lock = "Lock:Hot" + shopId;
        //尝试获取锁
        boolean isNeed = LockGet(Lock);
        if (isNeed) {
            //再次读取redis判断是否已被重建，若已被重建则先执行释放锁，再返回
            //  string....    查询获得时间逻辑
           /*if(...){
               unlock(Lock);
               return Result.success(shop);

           }*/


            executorService.submit(() -> {
                try {
                    //Shop NewShop=Mapper.updateById(shopId);  查询数据库

                    //stringRedisTemplate.opsForValue().set(Key,NewShop)  更新缓存,Shop内处理新的逻辑过期时间，所以已包含新的逻辑过期时间
                    //stringRedisTemplate.opsForValue().set(Key,NewShop);  覆盖新缓存
                } catch (Exception e) {
                    throw new RuntimeException(e);
                } finally {
                    unLock(Lock);
                }
            });


        }
        return Result.success(shop);
    }

    private boolean LockGet(String Lock) {
        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent(Lock, "1", 10L, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(flag);
    }

    private void unLock(String Lock) {
        stringRedisTemplate.delete(Lock);
    }
}
