package com.hrapp.entity;

import com.hrapp.enums.AdvanceInstallmentStatus;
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
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "advance_installments",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_adv_inst_no", columnNames = {"advance_id", "installment_no"}),
                @UniqueConstraint(name = "uq_adv_inst_month", columnNames = {"advance_id", "year", "month"})
        },
        indexes = {
                @Index(name = "idx_adv_inst_advance_id", columnList = "advance_id"),
                @Index(name = "idx_adv_inst_user_month", columnList = "status, year, month, advance_id"),
                @Index(name = "idx_adv_inst_salary_payment_id", columnList = "salary_payment_id")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdvanceInstallment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "advance_id", nullable = false)
    private Advance advance;

    @Column(name = "installment_no", nullable = false)
    private Integer installmentNo;

    @Column(name = "month", nullable = false)
    private Integer month;

    @Column(name = "year", nullable = false)
    private Integer year;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private AdvanceInstallmentStatus status = AdvanceInstallmentStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salary_payment_id")
    private SalaryPayment salaryPayment;

    @Column(name = "deducted_at")
    private LocalDateTime deductedAt;
}
