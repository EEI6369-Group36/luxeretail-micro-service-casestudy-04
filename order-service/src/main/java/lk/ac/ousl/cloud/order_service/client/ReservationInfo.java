package lk.ac.ousl.cloud.order_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** What Order Service needs from Inventory Service's reservation response. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReservationInfo(
        String reservationId,
        String sku,
        int quantity,
        String orderRef,
        String status
) {
}
