package com.hrapp.entity;

import com.hrapp.enums.AdvanceStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "advances", indexes = {
        @Index(name = "idx_advance_recovery", columnList = "user_id, status, is_recovered")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Advance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "reason", columnDefinition = "text")
    private String reason;

    /** Set on reject/cancel; original {@link #reason} is preserved. */
    @Column(name = "reject_reason", columnDefinition = "text")
    private String rejectReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private AdvanceStatus status = AdvanceStatus.PENDING;

    @Column(name = "deduct_from_month")
    private Integer deductFromMonth;

    @Column(name = "deduct_from_year")
    private Integer deductFromYear;

    /**
     * Equal installment count chosen on approve ({@code 3..6}).
     * {@code null} means legacy one-shot recovery.
     */
    @Column(name = "installment_count")
    private Integer installmentCount;

    /** Remaining unrecovered amount for installment advances; null for legacy. */
    @Column(name = "remaining_amount", precision = 10, scale = 2)
    private BigDecimal remainingAmount;

    @Column(name = "is_recovered", nullable = false)
    @Builder.Default
    private Boolean isRecovered = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    private User approvedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "actioned_at")
    private LocalDateTime actionedAt;
}
