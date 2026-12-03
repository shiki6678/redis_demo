package com.example.demo;


import lombok.RequiredArgsConstructor;
import org.redisson.client.protocol.convertor.TrueReplayConvertor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequiredArgsConstructor

public class Redis_seckill_demo {

    private final StringRedisTemplate stringRedisTemplate;
    private final String ID = UUID.randomUUID().toString() + "-";
    private final static DefaultRedisScript<Long> unlock_script;

    static {
        unlock_script = new DefaultRedisScript<>();
        unlock_script.setLocation(new ClassPathResource("unlock.lua"));
        unlock_script.setResultType(Long.class);
    }

    public boolean GetLock() {
        String ThreadId = Thread.currentThread().getName();
        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent("lock:name", ID + ThreadId, Duration.ofSeconds(10L));
        return Boolean.TRUE.equals(flag);
    }

    public void Unlock() {
        stringRedisTemplate.execute(unlock_script, Collections.singletonList("lock:name"), ID + Thread.currentThread().getName());
    }

}
