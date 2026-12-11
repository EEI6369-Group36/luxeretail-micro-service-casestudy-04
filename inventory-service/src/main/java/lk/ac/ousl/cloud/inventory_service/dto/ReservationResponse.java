package lk.ac.ousl.cloud.inventory_service.dto;

import lk.ac.ousl.cloud.inventory_service.model.Reservation;
import lk.ac.ousl.cloud.inventory_service.model.ReservationStatus;

import java.time.Instant;

public record ReservationResponse(
        String reservationId,
        String sku,
        int quantity,
        String orderRef,
        ReservationStatus status,
        Instant expiresAt
) {
    public static ReservationResponse from(Reservation r) {
        return new ReservationResponse(r.getId(), r.getSku(), r.getQuantity(),
                r.getOrderRef(), r.getStatus(), r.getExpiresAt());
    }
}
