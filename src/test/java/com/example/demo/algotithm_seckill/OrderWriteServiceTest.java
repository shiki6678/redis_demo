package com.example.demo.algotithm_seckill;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class OrderWriteServiceTest {

    private AnnotationConfigApplicationContext context;
    private OrderWriteService service;
    private JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(TestConfig.class);
        service = context.getBean(OrderWriteService.class);
        jdbc = context.getBean(JdbcTemplate.class);
        new ResourceDatabasePopulator(new ClassPathResource("db/seckill.sql"))
                .execute(context.getBean(DataSource.class));
        jdbc.update("INSERT INTO seckill(id, sum) VALUES (1, 10)");
    }

    @AfterEach
    void close() {
        context.close();
    }

    @Test
    void redeliveryAfterCommitDoesNotDeductStockTwice() {
        OrderMessage order = new OrderMessage("order-1", 1, 1);
        service.createOrder(order);
        service.createOrder(order);
        assertEquals(1, orderCount());
        assertEquals(9, stock());
    }

    @Test
    void anotherOrderIdForSameBuyerDoesNotCreateAnotherOrder() {
        service.createOrder(new OrderMessage("order-1", 1, 1));
        service.createOrder(new OrderMessage("order-2", 1, 1));
        assertEquals(1, orderCount());
        assertEquals(9, stock());
    }

    @Test
    void sameOrderIdWithDifferentBuyerIsRejected() {
        service.createOrder(new OrderMessage("order-1", 1, 1));
        assertThrows(IllegalStateException.class,
                () -> service.createOrder(new OrderMessage("order-1", 1, 2)));
        assertEquals(1, orderCount());
        assertEquals(9, stock());
    }

    @Test
    void noStockRollsBackTheOrderInsert() {
        jdbc.update("UPDATE seckill SET sum = 0 WHERE id = 1");
        assertThrows(IllegalStateException.class,
                () -> service.createOrder(new OrderMessage("order-1", 1, 1)));
        assertEquals(0, orderCount());
        assertEquals(0, stock());
    }

    @Test
    void concurrentBuyersCannotOversell() throws Exception {
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int user = 1; user <= 30; user++) {
            int userId = user;
            tasks.add(() -> {
                try {
                    service.createOrder(new OrderMessage("order-" + userId, 1, userId));
                    return true;
                } catch (IllegalStateException noStock) {
                    return false;
                }
            });
        }
        try (var executor = Executors.newFixedThreadPool(10)) {
            int successes = 0;
            for (Future<Boolean> result : executor.invokeAll(tasks)) {
                if (result.get()) successes++;
            }
            assertEquals(10, successes);
        }
        assertEquals(10, orderCount());
        assertEquals(0, stock());
    }

    @Test
    void concurrentDuplicatesDeductStockOnce() throws Exception {
        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            tasks.add(() -> {
                service.createOrder(new OrderMessage("order-1", 1, 1));
                return null;
            });
        }
        try (var executor = Executors.newFixedThreadPool(10)) {
            for (Future<Void> result : executor.invokeAll(tasks)) result.get();
        }
        assertEquals(1, orderCount());
        assertEquals(9, stock());
    }

    @Test
    void committedOrderCanBeQueriedWithoutRedis() {
        service.createOrder(new OrderMessage("order-1", 1, 1));
        assertEquals(java.util.Map.of("orderId", "order-1", "status", "SUCCESS"),
                service.getOrder(1, 1).getData());
    }

    private int stock() {
        return jdbc.queryForObject("SELECT sum FROM seckill WHERE id = 1", Integer.class);
    }

    private int orderCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM seckill_order", Integer.class);
    }

    @Configuration
    @EnableTransactionManagement
    static class TestConfig {
        @Bean
        DataSource dataSource() {
            JdbcDataSource source = new JdbcDataSource();
            source.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000");
            return source;
        }

        @Bean
        JdbcTemplate jdbcTemplate(DataSource source) {
            return new JdbcTemplate(source);
        }

        @Bean
        DataSourceTransactionManager transactionManager(DataSource source) {
            return new DataSourceTransactionManager(source);
        }

        @Bean
        OrderWriteService orderWriteService(JdbcTemplate jdbc) {
            return new OrderWriteService(jdbc, mock(StringRedisTemplate.class));
        }
    }
}
