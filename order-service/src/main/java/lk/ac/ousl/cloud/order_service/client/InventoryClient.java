package lk.ac.ousl.cloud.order_service.client;

import lk.ac.ousl.cloud.order_service.exception.DownstreamServiceException;
import lk.ac.ousl.cloud.order_service.exception.OutOfStockException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/** Calls Inventory Service's reservation API. */
@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(RestClient.Builder builder,
                           @Value("${clients.inventory.base-url}") String baseUrl) {
        this.restClient = builder.clone().baseUrl(baseUrl).build();
    }

    public ReservationInfo reserve(String sku, int quantity, String orderRef) {
        try {
            return restClient.post()
                    .uri("/api/inventory/reservations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("sku", sku, "quantity", quantity, "orderRef", orderRef))
                    .retrieve()
                    .body(ReservationInfo.class);
        } catch (HttpClientErrorException.Conflict | HttpClientErrorException.NotFound soldOut) {
            throw new OutOfStockException(sku);
        } catch (RestClientException e) {
            throw new DownstreamServiceException("inventory-service", e);
        }
    }

    public void confirm(String reservationId) {
        post("/api/inventory/reservations/{id}/confirm", reservationId);
    }

    public void release(String reservationId) {
        post("/api/inventory/reservations/{id}/release", reservationId);
    }

    private void post(String uri, String reservationId) {
        try {
            restClient.post().uri(uri, reservationId).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new DownstreamServiceException("inventory-service", e);
        }
    }
}
