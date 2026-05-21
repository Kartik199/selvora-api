package com.selvora.domain.investment;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "assets", indexes = {
        @Index(name = "idx_asset_owner_id", columnList = "owner_id"),
        @Index(name = "idx_asset_type", columnList = "type")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(length = 50)
    private String symbol;

    @Column(length = 20)
    private String isin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssetType type;

    @Column(length = 20)
    private String mfSchemeCode;

    @Column(length = 500)
    private String description;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public enum AssetType {
        MUTUAL_FUND("Mutual Fund"),
        EQUITY("Equity"),
        ETF("ETF"),
        GOLD("Gold"),
        FIXED_DEPOSIT("Fixed Deposit"),
        RECURRING_DEPOSIT("Recurring Deposit"),
        NPS("National Pension System"),
        GOVERNMENT_SCHEME("Government Scheme");

        private final String displayName;

        AssetType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
