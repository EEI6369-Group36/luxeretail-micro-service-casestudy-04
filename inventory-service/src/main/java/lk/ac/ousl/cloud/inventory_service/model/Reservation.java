package lk.ac.ousl.cloud.inventory_service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

/**
 * A temporary hold on stock for one order line.
 * (orderRef, sku) is unique, so a retried request cannot reserve twice.
 */
@Entity
@Table(name = "reservations",
        uniqueConstraints = @UniqueConstraint(columnNames = {"order_ref", "sku"}))
public class Reservation implements Persistable<String> {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 64)
    private String sku;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "order_ref", nullable = false, length = 64)
    private String orderRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReservationStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    /** The id is created in Java, so tell Spring Data when the row is new (avoids an extra SELECT). */
    @Transient
    private boolean isNew = true;

    protected Reservation() {
        // required by JPA
    }

    public Reservation(String sku, int quantity, String orderRef, Instant now, Instant expiresAt) {
        this.id = UUID.randomUUID().toString();
        this.sku = sku;
        this.quantity = quantity;
        this.orderRef = orderRef;
        this.status = ReservationStatus.RESERVED;
        this.createdAt = now;
        this.expiresAt = expiresAt;
    }

    @PostLoad
    @PostPersist
    void markNotNew() { isNew = false; }

    @Override
    public boolean isNew() { return isNew; }

    public void markConfirmed() { status = ReservationStatus.CONFIRMED; }
    public void markReleased() { status = ReservationStatus.RELEASED; }
    public void markExpired() { status = ReservationStatus.EXPIRED; }

    public boolean isActive() { return status == ReservationStatus.RESERVED; }

    @Override
    public String getId() { return id; }
    public String getSku() { return sku; }
    public int getQuantity() { return quantity; }
    public String getOrderRef() { return orderRef; }
    public ReservationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
}
