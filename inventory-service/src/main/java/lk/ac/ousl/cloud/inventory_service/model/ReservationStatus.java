package lk.ac.ousl.cloud.inventory_service.model;

public enum ReservationStatus {
    /** Stock is held for an order that is still being placed. */
    RESERVED,
    /** Order completed - the held stock is now sold. */
    CONFIRMED,
    /** Order failed or was cancelled - stock returned (compensation). */
    RELEASED,
    /** Nobody confirmed in time - stock returned automatically. */
    EXPIRED
}
