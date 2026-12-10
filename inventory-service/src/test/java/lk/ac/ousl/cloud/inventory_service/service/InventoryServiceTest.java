package lk.ac.ousl.cloud.inventory_service.service;

import lk.ac.ousl.cloud.inventory_service.dto.ReservationRequest;
import lk.ac.ousl.cloud.inventory_service.dto.ReservationResponse;
import lk.ac.ousl.cloud.inventory_service.exception.InsufficientStockException;
import lk.ac.ousl.cloud.inventory_service.exception.InvalidReservationStateException;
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
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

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

    @Test
    void reserveSucceedsAndSetsExpiry() {
        when(reservationRepository.findByOrderRefAndSku("order-1", "SKU-1")).thenReturn(Optional.empty());
        when(inventoryRepository.reserveStock("SKU-1", 2, NOW)).thenReturn(1);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(call -> call.getArgument(0));

        ReservationResponse response = service.reserve(new ReservationRequest("SKU-1", 2, "order-1"));

        assertThat(response.status()).isEqualTo(ReservationStatus.RESERVED);
        assertThat(response.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(10)));
    }

    @Test
    void reserveWhenSoldOutThrowsInsufficientStock() {
        when(reservationRepository.findByOrderRefAndSku("order-1", "SKU-1")).thenReturn(Optional.empty());
        when(inventoryRepository.reserveStock("SKU-1", 3, NOW)).thenReturn(0);
        when(inventoryRepository.findBySku("SKU-1")).thenReturn(Optional.of(new InventoryItem("SKU-1", 1)));

        assertThatThrownBy(() -> service.reserve(new ReservationRequest("SKU-1", 3, "order-1")))
                .isInstanceOf(InsufficientStockException.class);
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void reserveUnknownSkuThrowsNotFound() {
        when(reservationRepository.findByOrderRefAndSku("order-1", "NOPE")).thenReturn(Optional.empty());
        when(inventoryRepository.reserveStock("NOPE", 1, NOW)).thenReturn(0);
        when(inventoryRepository.findBySku("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reserve(new ReservationRequest("NOPE", 1, "order-1")))
                .isInstanceOf(SkuNotFoundException.class);
    }

    @Test
    void retriedReservationIsIdempotent() {
        Reservation existing = new Reservation("SKU-1", 1, "order-1", NOW, NOW.plusSeconds(600));
        when(reservationRepository.findByOrderRefAndSku("order-1", "SKU-1")).thenReturn(Optional.of(existing));

        ReservationResponse response = service.reserve(new ReservationRequest("SKU-1", 1, "order-1"));

        assertThat(response.reservationId()).isEqualTo(existing.getId());
        verify(inventoryRepository, never()).reserveStock(anyString(), anyInt(), any());
    }

    @Test
    void releaseReturnsStockOnlyOnce() {
        Reservation reservation = new Reservation("SKU-1", 2, "order-1", NOW, NOW.plusSeconds(600));
        when(reservationRepository.findById(reservation.getId())).thenReturn(Optional.of(reservation));
        when(inventoryRepository.releaseStock("SKU-1", 2, NOW)).thenReturn(1);

        service.release(reservation.getId());
        ReservationResponse second = service.release(reservation.getId());   // retried compensation

        assertThat(second.status()).isEqualTo(ReservationStatus.RELEASED);
        verify(inventoryRepository).releaseStock(eq("SKU-1"), eq(2), eq(NOW)); // called exactly once
    }

    @Test
    void confirmedReservationCannotBeReleased() {
        Reservation reservation = new Reservation("SKU-1", 1, "order-1", NOW, NOW.plusSeconds(600));
        reservation.markConfirmed();
        when(reservationRepository.findById(reservation.getId())).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> service.release(reservation.getId()))
                .isInstanceOf(InvalidReservationStateException.class);
    }
}
