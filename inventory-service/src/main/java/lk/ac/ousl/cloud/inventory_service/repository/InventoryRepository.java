package lk.ac.ousl.cloud.inventory_service.repository;

import lk.ac.ousl.cloud.inventory_service.model.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findBySku(String sku);

    /**
     * THE anti-overselling query.
     * Check and decrement happen in ONE atomic SQL statement:
     *   UPDATE ... SET available = available - qty WHERE sku = ? AND available >= qty
     * The database locks the row, so two buyers can never both take the last item.
     * Returns 1 if stock was reserved, 0 if there was not enough (or the SKU is unknown).
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            update InventoryItem i
               set i.availableQuantity = i.availableQuantity - :qty,
                   i.reservedQuantity  = i.reservedQuantity + :qty,
                   i.updatedAt = :now
             where i.sku = :sku
               and i.availableQuantity >= :qty
            """)
    int reserveStock(@Param("sku") String sku, @Param("qty") int qty, @Param("now") Instant now);

    /** Reservation confirmed: held stock becomes sold. */
    @Modifying(flushAutomatically = true)
    @Query("""
            update InventoryItem i
               set i.reservedQuantity = i.reservedQuantity - :qty,
                   i.updatedAt = :now
             where i.sku = :sku
               and i.reservedQuantity >= :qty
            """)
    int confirmStock(@Param("sku") String sku, @Param("qty") int qty, @Param("now") Instant now);

    /** Reservation released or expired: held stock goes back on sale. */
    @Modifying(flushAutomatically = true)
    @Query("""
            update InventoryItem i
               set i.availableQuantity = i.availableQuantity + :qty,
                   i.reservedQuantity  = i.reservedQuantity - :qty,
                   i.updatedAt = :now
             where i.sku = :sku
               and i.reservedQuantity >= :qty
            """)
    int releaseStock(@Param("sku") String sku, @Param("qty") int qty, @Param("now") Instant now);
}
