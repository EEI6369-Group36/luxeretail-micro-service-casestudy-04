package lk.ac.ousl.cloud.inventory_service.controller;

import jakarta.validation.Valid;
import lk.ac.ousl.cloud.inventory_service.dto.ReservationRequest;
import lk.ac.ousl.cloud.inventory_service.dto.ReservationResponse;
import lk.ac.ousl.cloud.inventory_service.dto.StockResponse;
import lk.ac.ousl.cloud.inventory_service.dto.StockUpdateRequest;
import lk.ac.ousl.cloud.inventory_service.service.InventoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    /** GET /api/inventory - all stock levels */
    @GetMapping
    public List<StockResponse> list() {
        return service.listStock();
    }

    /** GET /api/inventory/{sku} - public, read-only stock check */
    @GetMapping("/{sku}")
    public StockResponse get(@PathVariable String sku) {
        return service.getStock(sku);
    }

    /** PUT /api/inventory/{sku} - admin sets sellable quantity (creates the record if new) */
    @PutMapping("/{sku}")
    public StockResponse setStock(@PathVariable String sku, @Valid @RequestBody StockUpdateRequest request) {
        return service.setStock(sku, request);
    }

    /** POST /api/inventory/reservations - internal, called by Order Service */
    @PostMapping("/reservations")
    public ResponseEntity<ReservationResponse> reserve(@Valid @RequestBody ReservationRequest request) {
        ReservationResponse reservation = service.reserve(request);
        return ResponseEntity
                .created(URI.create("/api/inventory/reservations/" + reservation.reservationId()))
                .body(reservation);
    }

    /** POST /api/inventory/reservations/{id}/confirm - internal, order completed */
    @PostMapping("/reservations/{id}/confirm")
    public ReservationResponse confirm(@PathVariable String id) {
        return service.confirm(id);
    }

    /** POST /api/inventory/reservations/{id}/release - internal, compensation when an order fails */
    @PostMapping("/reservations/{id}/release")
    public ReservationResponse release(@PathVariable String id) {
        return service.release(id);
    }
}
