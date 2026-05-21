package com.selvora.domain.investment;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "investment_lots", indexes = {
        @Index(name = "idx_lot_owner_id", columnList = "owner_id"),
        @Index(name = "idx_lot_asset_id", columnList = "asset_id"),
        @Index(name = "idx_lot_type", columnList = "lot_type")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvestmentLot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ownerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @Enumerated(EnumType.STRING)
    @Column(name = "lot_type", nullable = false)
    private LotType lotType;

    @Column(nullable = false, precision = 19, scale = 6)
    private BigDecimal units;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal costPerUnit;

    @Column(nullable = false)
    private LocalDate acquisitionDate;

    @Column
    private Long transactionId;

    @Column(length = 500)
    private String notes;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public enum LotType {
        BUY("Buy"),
        SELL("Sell");

        private final String displayName;

        LotType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
