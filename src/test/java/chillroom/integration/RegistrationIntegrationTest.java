package chillroom.integration;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

class RegistrationIntegrationTest extends IntegrationTestBase {

    @Test
    void duplicateRegistrationIsConflict() {
        String username = "user" + System.nanoTime();

        assertThat(register(username, "1234").status()).isEqualTo(201);
        assertThat(register(username, "1234").status()).isEqualTo(409);
    }

    @Test
    void parallelRegistrationsOfSameUsernameGiveOneCreatedAndRestConflict() throws Exception {
        String username = "user" + System.nanoTime();
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                return register(username, "1234").status();
            }));
        }
        start.countDown();

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> future : futures) {
            statuses.add(future.get());
        }
        pool.shutdown();

        assertThat(statuses).containsOnly(201, 409);
        assertThat(Collections.frequency(statuses, 201)).isEqualTo(1);
    }
}