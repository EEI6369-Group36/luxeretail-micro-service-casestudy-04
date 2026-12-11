package lk.ac.ousl.cloud.order_service.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Named CustomerOrder because ORDER is an SQL keyword. Stored in the "orders" table. */
@Entity
@Table(name = "orders")
public class CustomerOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Public reference shown to the customer and sent to Inventory as the idempotency key. */
    @Column(nullable = false, unique = true, length = 32)
    private String orderRef;

    @Column(nullable = false)
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private OrderStatus status;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    private String failureReason;

    @Column(nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "customerOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected CustomerOrder() {
        // required by JPA
    }

    public CustomerOrder(String orderRef, String customerEmail, Instant createdAt) {
        this.orderRef = orderRef;
        this.customerEmail = customerEmail;
        this.createdAt = createdAt;
    }

    public void addItem(OrderItem item) {
        item.setCustomerOrder(this);
        items.add(item);
        totalAmount = totalAmount.add(item.lineTotal());
    }

    public void confirm() {
        status = OrderStatus.CONFIRMED;
        failureReason = null;
    }

    public void reject(String reason) {
        status = OrderStatus.REJECTED;
        failureReason = reason;
    }

    public Long getId() { return id; }
    public String getOrderRef() { return orderRef; }
    public String getCustomerEmail() { return customerEmail; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public List<OrderItem> getItems() { return items; }
}
