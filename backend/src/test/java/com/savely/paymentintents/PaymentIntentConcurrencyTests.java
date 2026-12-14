package com.savely.paymentintents;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import com.savely.users.UserEntity;
import com.savely.users.UserRepository;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest 
@ActiveProfiles("test")
public class PaymentIntentConcurrencyTests {
    
    @Autowired
    private PaymentIntentService paymentIntentService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Test
    void create_simultaneousMatchingRequests_createOneIntent() throws Exception {
        String key = UUID.randomUUID().toString();
        UUID userId = userRepository.save(new UserEntity(
            UUID.randomUUID(), "Concurrency test user", Instant.now()
        )).getId();
        
        CreatePaymentIntentRequest request = 
            new CreatePaymentIntentRequest(new BigDecimal("20.00"), "SGD", userId);
        
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<PaymentIntent> task = () -> {
            ready.countDown();

            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Start signal timed out");
            }

            return paymentIntentService.create(request, key);
        };

        try {
            Future<PaymentIntent> first = executor.submit(task);
            Future<PaymentIntent> second = executor.submit(task);
            
            assertTrue(
                ready.await(5, TimeUnit.SECONDS),
                "Both workers should become ready"
            );

            start.countDown();

            PaymentIntent firstResult = first.get(10, TimeUnit.SECONDS);
            PaymentIntent secondResult = second.get(10, TimeUnit.SECONDS);

            assertNotNull(firstResult);
            assertEquals(userId, firstResult.userId());
            assertEquals(firstResult, secondResult);

            Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM payment_intents WHERE idempotency_key = ?",
                Long.class,
                key
            );
            
            assertEquals(1L, count.longValue()); //1L refers to the long value 1
        } finally {
            start.countDown();
            executor.shutdownNow();

            assertTrue(
                executor.awaitTermination(5, TimeUnit.SECONDS),
                "Worker threads should stop"
            );
        }
    }
}
