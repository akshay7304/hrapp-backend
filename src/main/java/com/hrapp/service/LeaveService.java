package com.hrapp.service;

import com.hrapp.constant.CommonConstants;

import com.hrapp.util.AppTime;

import com.hrapp.dto.request.ActionLeaveRequest;
import com.hrapp.dto.request.ApplyLeaveRequest;
import com.hrapp.dto.response.LeaveBalanceResponse;
import com.hrapp.dto.response.LeaveRequestResponse;
import com.hrapp.dto.response.PageResponse;
import com.hrapp.entity.Attendance;
import com.hrapp.entity.CompanySettings;
import com.hrapp.entity.Holiday;
import com.hrapp.entity.LeaveBalance;
import com.hrapp.entity.LeaveRequest;
import com.hrapp.entity.LeaveType;
import com.hrapp.entity.User;
import com.hrapp.enums.AttendanceSource;
import com.hrapp.enums.AttendanceStatus;
import com.hrapp.enums.LeaveCountType;
import com.hrapp.enums.LeaveRequestStatus;
import com.hrapp.exception.BadRequestException;
import com.hrapp.exception.ConflictException;
import com.hrapp.exception.ResourceNotFoundException;
import com.hrapp.exception.UnauthorizedException;
import com.hrapp.repository.AttendanceRepository;
import com.hrapp.repository.CompanySettingsRepository;
import com.hrapp.repository.HolidayRepository;
import com.hrapp.repository.LeaveBalanceRepository;
import com.hrapp.repository.LeaveJdbcRepository;
import com.hrapp.repository.LeaveRequestRepository;
import com.hrapp.repository.LeaveRequestRow;
import com.hrapp.repository.LeaveTypeRepository;
import com.hrapp.repository.UserRepository;
import com.hrapp.security.SecurityUtil;
import com.hrapp.util.WeekOffSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * End-to-end leave management:
 * <ul>
 *   <li>seed annual balances on employee create / year rollover,</li>
 *   <li>apply / approve / reject / cancel leaves with balance accounting,</li>
 *   <li>auto-mirror approved leaves into the {@code attendance} table.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LeaveService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final List<LeaveRequestStatus> ACTIVE_LEAVE_STATUSES =
            List.of(LeaveRequestStatus.PENDING, LeaveRequestStatus.APPROVED);

    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveJdbcRepository leaveJdbcRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final UserRepository userRepository;
    private final AttendanceRepository attendanceRepository;
    private final CompanySettingsRepository companySettingsRepository;
    private final HolidayRepository holidayRepository;

    // ============================================================
    //  Balance initialization
    // ============================================================

    /**
     * Low-level balance seeder. Caller is responsible for any company / role
     * authorization — by the time we reach here we trust that {@code user} is
     * legitimately in scope for the caller. Idempotent: skips leave types
     * that already have a balance row for the current year.
     */
    @Transactional
    public List<LeaveBalanceResponse> initializeLeaveBalancesForEmployee(User user) {
        Long userId = user.getId();
        if (user.getCompany() == null) {
            log.warn("Skipping leave-balance init — user {} has no company", userId);
            return List.of();
        }
        Long companyId = user.getCompany().getId();
        int year = AppTime.today().getYear();

        List<LeaveType> leaveTypes = leaveTypeRepository.findByCompanyId(companyId);
        for (LeaveType leaveType : leaveTypes) {
            boolean exists = leaveBalanceRepository
                    .findByUserIdAndLeaveTypeIdAndYear(userId, leaveType.getId(), year)
                    .isPresent();
            if (exists) {
                continue;
            }
            BigDecimal quota = prorateAnnualQuota(
                    leaveType.getAnnualQuota(), user.getJoiningDate(), year);
            LeaveBalance balance = LeaveBalance.builder()
                    .user(user)
                    .leaveType(leaveType)
                    .year(year)
                    .totalDays(quota)
                    .usedDays(BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP))
                    .remainingDays(quota)
                    .build();
            leaveBalanceRepository.save(balance);
        }
        log.info("Initialized {} leave balances for user={} year={}", leaveTypes.size(), userId, year);
        return leaveBalanceRepository.findByUserIdAndYear(userId, year).stream()
                .map(this::toBalanceResponse)
                .toList();
    }

    /**
     * Manual re-initialization entry point for ADMIN / HR. Loads and
     * validates the target employee (strict same-company check, no
     * SUPERADMIN bypass) before delegating to
     * {@link #initializeLeaveBalancesForEmployee(User)}.
     */
    @Transactional
    public List<LeaveBalanceResponse> initializeLeaveBalancesManually(Long userId) {
        Long callerCompanyId = requireCallerCompanyId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_EMPLOYEE_NOT_FOUND));
        ensureSameCompany(user, callerCompanyId);
        return initializeLeaveBalancesForEmployee(user);
    }

    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> getMyLeaveBalances(Integer year) {
        Long userId = requireCallerUserId();
        return leaveBalanceRepository.findByUserIdAndYear(userId, year).stream()
                .map(this::toBalanceResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> getEmployeeLeaveBalances(Long employeeId, Integer year) {
        Long companyId = requireCallerCompanyId();
        User employee = userRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_EMPLOYEE_NOT_FOUND));
        ensureSameCompany(employee, companyId);
        return leaveBalanceRepository.findByUserIdAndYear(employeeId, year).stream()
                .map(this::toBalanceResponse)
                .toList();
    }

    // ============================================================
    //  Apply / Action / Cancel
    // ============================================================

    @Transactional
    public LeaveRequestResponse applyLeave(ApplyLeaveRequest request) {
        Long userId = requireCallerUserId();
        Long companyId = requireCallerCompanyId();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_USER_NOT_FOUND));

        LocalDate today = AppTime.today();
        // Past leaves are allowed up to 30 days back (e.g. HR back-filling a
        // sudden sick day); anything older is almost certainly a typo or
        // attempt to retroactively rewrite history.
        if (request.getFromDate().isBefore(today.minusDays(30))) {
            throw new BadRequestException(CommonConstants.ERR_LEAVE_DATES_TOO_OLD);
        }
        if (request.getToDate().isBefore(request.getFromDate())) {
            throw new BadRequestException(CommonConstants.ERR_TO_BEFORE_FROM);
        }
        if (request.getFromDate().getYear() != request.getToDate().getYear()) {
            throw new BadRequestException(
                    "Leave cannot span calendar years — submit separate requests per year");
        }

        boolean isHalfDay = Boolean.TRUE.equals(request.getIsHalfDay());
        if (isHalfDay) {
            if (!request.getFromDate().equals(request.getToDate())) {
                throw new BadRequestException(CommonConstants.ERR_HALF_DAY_SINGLE_DAY);
            }
            if (request.getHalfDayType() == null) {
                throw new BadRequestException(CommonConstants.ERR_HALF_DAY_TYPE_REQUIRED);
            }
        }

        LeaveType leaveType = leaveTypeRepository.findByIdAndCompanyId(request.getLeaveTypeId(), companyId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_LEAVE_TYPE_NOT_FOUND));
        if (isHalfDay && !Boolean.TRUE.equals(leaveType.getAllowHalfDay())) {
            throw new BadRequestException(CommonConstants.ERR_HALF_DAY_NOT_ALLOWED);
        }

        CompanySettings settings = companySettingsRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new BadRequestException(CommonConstants.ERR_COMPANY_SETTINGS_NOT_CONFIGURED));

        if (isHalfDay) {
            List<LocalDate> holidays = fetchHolidayDates(
                    companyId, request.getFromDate(), request.getFromDate());
            if (!isCountableLeaveDay(request.getFromDate(), settings, holidays,
                    resolveCountType(settings.getLeaveCountType()))) {
                throw new BadRequestException(CommonConstants.ERR_HALF_DAY_NON_WORKING);
            }
        }

        BigDecimal totalDays = calculateTotalDays(
                request.getFromDate(), request.getToDate(), isHalfDay, settings, companyId);
        if (totalDays.signum() <= 0) {
            throw new BadRequestException(CommonConstants.ERR_NO_WORKING_DAYS_IN_RANGE);
        }

        boolean overlaps = leaveRequestRepository
                .existsByUserIdAndStatusInAndFromDateLessThanEqualAndToDateGreaterThanEqual(
                        userId, ACTIVE_LEAVE_STATUSES, request.getToDate(), request.getFromDate());
        if (overlaps) {
            throw new ConflictException(CommonConstants.ERR_LEAVE_ALREADY_EXISTS_DATES);
        }

        // Unpaid leave has quota 0 by design — skip balance enforcement.
        if (Boolean.TRUE.equals(leaveType.getIsPaid())) {
            int year = request.getFromDate().getYear();
            LeaveBalance balance = leaveBalanceRepository
                    .findByUserIdAndLeaveTypeIdAndYear(userId, leaveType.getId(), year)
                    .orElseThrow(() -> new BadRequestException(CommonConstants.ERR_LEAVE_BALANCE_NOT_INITIALIZED));
            if (balance.getRemainingDays().compareTo(totalDays) < 0) {
                throw new BadRequestException(CommonConstants.ERR_INSUFFICIENT_LEAVE_BALANCE);
            }
        }

        LeaveRequest leaveRequest = LeaveRequest.builder()
                .user(user)
                .leaveType(leaveType)
                .fromDate(request.getFromDate())
                .toDate(request.getToDate())
                .totalDays(totalDays)
                .reason(request.getReason())
                .isHalfDay(isHalfDay)
                .halfDayType(isHalfDay ? request.getHalfDayType().name() : null)
                .status(LeaveRequestStatus.PENDING)
                .build();
        leaveRequest = leaveRequestRepository.save(leaveRequest);

        log.info("Leave applied id={} user={} type={} days={}",
                leaveRequest.getId(), userId, leaveType.getName(), totalDays);
        return toRequestResponse(leaveRequest);
    }

    @Transactional
    public LeaveRequestResponse actionLeave(Long id, ActionLeaveRequest request) {
        Long companyId = requireCallerCompanyId();
        Long actionerId = requireCallerUserId();

        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_LEAVE_REQUEST_NOT_FOUND));
        ensureSameCompany(leaveRequest.getUser(), companyId);

        if (leaveRequest.getUser().getId().equals(actionerId)) {
            throw new BadRequestException(
                    "You cannot approve or reject your own leave request. "
                            + "Please ask another HR or Admin to action it.");
        }

        if (leaveRequest.getStatus() != LeaveRequestStatus.PENDING) {
            throw new BadRequestException(CommonConstants.ERR_LEAVE_NOT_PENDING);
        }
        if (request.getStatus() != LeaveRequestStatus.APPROVED
                && request.getStatus() != LeaveRequestStatus.REJECTED) {
            throw new BadRequestException(CommonConstants.ERR_STATUS_APPROVED_OR_REJECTED);
        }
        if (request.getStatus() == LeaveRequestStatus.REJECTED
                && (request.getRejectReason() == null || request.getRejectReason().isBlank())) {
            throw new BadRequestException(CommonConstants.ERR_REJECT_REASON_LEAVE_REQUIRED);
        }

        if (request.getStatus() == LeaveRequestStatus.APPROVED) {
            CompanySettings settings = companySettingsRepository.findByCompanyId(companyId)
                    .orElseThrow(() -> new BadRequestException(CommonConstants.ERR_COMPANY_SETTINGS_NOT_CONFIGURED));
            List<LocalDate> holidayDates = fetchHolidayDates(
                    companyId, leaveRequest.getFromDate(), leaveRequest.getToDate());

            LeaveType leaveType = leaveRequest.getLeaveType();
            if (Boolean.TRUE.equals(leaveType.getIsPaid())) {
                int year = leaveRequest.getFromDate().getYear();
                LeaveBalance balance = leaveBalanceRepository
                        .findByUserIdAndLeaveTypeIdAndYear(
                                leaveRequest.getUser().getId(), leaveType.getId(), year)
                        .orElseThrow(() -> new BadRequestException(CommonConstants.ERR_LEAVE_BALANCE_NOT_INITIALIZED));
                if (balance.getRemainingDays().compareTo(leaveRequest.getTotalDays()) < 0) {
                    throw new BadRequestException(CommonConstants.ERR_INSUFFICIENT_LEAVE_TO_APPROVE);
                }
                balance.setRemainingDays(balance.getRemainingDays().subtract(leaveRequest.getTotalDays()));
                balance.setUsedDays(balance.getUsedDays().add(leaveRequest.getTotalDays()));
                leaveBalanceRepository.save(balance);
            }

            autoUpdateAttendance(
                    leaveRequest.getUser(),
                    leaveRequest.getFromDate(),
                    leaveRequest.getToDate(),
                    Boolean.TRUE.equals(leaveRequest.getIsHalfDay()),
                    settings,
                    holidayDates);
        } else {
            leaveRequest.setRejectReason(request.getRejectReason());
        }

        User actioner = userRepository.findById(actionerId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_ACTIONING_USER_NOT_FOUND));
        leaveRequest.setStatus(request.getStatus());
        leaveRequest.setActionedBy(actioner);
        leaveRequest.setActionedAt(AppTime.now());
        leaveRequest = leaveRequestRepository.save(leaveRequest);

        log.info("Leave id={} {} by user={}", id, request.getStatus(), actionerId);
        return toRequestResponse(leaveRequest);
    }

    @Transactional
    public LeaveRequestResponse cancelLeave(Long id) {
        Long userId = requireCallerUserId();
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_LEAVE_REQUEST_NOT_FOUND));
        if (!leaveRequest.getUser().getId().equals(userId)) {
            throw new UnauthorizedException(CommonConstants.ERR_CANCEL_OWN_LEAVES_ONLY);
        }
        return cancelInternal(leaveRequest, "Cancelled by employee");
    }

    @Transactional
    public LeaveRequestResponse adminCancelLeave(Long id) {
        Long companyId = requireCallerCompanyId();
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_LEAVE_REQUEST_NOT_FOUND));
        ensureSameCompany(leaveRequest.getUser(), companyId);
        return cancelInternal(leaveRequest, "Cancelled by admin");
    }

    private LeaveRequestResponse cancelInternal(LeaveRequest leaveRequest, String reason) {
        LeaveRequestStatus status = leaveRequest.getStatus();
        if (status == LeaveRequestStatus.REJECTED || status == LeaveRequestStatus.CANCELLED) {
            throw new BadRequestException(CommonConstants.ERR_LEAVE_ALREADY_CANCELLED_OR_REJECTED);
        }

        if (status == LeaveRequestStatus.APPROVED) {
            LeaveType leaveType = leaveRequest.getLeaveType();
            if (Boolean.TRUE.equals(leaveType.getIsPaid())) {
                int year = leaveRequest.getFromDate().getYear();
                LeaveBalance balance = leaveBalanceRepository
                        .findByUserIdAndLeaveTypeIdAndYear(
                                leaveRequest.getUser().getId(),
                                leaveType.getId(),
                                year)
                        .orElse(null);
                if (balance != null) {
                    balance.setRemainingDays(balance.getRemainingDays().add(leaveRequest.getTotalDays()));
                    BigDecimal newUsed = balance.getUsedDays().subtract(leaveRequest.getTotalDays());
                    balance.setUsedDays(newUsed.signum() < 0
                            ? BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
                            : newUsed);
                    leaveBalanceRepository.save(balance);
                }
            }
            restoreAttendance(
                    leaveRequest.getUser().getId(),
                    leaveRequest.getFromDate(),
                    leaveRequest.getToDate());
        }

        leaveRequest.setStatus(LeaveRequestStatus.CANCELLED);
        leaveRequest.setRejectReason(reason);
        leaveRequest.setActionedAt(AppTime.now());
        leaveRequest = leaveRequestRepository.save(leaveRequest);

        log.info("Leave id={} cancelled ({})", leaveRequest.getId(), reason);
        return toRequestResponse(leaveRequest);
    }

    // ============================================================
    //  Listings
    // ============================================================

    /**
     * Personal leave history for the logged-in user (EMPLOYEE / HR / ADMIN).
     * No role-based filtering — only {@code userId} from the JWT.
     * <p>
     * {@code month} optional: omit for full-year history (web leave history screen).
     */
    @Transactional(readOnly = true)
    public PageResponse<LeaveRequestResponse> getMyLeaveRequests(
            Integer month, Integer year, int page, int size) {
        validateLeaveListPage(page, size);
        Long userId = requireCallerUserId();
        if (year == null) {
            throw new BadRequestException(CommonConstants.ERR_YEAR_REQUIRED);
        }
        LocalDate from;
        LocalDate to;
        if (month == null) {
            from = LocalDate.of(year, 1, 1);
            to = LocalDate.of(year, 12, 31);
        } else {
            if (month < 1 || month > 12) {
                throw new BadRequestException(CommonConstants.ERR_MONTH_RANGE);
            }
            YearMonth ym = YearMonth.of(year, month);
            from = ym.atDay(1);
            to = ym.atEndOfMonth();
        }
        long offset = (long) page * size;
        List<LeaveRequestRow> rows = leaveJdbcRepository
                .getLeaveRequestsByUserAndFromDateRange(userId, from, to, size, offset);
        long total = leaveJdbcRepository.getLeaveRequestsByUserAndFromDateRangeCount(userId, from, to);
        return PageResponse.of(rows.stream().map(this::toLeaveRequestResponse).toList(), page, size, total);
    }

    @Transactional(readOnly = true)
    public PageResponse<LeaveRequestResponse> getPendingLeaveRequests(int page, int size) {
        validateLeaveListPage(page, size);
        Long companyId = requireCallerCompanyId();
        Long callerId = requireCallerUserId();
        long offset = (long) page * size;
        // Exclude the caller's own pending leaves — actionLeave already blocks
        // self-approve; hiding them from /pending removes the UI temptation too.
        List<LeaveRequestRow> rows = leaveJdbcRepository
                .getPendingLeaveRequestsByCompanyExcludingUser(companyId, callerId, size, offset);
        long total = leaveJdbcRepository
                .getPendingLeaveRequestsByCompanyExcludingUserCount(companyId, callerId);
        return PageResponse.of(rows.stream().map(this::toLeaveRequestResponse).toList(), page, size, total);
    }

    @Transactional(readOnly = true)
    public PageResponse<LeaveRequestResponse> getCompanyLeaveRequests(
            Integer month, Integer year, LeaveRequestStatus status, Long employeeId,
            int page, int size) {
        validateLeaveListPage(page, size);
        if (month == null || year == null) {
            throw new BadRequestException(CommonConstants.ERR_MONTH_YEAR_REQUIRED);
        }
        if (month < 1 || month > 12) {
            throw new BadRequestException(CommonConstants.ERR_MONTH_RANGE);
        }
        Long companyId = requireCallerCompanyId();
        YearMonth ym = YearMonth.of(year, month);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();
        String statusName = status != null ? status.name() : null;
        long offset = (long) page * size;
        List<LeaveRequestRow> rows = leaveJdbcRepository.getCompanyLeaveRequestsFiltered(
                companyId, from, to, statusName, employeeId, size, offset);
        long total = leaveJdbcRepository.getCompanyLeaveRequestsFilteredCount(
                companyId, from, to, statusName, employeeId);
        return PageResponse.of(rows.stream().map(this::toLeaveRequestResponse).toList(), page, size, total);
    }

    private static void validateLeaveListPage(int page, int size) {
        if (page < 0) {
            throw new BadRequestException(CommonConstants.ERR_PAGE_MUST_BE_ZERO_OR_GREATER);
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException(CommonConstants.pageSizeOutOfRange(MAX_PAGE_SIZE));
        }
    }

    // ============================================================
    //  Year-end carry-forward
    // ============================================================

    @Transactional
    public void processYearEndCarryForward(Long companyId, Integer year) {
        List<LeaveBalance> balances = leaveBalanceRepository.findByUser_CompanyIdAndYear(companyId, year);
        int nextYear = year + 1;
        int created = 0;
        for (LeaveBalance balance : balances) {
            LeaveType leaveType = balance.getLeaveType();
            Long userId = balance.getUser().getId();

            boolean exists = leaveBalanceRepository
                    .findByUserIdAndLeaveTypeIdAndYear(userId, leaveType.getId(), nextYear)
                    .isPresent();
            if (exists) {
                continue;
            }

            BigDecimal annualQuota = BigDecimal.valueOf(leaveType.getAnnualQuota())
                    .setScale(1, RoundingMode.HALF_UP);
            BigDecimal totalDays = annualQuota;

            if (Boolean.TRUE.equals(leaveType.getCarryForward())) {
                BigDecimal maxCarry = BigDecimal.valueOf(leaveType.getMaxCarryForwardDays())
                        .setScale(1, RoundingMode.HALF_UP);
                BigDecimal carry = balance.getRemainingDays().min(maxCarry).max(BigDecimal.ZERO);
                totalDays = annualQuota.add(carry);
            }

            LeaveBalance next = LeaveBalance.builder()
                    .user(balance.getUser())
                    .leaveType(leaveType)
                    .year(nextYear)
                    .totalDays(totalDays)
                    .usedDays(BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP))
                    .remainingDays(totalDays)
                    .build();
            leaveBalanceRepository.save(next);
            created++;
        }
        log.info("Year-end carry-forward for company={} from year={} -> {} balances created",
                companyId, year, created);
    }

    // ============================================================
    //  Helpers — exposed for testability / scheduler clarity
    // ============================================================

    BigDecimal calculateTotalDays(LocalDate from, LocalDate to, boolean isHalfDay,
                                  CompanySettings settings, Long companyId) {
        if (isHalfDay) {
            return new BigDecimal("0.5").setScale(1, RoundingMode.HALF_UP);
        }

        LeaveCountType countType = resolveCountType(settings.getLeaveCountType());
        Set<LocalDate> holidays = countType == LeaveCountType.EXCLUDE_WEEK_OFF_AND_HOLIDAYS
                ? new HashSet<>(fetchHolidayDates(companyId, from, to))
                : Set.of();

        long count = 0;
        LocalDate cursor = from;
        while (!cursor.isAfter(to)) {
            boolean skip = false;
            if (countType != LeaveCountType.CALENDAR_DAYS
                    && WeekOffSupport.isWeekOff(cursor, settings.getWeekOffDay())) {
                skip = true;
            }
            if (!skip && countType == LeaveCountType.EXCLUDE_WEEK_OFF_AND_HOLIDAYS
                    && holidays.contains(cursor)) {
                skip = true;
            }
            if (!skip) {
                count++;
            }
            cursor = cursor.plusDays(1);
        }
        return BigDecimal.valueOf(count).setScale(1, RoundingMode.HALF_UP);
    }

    boolean isWorkingDay(LocalDate date, CompanySettings settings, List<LocalDate> holidays) {
        if (WeekOffSupport.isWeekOff(date, settings.getWeekOffDay())) {
            return false;
        }
        return holidays == null || !holidays.contains(date);
    }

    /**
     * Calendar-year pro-rata: joiners in the balance year get
     * {@code annualQuota * remainingMonths / 12} (join month inclusive),
     * rounded to the nearest {@code 0.5} day so balances match half-day leave units.
     * Employees who joined before the year get the full quota.
     */
    BigDecimal prorateAnnualQuota(int annualQuota, LocalDate joiningDate, int year) {
        BigDecimal full = BigDecimal.valueOf(annualQuota).setScale(1, RoundingMode.HALF_UP);
        if (joiningDate == null || joiningDate.getYear() < year) {
            return full;
        }
        if (joiningDate.getYear() > year) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        int monthsRemaining = 12 - joiningDate.getMonthValue() + 1;
        BigDecimal raw = BigDecimal.valueOf(annualQuota)
                .multiply(BigDecimal.valueOf(monthsRemaining))
                .divide(BigDecimal.valueOf(12), 4, RoundingMode.HALF_UP);
        return roundToNearestHalfDay(raw);
    }

    /** Leave is taken in 0.5 / 1.0 day units — keep seeded balances on that grid. */
    private static BigDecimal roundToNearestHalfDay(BigDecimal days) {
        return days.multiply(BigDecimal.valueOf(2))
                .setScale(0, RoundingMode.HALF_UP)
                .divide(BigDecimal.valueOf(2), 1, RoundingMode.HALF_UP);
    }

    void autoUpdateAttendance(User user, LocalDate from, LocalDate to, boolean isHalfDay,
                              CompanySettings settings, List<LocalDate> holidayDates) {
        AttendanceStatus newStatus = isHalfDay ? AttendanceStatus.HALF_DAY : AttendanceStatus.ON_LEAVE;
        LeaveCountType countType = resolveCountType(settings.getLeaveCountType());
        LocalDate endDate = isHalfDay ? from : to;
        LocalDate cursor = from;
        while (!cursor.isAfter(endDate)) {
            // Stamp the same days that calculateTotalDays charges against balance.
            if (!isCountableLeaveDay(cursor, settings, holidayDates, countType)) {
                cursor = cursor.plusDays(1);
                continue;
            }
            final LocalDate date = cursor;
            Attendance attendance = attendanceRepository
                    .findByUserIdAndAttendanceDate(user.getId(), date)
                    .orElseGet(() -> Attendance.builder()
                            .user(user)
                            .company(user.getCompany())
                            .attendanceDate(date)
                            .workedHours(BigDecimal.ZERO)
                            .overtimeHours(BigDecimal.ZERO)
                            .isManual(false)
                            .build());
            attendance.setStatus(newStatus);
            attendance.setSource(AttendanceSource.MANUAL);
            attendance.setIsManual(false);
            attendanceRepository.save(attendance);
            cursor = cursor.plusDays(1);
        }
    }

    private boolean isCountableLeaveDay(LocalDate date, CompanySettings settings,
                                        List<LocalDate> holidayDates, LeaveCountType countType) {
        if (countType != LeaveCountType.CALENDAR_DAYS
                && WeekOffSupport.isWeekOff(date, settings.getWeekOffDay())) {
            return false;
        }
        if (countType == LeaveCountType.EXCLUDE_WEEK_OFF_AND_HOLIDAYS
                && holidayDates != null && holidayDates.contains(date)) {
            return false;
        }
        return true;
    }

    private void restoreAttendance(Long userId, LocalDate from, LocalDate to) {
        LocalDate cursor = from;
        while (!cursor.isAfter(to)) {
            Optional<Attendance> opt = attendanceRepository
                    .findByUserIdAndAttendanceDate(userId, cursor);
            if (opt.isPresent()) {
                Attendance attendance = opt.get();
                if (attendance.getStatus() == AttendanceStatus.ON_LEAVE
                        || attendance.getStatus() == AttendanceStatus.HALF_DAY) {
                    // Keep punched days; remove synthetic leave-only rows.
                    if (attendance.getCheckIn() != null || attendance.getCheckOut() != null) {
                        attendance.setStatus(AttendanceStatus.PRESENT);
                        attendanceRepository.save(attendance);
                    } else {
                        attendanceRepository.delete(attendance);
                    }
                }
            }
            cursor = cursor.plusDays(1);
        }
    }

    private List<LocalDate> fetchHolidayDates(Long companyId, LocalDate from, LocalDate to) {
        return holidayRepository.findByCompanyIdAndHolidayDateBetween(companyId, from, to).stream()
                .map(Holiday::getHolidayDate)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private LeaveCountType resolveCountType(String value) {
        if (value == null || value.isBlank()) {
            return LeaveCountType.EXCLUDE_WEEK_OFF_AND_HOLIDAYS;
        }
        try {
            return LeaveCountType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            log.warn("Invalid leave_count_type '{}', defaulting to EXCLUDE_WEEK_OFF_AND_HOLIDAYS", value);
            return LeaveCountType.EXCLUDE_WEEK_OFF_AND_HOLIDAYS;
        }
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

    private void ensureSameCompany(User user, Long callerCompanyId) {
        Long userCompanyId = user.getCompany() != null ? user.getCompany().getId() : null;
        if (!callerCompanyId.equals(userCompanyId)) {
            log.warn("Cross-company leave access blocked — caller={} target={}",
                    callerCompanyId, userCompanyId);
            throw new UnauthorizedException(CommonConstants.ERR_EMPLOYEE_NOT_IN_YOUR_COMPANY);
        }
    }

    // ============================================================
    //  Mappers
    // ============================================================

    private LeaveBalanceResponse toBalanceResponse(LeaveBalance balance) {
        LeaveType type = balance.getLeaveType();
        User user = balance.getUser();
        return LeaveBalanceResponse.builder()
                .id(balance.getId())
                .userId(user != null ? user.getId() : null)
                .fullName(user != null ? user.getFullName() : null)
                .leaveTypeId(type != null ? type.getId() : null)
                .leaveTypeName(type != null ? type.getName() : null)
                .isPaid(type != null ? type.getIsPaid() : null)
                .allowHalfDay(type != null ? type.getAllowHalfDay() : null)
                .carryForward(type != null ? type.getCarryForward() : null)
                .year(balance.getYear())
                .totalDays(balance.getTotalDays())
                .usedDays(balance.getUsedDays())
                .remainingDays(balance.getRemainingDays())
                .build();
    }

    private LeaveRequestResponse toRequestResponse(LeaveRequest leaveRequest) {
        User user = leaveRequest.getUser();
        LeaveType type = leaveRequest.getLeaveType();
        User actioner = leaveRequest.getActionedBy();
        return LeaveRequestResponse.builder()
                .id(leaveRequest.getId())
                .userId(user != null ? user.getId() : null)
                .fullName(user != null ? user.getFullName() : null)
                .empCode(user != null ? user.getEmpCode() : null)
                .leaveTypeId(type != null ? type.getId() : null)
                .leaveTypeName(type != null ? type.getName() : null)
                .fromDate(leaveRequest.getFromDate())
                .toDate(leaveRequest.getToDate())
                .totalDays(leaveRequest.getTotalDays())
                .isHalfDay(leaveRequest.getIsHalfDay())
                .halfDayType(leaveRequest.getHalfDayType())
                .reason(leaveRequest.getReason())
                .status(leaveRequest.getStatus() != null ? leaveRequest.getStatus().name() : null)
                .rejectReason(leaveRequest.getRejectReason())
                .actionedByName(actioner != null ? actioner.getFullName() : null)
                .appliedAt(leaveRequest.getAppliedAt())
                .actionedAt(leaveRequest.getActionedAt())
                .build();
    }

    private LeaveRequestResponse toLeaveRequestResponse(LeaveRequestRow row) {
        return LeaveRequestResponse.builder()
                .id(row.id())
                .userId(row.userId())
                .fullName(row.fullName())
                .empCode(row.empCode())
                .leaveTypeId(row.leaveTypeId())
                .leaveTypeName(row.leaveTypeName())
                .fromDate(row.fromDate())
                .toDate(row.toDate())
                .totalDays(row.totalDays())
                .isHalfDay(row.isHalfDay())
                .halfDayType(row.halfDayType())
                .reason(row.reason())
                .status(row.status())
                .rejectReason(row.rejectReason())
                .actionedByName(row.actionedByName())
                .appliedAt(row.appliedAt())
                .actionedAt(row.actionedAt())
                .build();
    }
}
