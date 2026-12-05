package com.sagark.ecommerce.project.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_provider_payment_id",
                        columnNames = {"pg_name", "pg_payment_id"}
                )
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    @OneToOne(mappedBy = "payment",
            cascade = {CascadeType.PERSIST,CascadeType.MERGE} )
    private Order order;

    @NotBlank
    @Size(min = 4,
            message = "payment method must contain at least 4 characters")
    private String paymentMethod;

    @Column(name = "pg_payment_id")
    private String pgPaymentId;

    @Column(name = "pg_status")
    private String pgStatus;

    private String pgResponseMessage;
    @Column(name = "pg_name")
    private String pgName;

    public Payment(
            String paymentMethod,
            String pgPaymentId,
            String pgStatus,
            String pgResponseMessage,
            String pgName
    ){
        this.paymentMethod=paymentMethod;
        this.pgPaymentId=pgPaymentId;
        this.pgStatus = pgStatus;
        this.pgName=pgName;
        this.pgResponseMessage=pgResponseMessage;
    }
}
