package com.hrapp.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdvanceInstallmentResponse {

    private Long id;
    private Integer installmentNo;
    private Integer month;
    private Integer year;
    private BigDecimal amount;
    private String status;
    private LocalDateTime deductedAt;
}
