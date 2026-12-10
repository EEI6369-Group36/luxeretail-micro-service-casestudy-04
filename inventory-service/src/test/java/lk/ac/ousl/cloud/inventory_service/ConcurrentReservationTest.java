package lk.ac.ousl.cloud.inventory_service;

import lk.ac.ousl.cloud.inventory_service.dto.ReservationRequest;
import lk.ac.ousl.cloud.inventory_service.dto.StockResponse;
import lk.ac.ousl.cloud.inventory_service.dto.StockUpdateRequest;
import lk.ac.ousl.cloud.inventory_service.exception.InsufficientStockException;
import lk.ac.ousl.cloud.inventory_service.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The flash-sale test: 20 buyers hit "buy" at the same moment for an item with only 5 in stock.
 * Exactly 5 must succeed and stock must never go negative.
 */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:concurrencytest;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000"
})
class ConcurrentReservationTest {

    private static final int STOCK = 5;
    private static final int BUYERS = 20;

    @Autowired
    private InventoryService service;

    @Test
    void twentyBuyersCompetingForFiveItemsNeverOversell() throws Exception {
        String sku = "FLASH-TEST-001";
        service.setStock(sku, new StockUpdateRequest(STOCK));

        ExecutorService pool = Executors.newFixedThreadPool(BUYERS);
        CountDownLatch startSignal = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        List<Future<Object>> results = new ArrayList<>();

        for (int i = 0; i < BUYERS; i++) {
            String orderRef = "order-" + i;
            results.add(pool.submit(() -> {
                startSignal.await();               // all threads wait here...
                try {
                    service.reserve(new ReservationRequest(sku, 1, orderRef));
                    succeeded.incrementAndGet();
                } catch (InsufficientStockException soldOut) {
                    rejected.incrementAndGet();
                }
                return null;
            }));
        }

        startSignal.countDown();                    // ...then all buy at once
        for (Future<Object> result : results) {
            result.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        StockResponse stock = service.getStock(sku);
        System.out.printf("FLASH SALE TEST -> buyers=%d, stock=%d, succeeded=%d, rejected=%d, available=%d, reserved=%d%n",
                BUYERS, STOCK, succeeded.get(), rejected.get(),
                stock.availableQuantity(), stock.reservedQuantity());
        assertThat(succeeded.get()).isEqualTo(STOCK);
        assertThat(rejected.get()).isEqualTo(BUYERS - STOCK);
        assertThat(stock.availableQuantity()).isZero();
        assertThat(stock.reservedQuantity()).isEqualTo(STOCK);
    }
}
