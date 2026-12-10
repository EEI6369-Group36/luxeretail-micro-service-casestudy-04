package lk.ac.ousl.cloud.product_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** Starts the whole app with H2. Eureka is switched off so the test does not need the discovery-server. */
@SpringBootTest(properties = "eureka.client.enabled=false")
class ProductServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
