package lk.ac.ousl.cloud.order_service.repository;

import lk.ac.ousl.cloud.order_service.model.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    Optional<CustomerOrder> findByOrderRef(String orderRef);

    List<CustomerOrder> findTop50ByOrderByCreatedAtDesc();
}
