package lk.ac.ousl.cloud.inventory_service.service;

import lk.ac.ousl.cloud.inventory_service.dto.ReservationRequest;
import lk.ac.ousl.cloud.inventory_service.dto.ReservationResponse;
import lk.ac.ousl.cloud.inventory_service.dto.StockResponse;
import lk.ac.ousl.cloud.inventory_service.dto.StockUpdateRequest;
import lk.ac.ousl.cloud.inventory_service.exception.InsufficientStockException;
import lk.ac.ousl.cloud.inventory_service.exception.InvalidReservationStateException;
import lk.ac.ousl.cloud.inventory_service.exception.ReservationNotFoundException;
import lk.ac.ousl.cloud.inventory_service.exception.SkuNotFoundException;
import lk.ac.ousl.cloud.inventory_service.model.InventoryItem;
import lk.ac.ousl.cloud.inventory_service.model.Reservation;
import lk.ac.ousl.cloud.inventory_service.model.ReservationStatus;
import lk.ac.ousl.cloud.inventory_service.repository.InventoryRepository;
import lk.ac.ousl.cloud.inventory_service.repository.ReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryRepository inventoryRepository;
    private final ReservationRepository reservationRepository;
    private final Clock clock;
    private final Duration reservationTtl;

    public InventoryService(InventoryRepository inventoryRepository,
                            ReservationRepository reservationRepository,
                            Clock clock,
                            @Value("${inventory.reservation.ttl-minutes:10}") long ttlMinutes) {
        this.inventoryRepository = inventoryRepository;
        this.reservationRepository = reservationRepository;
        this.clock = clock;
        this.reservationTtl = Duration.ofMinutes(ttlMinutes);
    }

    // ---------- stock queries & admin ----------

    public List<StockResponse> listStock() {
        return inventoryRepository.findAll().stream().map(StockResponse::from).toList();
    }

    public StockResponse getStock(String sku) {
        return StockResponse.from(findItem(sku));
    }

    /** Creates the SKU's stock record if missing, otherwise sets the sellable quantity. */
    @Transactional
    public StockResponse setStock(String sku, StockUpdateRequest request) {
        InventoryItem item = inventoryRepository.findBySku(sku)
                .orElseGet(() -> new InventoryItem(sku, 0));
        item.setAvailableQuantity(request.availableQuantity());
        return StockResponse.from(inventoryRepository.save(item));
    }

    // ---------- reservation lifecycle ----------

    /**
     * Step 1 of checkout: hold stock for an order line.
     * Idempotent - the same (orderRef, sku) returns the existing reservation,
     * so a network retry from Order Service cannot reserve twice.
     */
    @Transactional
    public ReservationResponse reserve(ReservationRequest request) {
        Optional<Reservation> existing =
                reservationRepository.findByOrderRefAndSku(request.orderRef(), request.sku());
        if (existing.isPresent()) {
            return ReservationResponse.from(existing.get());
        }

        Instant now = clock.instant();
        int updated = inventoryRepository.reserveStock(request.sku(), request.quantity(), now);
        if (updated == 0) {
            if (inventoryRepository.findBySku(request.sku()).isEmpty()) {
                throw new SkuNotFoundException(request.sku());
            }
            throw new InsufficientStockException(request.sku(), request.quantity());
        }

        Reservation reservation = new Reservation(request.sku(), request.quantity(),
                request.orderRef(), now, now.plus(reservationTtl));
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    /** Step 2a: order succeeded - the held stock is now sold. */
    @Transactional
    public ReservationResponse confirm(String reservationId) {
        Reservation reservation = findReservation(reservationId);
        if (reservation.getStatus() == ReservationStatus.CONFIRMED) {
            return ReservationResponse.from(reservation);
        }
        if (!reservation.isActive()) {
            throw new InvalidReservationStateException(
                    "Reservation " + reservationId + " is " + reservation.getStatus() + " and cannot be confirmed");
        }
        reservation.markConfirmed();
        int updated = inventoryRepository.confirmStock(reservation.getSku(), reservation.getQuantity(), clock.instant());
        if (updated == 0) {
            throw new IllegalStateException("Reserved stock missing for SKU " + reservation.getSku());
        }
        return ReservationResponse.from(reservation);
    }

    /**
     * Step 2b (compensation): order failed or was cancelled - put the stock back on sale.
     * Idempotent - releasing twice does not add stock twice.
     */
    @Transactional
    public ReservationResponse release(String reservationId) {
        Reservation reservation = findReservation(reservationId);
        if (reservation.getStatus() == ReservationStatus.RELEASED
                || reservation.getStatus() == ReservationStatus.EXPIRED) {
            return ReservationResponse.from(reservation);
        }
        if (reservation.getStatus() == ReservationStatus.CONFIRMED) {
            throw new InvalidReservationStateException(
                    "Reservation " + reservationId + " is already confirmed and cannot be released");
        }
        reservation.markReleased();
        returnStock(reservation);
        return ReservationResponse.from(reservation);
    }

    /** Safety net: reservations nobody confirmed within the TTL give their stock back. */
    @Transactional
    public int expireReservations() {
        List<Reservation> expired = reservationRepository
                .findByStatusAndExpiresAtBefore(ReservationStatus.RESERVED, clock.instant());
        for (Reservation reservation : expired) {
            reservation.markExpired();
            returnStock(reservation);
        }
        if (!expired.isEmpty()) {
            log.info("Expired {} unconfirmed reservation(s) and returned their stock", expired.size());
        }
        return expired.size();
    }

    private void returnStock(Reservation reservation) {
        int updated = inventoryRepository.releaseStock(reservation.getSku(), reservation.getQuantity(), clock.instant());
        if (updated == 0) {
            throw new IllegalStateException("Reserved stock missing for SKU " + reservation.getSku());
        }
    }

    private InventoryItem findItem(String sku) {
        return inventoryRepository.findBySku(sku).orElseThrow(() -> new SkuNotFoundException(sku));
    }

    private Reservation findReservation(String id) {
        return reservationRepository.findById(id).orElseThrow(() -> new ReservationNotFoundException(id));
    }
}
