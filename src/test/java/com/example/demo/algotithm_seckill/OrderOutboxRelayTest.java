package com.example.demo.algotithm_seckill;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.Limit;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StreamOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OrderOutboxRelayTest {

    private StringRedisTemplate redis;
    private StreamOperations<String, String, String> stream;
    private OrderPublisher publisher;
    private OrderOutboxRelay relay;
    private MapRecord<String, String, String> record;
    private final OrderMessage order = new OrderMessage("order-1", 1, 1);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        stream = mock(StreamOperations.class);
        publisher = mock(OrderPublisher.class);
        relay = new OrderOutboxRelay(redis, publisher);
        when(redis.<String, String>opsForStream()).thenReturn(stream);
        record = StreamRecords.newRecord().in(OrderMqConfig.OUTBOX).withId("1-0")
                .ofMap(Map.of("orderId", "order-1", "shopId", "1", "userId", "1"));
        when(stream.range(eq(OrderMqConfig.OUTBOX), any(Range.class), any(Limit.class)))
                .thenReturn(List.of(record));
    }

    @Test
    void deletesOutboxOnlyAfterPublisherConfirmation() throws Exception {
        relay.publishPending();
        var sequence = inOrder(publisher, stream);
        sequence.verify(publisher).sendConfirmed(order);
        sequence.verify(stream).delete(OrderMqConfig.OUTBOX, record.getId());
    }

    @Test
    void failedPublishRetainsRecordForTheNextPoll() throws Exception {
        doThrow(new TimeoutException("confirm timeout")).doNothing().when(publisher).sendConfirmed(order);
        relay.publishPending();
        verify(stream, never()).delete(OrderMqConfig.OUTBOX, record.getId());
        relay.publishPending();
        verify(publisher, times(2)).sendConfirmed(order);
        verify(stream).delete(OrderMqConfig.OUTBOX, record.getId());
    }
}
