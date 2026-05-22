package com.selvora.domain.goal;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "goal_asset_links", indexes = {
        @Index(name = "idx_goal_link_goal_id", columnList = "goal_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GoalAssetLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "goal_id", nullable = false)
    private Goal goal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private LinkedType linkedType;

    @Column(nullable = false)
    private Long linkedId;

    @Column(length = 500)
    private String notes;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public enum LinkedType {
        ASSET, ACCOUNT
    }
}
