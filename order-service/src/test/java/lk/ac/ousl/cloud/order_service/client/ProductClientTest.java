package lk.ac.ousl.cloud.order_service.client;

import lk.ac.ousl.cloud.order_service.exception.DownstreamServiceException;
import lk.ac.ousl.cloud.order_service.exception.UnknownProductException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** The trusted price comes from Product Service, so its failures must be handled. */
class ProductClientTest {

    private static final String URL = "http://product/api/products/by-sku/SKU-1";

    private MockRestServiceServer server;
    private ProductClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new ProductClient(builder, "http://product");
    }

    @Test
    void returnsNameAndPriceFromTheCatalogue() {
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"id\":1,\"sku\":\"SKU-1\",\"name\":\"Watch\",\"price\":249.99,\"extra\":true}",
                MediaType.APPLICATION_JSON));

        ProductInfo info = client.getBySku("SKU-1");

        assertThat(info.name()).isEqualTo("Watch");
        assertThat(info.price()).isEqualByComparingTo("249.99");
    }

    @Test
    void notFoundMeansUnknownProduct() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> client.getBySku("SKU-1")).isInstanceOf(UnknownProductException.class);
    }

    @Test
    void serverErrorIsReportedAsDownstreamFailure() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));

        assertThatThrownBy(() -> client.getBySku("SKU-1"))
                .isInstanceOf(DownstreamServiceException.class)
                .hasMessageContaining("product-service");
    }
}
