package com.hrapp.service;

import com.hrapp.constant.CommonConstants;
import com.hrapp.dto.request.ActionAdvanceRequest;
import com.hrapp.dto.request.AdvanceRequest;
import com.hrapp.dto.response.AdvanceInstallmentResponse;
import com.hrapp.dto.response.AdvanceResponse;
import com.hrapp.dto.response.PageResponse;
import com.hrapp.entity.Advance;
import com.hrapp.entity.AdvanceInstallment;
import com.hrapp.entity.SalaryStructure;
import com.hrapp.entity.User;
import com.hrapp.enums.AdvanceInstallmentStatus;
import com.hrapp.enums.AdvanceStatus;
import com.hrapp.exception.BadRequestException;
import com.hrapp.exception.ConflictException;
import com.hrapp.exception.ResourceNotFoundException;
import com.hrapp.exception.UnauthorizedException;
import com.hrapp.repository.AdvanceInstallmentRepository;
import com.hrapp.repository.AdvanceJdbcRepository;
import com.hrapp.repository.AdvanceRepository;
import com.hrapp.repository.AdvanceRow;
import com.hrapp.repository.SalaryStructureRepository;
import com.hrapp.repository.UserRepository;
import com.hrapp.security.SecurityUtil;
import com.hrapp.util.AppTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Salary-advance workflow: employees request, ADMIN/HR approve or reject,
 * employees can cancel while still PENDING. New approvals create an equal
 * installment schedule. List reads use {@link AdvanceJdbcRepository}; writes
 * stay on JPA.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdvanceService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final String CANCEL_REASON = "Cancelled by employee";
    private static final Set<Integer> ALLOWED_INSTALLMENT_COUNTS = Set.of(3, 4, 5, 6);

    private final AdvanceRepository advanceRepository;
    private final AdvanceInstallmentRepository advanceInstallmentRepository;
    private final AdvanceJdbcRepository advanceJdbcRepository;
    private final SalaryStructureRepository salaryStructureRepository;
    private final UserRepository userRepository;

    @Transactional
    public AdvanceResponse requestAdvance(AdvanceRequest request) {
        Long userId = requireCallerUserId();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_USER_NOT_FOUND));

        boolean hasPending = !advanceRepository
                .findByUserIdAndStatus(userId, AdvanceStatus.PENDING)
                .isEmpty();
        if (hasPending) {
            throw new ConflictException(CommonConstants.ERR_PENDING_ADVANCE_EXISTS);
        }

        Advance advance = Advance.builder()
                .user(user)
                .amount(request.getAmount())
                .reason(request.getReason())
                .status(AdvanceStatus.PENDING)
                .isRecovered(false)
                .build();
        advance = advanceRepository.save(advance);
        log.info("Advance requested id={} user={} amount={}",
                advance.getId(), userId, request.getAmount());
        return toAdvanceResponse(advance, List.of());
    }

    @Transactional(readOnly = true)
    public List<AdvanceResponse> getMyAdvances() {
        Long userId = requireCallerUserId();
        return mapRowsWithInstallments(advanceJdbcRepository.getAdvancesByUser(userId));
    }

    @Transactional(readOnly = true)
    public AdvanceResponse getAdvanceById(Long id) {
        Advance advance = advanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_ADVANCE_NOT_FOUND));

        Long callerId = requireCallerUserId();
        boolean isOwner = advance.getUser().getId().equals(callerId);
        if (!isOwner) {
            if (!SecurityUtil.hasRole("ADMIN") && !SecurityUtil.hasRole("HR")) {
                throw new UnauthorizedException(CommonConstants.MSG_ACCESS_DENIED);
            }
            Long companyId = requireCallerCompanyId();
            ensureEmployeeBelongsToCallerCompany(advance.getUser(), companyId);
        }

        List<AdvanceInstallment> installments =
                advanceInstallmentRepository.findByAdvanceIdOrderByInstallmentNoAsc(advance.getId());
        return toAdvanceResponse(advance, installments);
    }

    @Transactional
    public AdvanceResponse cancelAdvance(Long id) {
        Long userId = requireCallerUserId();
        Advance advance = advanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_ADVANCE_NOT_FOUND));
        if (!advance.getUser().getId().equals(userId)) {
            log.warn("Advance cancel blocked — caller={} target user={}", userId, advance.getUser().getId());
            throw new UnauthorizedException(CommonConstants.ERR_CANCEL_OWN_ADVANCES_ONLY);
        }
        if (advance.getStatus() != AdvanceStatus.PENDING) {
            throw new BadRequestException(CommonConstants.ERR_ONLY_PENDING_ADVANCE_CANCEL);
        }

        advance.setStatus(AdvanceStatus.REJECTED);
        advance.setRejectReason(CANCEL_REASON);
        advance.setActionedAt(AppTime.now());
        advance = advanceRepository.save(advance);
        log.info("Advance id={} cancelled by user={}", id, userId);
        return toAdvanceResponse(advance, List.of());
    }

    @Transactional(readOnly = true)
    public PageResponse<AdvanceResponse> getPendingAdvances(int page, int size) {
        validateAdvanceListPage(page, size);
        Long companyId = requireCallerCompanyId();
        Long callerId = requireCallerUserId();
        long offset = (long) page * size;
        List<AdvanceRow> rows = advanceJdbcRepository
                .getPendingAdvancesByCompanyExcludingUser(companyId, callerId, size, offset);
        long total = advanceJdbcRepository
                .getPendingAdvancesByCompanyExcludingUserCount(companyId, callerId);
        List<AdvanceResponse> content = mapRowsWithInstallments(rows);
        return PageResponse.of(content, page, size, total);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdvanceResponse> getCompanyAdvances(
            AdvanceStatus status, Long employeeId, int page, int size) {
        validateAdvanceListPage(page, size);
        Long companyId = requireCallerCompanyId();
        String statusName = status != null ? status.name() : null;
        long offset = (long) page * size;
        List<AdvanceRow> rows = advanceJdbcRepository
                .getCompanyAdvancesFiltered(companyId, statusName, employeeId, size, offset);
        long total = advanceJdbcRepository
                .getCompanyAdvancesFilteredCount(companyId, statusName, employeeId);
        List<AdvanceResponse> content = mapRowsWithInstallments(rows);
        return PageResponse.of(content, page, size, total);
    }

    @Transactional
    public AdvanceResponse actionAdvance(Long id, ActionAdvanceRequest request) {
        Long companyId = requireCallerCompanyId();
        Long actionerId = requireCallerUserId();

        Advance advance = advanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_ADVANCE_NOT_FOUND));
        ensureEmployeeBelongsToCallerCompany(advance.getUser(), companyId);

        if (advance.getUser().getId().equals(actionerId)) {
            throw new BadRequestException(CommonConstants.ERR_CANNOT_ACTION_OWN_ADVANCE);
        }

        if (advance.getStatus() != AdvanceStatus.PENDING) {
            throw new BadRequestException(CommonConstants.ERR_ADVANCE_NOT_PENDING);
        }
        if (request.getStatus() != AdvanceStatus.APPROVED
                && request.getStatus() != AdvanceStatus.REJECTED) {
            throw new BadRequestException(CommonConstants.ERR_STATUS_APPROVED_OR_REJECTED);
        }

        List<AdvanceInstallment> createdInstallments = List.of();
        if (request.getStatus() == AdvanceStatus.APPROVED) {
            if (request.getDeductFromMonth() == null) {
                throw new BadRequestException(CommonConstants.ERR_DEDUCT_MONTH_REQUIRED);
            }
            if (request.getDeductFromYear() == null) {
                throw new BadRequestException(CommonConstants.ERR_DEDUCT_YEAR_REQUIRED);
            }
            if (request.getInstallmentCount() == null) {
                throw new BadRequestException(CommonConstants.ERR_INSTALLMENT_COUNT_REQUIRED);
            }
            if (!ALLOWED_INSTALLMENT_COUNTS.contains(request.getInstallmentCount())) {
                throw new BadRequestException(CommonConstants.ERR_INSTALLMENT_COUNT_RANGE);
            }

            User actioner = userRepository.findById(actionerId)
                    .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_APPROVING_USER_NOT_FOUND));

            createdInstallments = createInstallmentSchedule(
                    advance,
                    request.getDeductFromMonth(),
                    request.getDeductFromYear(),
                    request.getInstallmentCount());

            advance.setDeductFromMonth(request.getDeductFromMonth());
            advance.setDeductFromYear(request.getDeductFromYear());
            advance.setInstallmentCount(request.getInstallmentCount());
            advance.setRemainingAmount(advance.getAmount());
            advance.setApprovedBy(actioner);
        } else {
            if (request.getRejectReason() == null || request.getRejectReason().isBlank()) {
                throw new BadRequestException(CommonConstants.ERR_REJECT_REASON_ADVANCE_REQUIRED);
            }
            advance.setRejectReason(request.getRejectReason());
        }

        advance.setStatus(request.getStatus());
        advance.setActionedAt(AppTime.now());
        advance = advanceRepository.save(advance);
        log.info("Advance id={} {} by user={} installments={}",
                id, request.getStatus(), actionerId, createdInstallments.size());
        return toAdvanceResponse(advance, createdInstallments);
    }

    /**
     * Builds equal installments (remainder on last), validates against monthly
     * package, and persists PENDING rows.
     */
    private List<AdvanceInstallment> createInstallmentSchedule(
            Advance advance, int startMonth, int startYear, int installmentCount) {
        User employee = advance.getUser();
        LocalDate asOf = YearMonth.of(startYear, startMonth).atEndOfMonth();
        SalaryStructure structure = salaryStructureRepository
                .findFirstByUserIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                        employee.getId(), asOf)
                .orElseThrow(() -> new BadRequestException(
                        CommonConstants.ERR_SALARY_STRUCTURE_REQUIRED_FOR_ADVANCE));

        BigDecimal monthlyPackage = nullSafe(structure.getBasic())
                .add(nullSafe(structure.getHra()))
                .add(nullSafe(structure.getAllowances()))
                .setScale(2, RoundingMode.HALF_UP);

        List<BigDecimal> amounts = splitEqualInstallments(advance.getAmount(), installmentCount);
        BigDecimal maxInstallment = amounts.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        if (maxInstallment.compareTo(monthlyPackage) > 0) {
            throw new BadRequestException(CommonConstants.ERR_INSTALLMENT_EXCEEDS_SALARY);
        }

        YearMonth cursor = YearMonth.of(startYear, startMonth);
        List<AdvanceInstallment> rows = new ArrayList<>(installmentCount);
        for (int i = 0; i < installmentCount; i++) {
            rows.add(AdvanceInstallment.builder()
                    .advance(advance)
                    .installmentNo(i + 1)
                    .month(cursor.getMonthValue())
                    .year(cursor.getYear())
                    .amount(amounts.get(i))
                    .status(AdvanceInstallmentStatus.PENDING)
                    .build());
            cursor = cursor.plusMonths(1);
        }
        return advanceInstallmentRepository.saveAll(rows);
    }

    /**
     * First {@code n-1} installments use floor-to-paisa equal share; last gets
     * the remainder so the sum equals {@code total} exactly.
     */
    static List<BigDecimal> splitEqualInstallments(BigDecimal total, int n) {
        if (n < 1) {
            throw new IllegalArgumentException("n must be >= 1");
        }
        BigDecimal amount = total.setScale(2, RoundingMode.HALF_UP);
        BigDecimal equal = amount.divide(BigDecimal.valueOf(n), 2, RoundingMode.DOWN);
        List<BigDecimal> parts = new ArrayList<>(n);
        BigDecimal allocated = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (int i = 0; i < n - 1; i++) {
            parts.add(equal);
            allocated = allocated.add(equal);
        }
        parts.add(amount.subtract(allocated));
        return parts;
    }

    private List<AdvanceResponse> mapRowsWithInstallments(List<AdvanceRow> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        List<Long> ids = rows.stream().map(AdvanceRow::id).toList();
        Map<Long, List<AdvanceInstallment>> byAdvance = advanceInstallmentRepository
                .findByAdvanceIdInOrderByInstallmentNoAsc(ids)
                .stream()
                .collect(Collectors.groupingBy(i -> i.getAdvance().getId()));
        return rows.stream()
                .map(row -> toAdvanceResponse(row, byAdvance.getOrDefault(row.id(), List.of())))
                .toList();
    }

    private Long requireCallerUserId() {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException(CommonConstants.ERR_NOT_AUTHENTICATED);
        }
        return userId;
    }

    private Long requireCallerCompanyId() {
        Long companyId = SecurityUtil.getCurrentUserCompanyId();
        if (companyId == null) {
            throw new BadRequestException(CommonConstants.ERR_NOT_BOUND_TO_COMPANY);
        }
        return companyId;
    }

    private void ensureEmployeeBelongsToCallerCompany(User user, Long callerCompanyId) {
        Long userCompanyId = user.getCompany() != null ? user.getCompany().getId() : null;
        if (!callerCompanyId.equals(userCompanyId)) {
            log.warn("Cross-company advance access blocked — caller={} target={}",
                    callerCompanyId, userCompanyId);
            throw new UnauthorizedException(CommonConstants.ERR_EMPLOYEE_NOT_IN_YOUR_COMPANY);
        }
    }

    private static void validateAdvanceListPage(int page, int size) {
        if (page < 0) {
            throw new BadRequestException(CommonConstants.ERR_PAGE_MUST_BE_ZERO_OR_GREATER);
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException(CommonConstants.pageSizeOutOfRange(MAX_PAGE_SIZE));
        }
    }

    private AdvanceResponse toAdvanceResponse(Advance advance, List<AdvanceInstallment> installments) {
        User user = advance.getUser();
        User approver = advance.getApprovedBy();
        List<AdvanceInstallmentResponse> installmentDtos = installments == null
                ? List.of()
                : installments.stream().map(this::toInstallmentResponse).toList();
        int remainingInstallments = (int) installmentDtos.stream()
                .filter(i -> AdvanceInstallmentStatus.PENDING.name().equals(i.getStatus()))
                .count();
        return AdvanceResponse.builder()
                .id(advance.getId())
                .userId(user != null ? user.getId() : null)
                .fullName(user != null ? user.getFullName() : null)
                .empCode(user != null ? user.getEmpCode() : null)
                .amount(advance.getAmount())
                .reason(advance.getReason())
                .rejectReason(advance.getRejectReason())
                .status(advance.getStatus() != null ? advance.getStatus().name() : null)
                .deductFromMonth(advance.getDeductFromMonth())
                .deductFromYear(advance.getDeductFromYear())
                .installmentCount(advance.getInstallmentCount())
                .remainingAmount(advance.getRemainingAmount())
                .remainingInstallments(advance.getInstallmentCount() != null ? remainingInstallments : null)
                .isRecovered(advance.getIsRecovered())
                .approvedByName(approver != null ? approver.getFullName() : null)
                .createdAt(advance.getCreatedAt())
                .actionedAt(advance.getActionedAt())
                .installments(installmentDtos)
                .build();
    }

    private AdvanceResponse toAdvanceResponse(AdvanceRow row, List<AdvanceInstallment> installments) {
        List<AdvanceInstallmentResponse> installmentDtos = installments == null
                ? Collections.emptyList()
                : installments.stream().map(this::toInstallmentResponse).toList();
        Integer remainingInstallments = null;
        if (row.installmentCount() != null) {
            remainingInstallments = (int) installmentDtos.stream()
                    .filter(i -> AdvanceInstallmentStatus.PENDING.name().equals(i.getStatus()))
                    .count();
        }
        return AdvanceResponse.builder()
                .id(row.id())
                .userId(row.userId())
                .fullName(row.fullName())
                .empCode(row.empCode())
                .amount(row.amount())
                .reason(row.reason())
                .rejectReason(row.rejectReason())
                .status(row.status())
                .deductFromMonth(row.deductFromMonth())
                .deductFromYear(row.deductFromYear())
                .installmentCount(row.installmentCount())
                .remainingAmount(row.remainingAmount())
                .remainingInstallments(remainingInstallments)
                .isRecovered(row.isRecovered())
                .approvedByName(row.approvedByName())
                .createdAt(row.createdAt())
                .actionedAt(row.actionedAt())
                .installments(installmentDtos)
                .build();
    }

    private AdvanceInstallmentResponse toInstallmentResponse(AdvanceInstallment installment) {
        return AdvanceInstallmentResponse.builder()
                .id(installment.getId())
                .installmentNo(installment.getInstallmentNo())
                .month(installment.getMonth())
                .year(installment.getYear())
                .amount(installment.getAmount())
                .status(installment.getStatus() != null ? installment.getStatus().name() : null)
                .deductedAt(installment.getDeductedAt())
                .build();
    }

    private static BigDecimal nullSafe(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
