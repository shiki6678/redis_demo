package com.example.demo;

import org.apache.logging.log4j.status.StatusLogger;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedisConfig {
    @Bean
    public RedissonClient redissonClient(){
        Config config=new Config();
        config.useSingleServer().setAddress("redis://127.0.0.1:6379");//配置单点服务，集群可用config.useClusterServers()
        return Redisson.create(config);
    }
}
