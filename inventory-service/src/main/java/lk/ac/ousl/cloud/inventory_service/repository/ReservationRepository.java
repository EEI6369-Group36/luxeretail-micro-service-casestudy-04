package lk.ac.ousl.cloud.inventory_service.repository;

import lk.ac.ousl.cloud.inventory_service.model.Reservation;
import lk.ac.ousl.cloud.inventory_service.model.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, String> {

    Optional<Reservation> findByOrderRefAndSku(String orderRef, String sku);

    List<Reservation> findByStatusAndExpiresAtBefore(ReservationStatus status, Instant time);
}
