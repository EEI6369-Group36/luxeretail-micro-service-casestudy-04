package lk.ac.ousl.cloud.inventory_service.service;

import lk.ac.ousl.cloud.inventory_service.dto.StockResponse;
import lk.ac.ousl.cloud.inventory_service.dto.StockUpdateRequest;
import lk.ac.ousl.cloud.inventory_service.exception.InvalidReservationStateException;
import lk.ac.ousl.cloud.inventory_service.exception.ReservationNotFoundException;
import lk.ac.ousl.cloud.inventory_service.exception.SkuNotFoundException;
import lk.ac.ousl.cloud.inventory_service.model.InventoryItem;
import lk.ac.ousl.cloud.inventory_service.model.Reservation;
import lk.ac.ousl.cloud.inventory_service.model.ReservationStatus;
import lk.ac.ousl.cloud.inventory_service.repository.InventoryRepository;
import lk.ac.ousl.cloud.inventory_service.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Stock administration, confirmation and expiry paths. */
@ExtendWith(MockitoExtension.class)
class InventoryLifecycleTest {

    private static final Instant NOW = Instant.parse("2026-12-12T10:00:00Z");

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private ReservationRepository reservationRepository;

    private InventoryService service;

    @BeforeEach
    void setUp() {
        service = new InventoryService(inventoryRepository, reservationRepository,
                Clock.fixed(NOW, ZoneOffset.UTC), 10);
    }

    private Reservation stored() {
        Reservation reservation = new Reservation("SKU-1", 2, "order-1", NOW, NOW.plusSeconds(600));
        when(reservationRepository.findById(reservation.getId())).thenReturn(Optional.of(reservation));
        return reservation;
    }

    @Test
    void listsAndReadsStock() {
        InventoryItem item = new InventoryItem("SKU-1", 4);
        when(inventoryRepository.findAll()).thenReturn(List.of(item));
        when(inventoryRepository.findBySku("SKU-1")).thenReturn(Optional.of(item));

        assertThat(service.listStock()).extracting(StockResponse::sku).containsExactly("SKU-1");
        assertThat(service.getStock("SKU-1").inStock()).isTrue();
    }

    @Test
    void unknownSkuIsNotFound() {
        when(inventoryRepository.findBySku("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getStock("NOPE")).isInstanceOf(SkuNotFoundException.class);
    }

    @Test
    void setStockCreatesAMissingRecord() {
        when(inventoryRepository.findBySku("NEW")).thenReturn(Optional.empty());
        when(inventoryRepository.save(any(InventoryItem.class))).thenAnswer(call -> call.getArgument(0));

        StockResponse response = service.setStock("NEW", new StockUpdateRequest(7));

        assertThat(response.availableQuantity()).isEqualTo(7);
    }

    @Test
    void confirmSellsTheHeldStockOnlyOnce() {
        Reservation reservation = stored();
        when(inventoryRepository.confirmStock("SKU-1", 2, NOW)).thenReturn(1);

        service.confirm(reservation.getId());

        assertThat(service.confirm(reservation.getId()).status()).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void releasedReservationCannotBeConfirmed() {
        Reservation reservation = stored();
        reservation.markReleased();

        assertThatThrownBy(() -> service.confirm(reservation.getId()))
                .isInstanceOf(InvalidReservationStateException.class);
    }

    @Test
    void confirmFailsLoudlyWhenHeldStockIsMissing() {
        Reservation reservation = stored();
        when(inventoryRepository.confirmStock("SKU-1", 2, NOW)).thenReturn(0);

        assertThatThrownBy(() -> service.confirm(reservation.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void releaseFailsLoudlyWhenHeldStockIsMissing() {
        Reservation reservation = stored();
        when(inventoryRepository.releaseStock("SKU-1", 2, NOW)).thenReturn(0);

        assertThatThrownBy(() -> service.release(reservation.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unknownReservationIsNotFound() {
        when(reservationRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirm("missing")).isInstanceOf(ReservationNotFoundException.class);
    }

    @Test
    void expiredReservationsGiveTheirStockBack() {
        Reservation reservation = new Reservation("SKU-1", 2, "order-1", NOW.minusSeconds(900), NOW.minusSeconds(300));
        when(reservationRepository.findByStatusAndExpiresAtBefore(ReservationStatus.RESERVED, NOW))
                .thenReturn(List.of(reservation));
        when(inventoryRepository.releaseStock("SKU-1", 2, NOW)).thenReturn(1);

        assertThat(service.expireReservations()).isEqualTo(1);
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
    }
}
