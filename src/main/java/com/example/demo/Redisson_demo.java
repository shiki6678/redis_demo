package com.example.demo;

import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@RequestMapping
@RestController
public class Redisson_demo {
    private final RedissonClient redissonClient;
    @PostMapping("/text")
    void text()throws InterruptedException{
        RLock lock=redissonClient.getLock("hot:shop:ID");

        boolean isLock =lock.tryLock(1,10, TimeUnit.SECONDS);
        if(isLock){
            try{
                IO.println("获取锁成功，进入流程");
                Thread.sleep(20_000L);
            }finally {

                lock.unlock();
                IO.println("锁释放");
            }
        }
        else{
            IO.println("获取锁失败");
        }
    }
}
