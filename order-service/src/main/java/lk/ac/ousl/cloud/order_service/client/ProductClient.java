package lk.ac.ousl.cloud.order_service.client;

import lk.ac.ousl.cloud.order_service.exception.DownstreamServiceException;
import lk.ac.ousl.cloud.order_service.exception.UnknownProductException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Calls Product Service. */
@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(RestClient.Builder builder,
                         @Value("${clients.product.base-url}") String baseUrl) {
        this.restClient = builder.clone().baseUrl(baseUrl).build();
    }

    /** Trusted price comes from the catalogue, never from the customer's request. */
    public ProductInfo getBySku(String sku) {
        try {
            return restClient.get()
                    .uri("/api/products/by-sku/{sku}", sku)
                    .retrieve()
                    .body(ProductInfo.class);
        } catch (HttpClientErrorException.NotFound notFound) {
            throw new UnknownProductException(sku);
        } catch (RestClientException e) {
            throw new DownstreamServiceException("product-service", e);
        }
    }
}
