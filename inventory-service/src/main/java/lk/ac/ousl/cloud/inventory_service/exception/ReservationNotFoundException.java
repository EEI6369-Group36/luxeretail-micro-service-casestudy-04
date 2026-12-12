package lk.ac.ousl.cloud.inventory_service.exception;

public class ReservationNotFoundException extends RuntimeException {

    public ReservationNotFoundException(String id) {
        super("Reservation " + id + " not found");
    }
}
