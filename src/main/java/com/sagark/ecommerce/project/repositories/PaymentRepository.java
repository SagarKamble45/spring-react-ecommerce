package com.sagark.ecommerce.project.repositories;

import com.sagark.ecommerce.project.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    boolean existsByPgNameAndPgPaymentId(
            String pgName,
            String pgPaymentId
    );
}
