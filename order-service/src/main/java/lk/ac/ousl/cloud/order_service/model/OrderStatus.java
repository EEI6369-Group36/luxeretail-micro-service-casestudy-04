package lk.ac.ousl.cloud.order_service.model;

public enum OrderStatus {
    /** Stock reserved, payment taken, reservations confirmed. */
    CONFIRMED,
    /** Checkout failed (sold out, payment declined, service down). Any reserved stock was released. */
    REJECTED
}
