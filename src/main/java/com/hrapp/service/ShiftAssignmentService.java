package com.hrapp.service;

import com.hrapp.constant.CommonConstants;

import com.hrapp.util.AppTime;

import com.hrapp.dto.request.AssignShiftRequest;
import com.hrapp.dto.response.ResolvedShiftResponse;
import com.hrapp.dto.response.ShiftAssignmentResponse;
import com.hrapp.dto.response.ShiftResponse;
import com.hrapp.entity.Company;
import com.hrapp.entity.Shift;
import com.hrapp.entity.ShiftAssignment;
import com.hrapp.entity.User;
import com.hrapp.enums.ShiftResolveSource;
import com.hrapp.exception.BadRequestException;
import com.hrapp.exception.ResourceNotFoundException;
import com.hrapp.exception.UnauthorizedException;
import com.hrapp.repository.CompanyRepository;
import com.hrapp.repository.ShiftAssignmentRepository;
import com.hrapp.repository.ShiftRepository;
import com.hrapp.repository.UserRepository;
import com.hrapp.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fixed shift assignment with effective dating, plus resolve-for-date
 * (assignment → company default → NONE). Company settings are not a shift source.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ShiftAssignmentService {

    private static final String ROLE_SUPERADMIN = "SUPERADMIN";

    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;

    /**
     * Manual / open-ended assign: this decision wins from {@code effectiveFrom}
     * onward and clears every later assignment row for that employee.
     */
    @Transactional
    public ShiftAssignmentResponse assignShift(Long companyId, AssignShiftRequest request) {
        return assignShift(companyId, request, null);
    }

    /**
     * @param clearThroughInclusive when non-null (rotation confirm), only clears
     *        later assignments with {@code effectiveFrom} in
     *        ({@code effectiveFrom}, {@code clearThroughInclusive}]; rows after
     *        that date are kept. When null, clears all later rows.
     */
    @Transactional
    public ShiftAssignmentResponse assignShift(Long companyId, AssignShiftRequest request,
                                               LocalDate clearThroughInclusive) {
        Long effectiveCompanyId = resolveCompanyId(companyId);
        Long actorId = SecurityUtil.getCurrentUserId();

        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_EMPLOYEE_NOT_FOUND));
        ensureUserInCompany(user, effectiveCompanyId);

        Shift shift = shiftRepository.findByIdAndCompanyId(request.getShiftId(), effectiveCompanyId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_SHIFT_NOT_FOUND));
        if (!Boolean.TRUE.equals(shift.getIsActive())) {
            throw new BadRequestException(CommonConstants.ERR_CANNOT_ASSIGN_INACTIVE_SHIFT);
        }

        LocalDate effectiveFrom = request.getEffectiveFrom();
        if (clearThroughInclusive != null && clearThroughInclusive.isBefore(effectiveFrom)) {
            throw new BadRequestException(CommonConstants.ERR_CLEAR_THROUGH_BEFORE_EFFECTIVE);
        }

        int cleared = clearConflictingAssignments(
                user.getId(), effectiveFrom, clearThroughInclusive);

        ShiftAssignment assignment = shiftAssignmentRepository
                .findByUser_IdAndEffectiveFrom(user.getId(), effectiveFrom)
                .orElse(null);

        User actor = actorId != null
                ? userRepository.findById(actorId).orElse(null)
                : null;

        if (assignment == null) {
            Company company = companyRepository.findById(effectiveCompanyId)
                    .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_COMPANY_NOT_FOUND));
            assignment = ShiftAssignment.builder()
                    .company(company)
                    .user(user)
                    .shift(shift)
                    .effectiveFrom(effectiveFrom)
                    .createdBy(actor)
                    .build();
        } else {
            assignment.setShift(shift);
            if (actor != null) {
                assignment.setCreatedBy(actor);
            }
        }

        assignment = shiftAssignmentRepository.save(assignment);
        log.info("Assigned shift id={} to user={} effectiveFrom={} cleared={} clearThrough={} company={}",
                shift.getId(), user.getId(), effectiveFrom, cleared, clearThroughInclusive,
                effectiveCompanyId);
        return toAssignmentResponse(assignment);
    }

    /**
     * Drops later-dated assignment rows that would otherwise override this decision
     * inside the cover window (or all futures when {@code clearThrough} is null).
     */
    private int clearConflictingAssignments(Long userId, LocalDate effectiveFrom,
                                            LocalDate clearThroughInclusive) {
        if (clearThroughInclusive == null) {
            return shiftAssignmentRepository.deleteByUserIdAndEffectiveFromAfter(
                    userId, effectiveFrom);
        }
        return shiftAssignmentRepository.deleteByUserIdAndEffectiveFromAfterAndThrough(
                userId, effectiveFrom, clearThroughInclusive);
    }

    @Transactional(readOnly = true)
    public List<ShiftAssignmentResponse> getAssignmentHistory(Long companyId, Long userId) {
        Long effectiveCompanyId = resolveCompanyId(companyId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_EMPLOYEE_NOT_FOUND));
        ensureUserInCompany(user, effectiveCompanyId);
        ensureCanViewUser(userId);

        return shiftAssignmentRepository.findHistoryByUserId(userId).stream()
                .map(this::toAssignmentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResolvedShiftResponse resolveForUser(Long companyId, Long userId, LocalDate date) {
        Long effectiveCompanyId = resolveCompanyId(companyId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_EMPLOYEE_NOT_FOUND));
        ensureUserInCompany(user, effectiveCompanyId);
        ensureCanViewUser(userId);

        LocalDate onDate = date != null ? date : AppTime.today();
        return resolveInternal(user, effectiveCompanyId, onDate);
    }

    @Transactional(readOnly = true)
    public ResolvedShiftResponse resolveMine(LocalDate date) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException(CommonConstants.ERR_NOT_AUTHENTICATED);
        }
        Long companyId = SecurityUtil.getCurrentUserCompanyId();
        if (companyId == null) {
            throw new BadRequestException(CommonConstants.ERR_NOT_BOUND_TO_COMPANY);
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_USER_NOT_FOUND));
        LocalDate onDate = date != null ? date : AppTime.today();
        return resolveInternal(user, companyId, onDate);
    }

    /**
     * Trusted internal resolve for attendance / thumb / schedulers — no
     * caller-permission check (the calling service already scoped the tenant).
     */
    @Transactional(readOnly = true)
    public ResolvedShiftResponse resolveForSystem(Long companyId, Long userId, LocalDate date) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_EMPLOYEE_NOT_FOUND));
        if (user.getCompany() == null || !companyId.equals(user.getCompany().getId())) {
            throw new UnauthorizedException(CommonConstants.ERR_EMPLOYEE_NOT_IN_COMPANY);
        }
        LocalDate onDate = date != null ? date : AppTime.today();
        return resolveInternal(user, companyId, onDate);
    }

    /**
     * Batch resolve for one user across many dates — 2 DB round-trips total
     * (assignment history + company default), then in-memory lookup per date.
     * Used by attendance history to avoid N× resolve on Supabase.
     */
    @Transactional(readOnly = true)
    public Map<LocalDate, ResolvedShiftResponse> resolveForSystemMany(
            Long companyId, Long userId, Collection<LocalDate> dates) {
        Map<LocalDate, ResolvedShiftResponse> result = new HashMap<>();
        if (dates == null || dates.isEmpty()) {
            return result;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_EMPLOYEE_NOT_FOUND));
        if (user.getCompany() == null || !companyId.equals(user.getCompany().getId())) {
            throw new UnauthorizedException(CommonConstants.ERR_EMPLOYEE_NOT_IN_COMPANY);
        }
        List<ShiftAssignment> history = shiftAssignmentRepository.findHistoryByUserId(userId);
        Shift companyDefault = shiftRepository
                .findByCompanyIdAndIsDefaultTrueAndIsActiveTrue(companyId)
                .orElse(null);
        for (LocalDate onDate : dates) {
            if (onDate != null) {
                result.put(onDate, resolveFromLoaded(user, onDate, history, companyDefault));
            }
        }
        return result;
    }

    /**
     * Batch resolve for many users on one date — 2 DB round-trips
     * (assignments for those users + company default).
     */
    @Transactional(readOnly = true)
    public Map<Long, ResolvedShiftResponse> resolveForUsersOnDate(
            Long companyId, Collection<Long> userIds, LocalDate onDate) {
        Map<Long, ResolvedShiftResponse> result = new HashMap<>();
        if (userIds == null || userIds.isEmpty() || onDate == null) {
            return result;
        }
        Shift companyDefault = shiftRepository
                .findByCompanyIdAndIsDefaultTrueAndIsActiveTrue(companyId)
                .orElse(null);
        List<ShiftAssignment> candidates = shiftAssignmentRepository
                .findEffectiveOnOrBeforeForUsers(userIds, onDate);
        Map<Long, ShiftAssignment> effectiveByUser = new HashMap<>();
        for (ShiftAssignment sa : candidates) {
            Long uid = sa.getUser().getId();
            // Ordered DESC by effectiveFrom — first win per user
            effectiveByUser.putIfAbsent(uid, sa);
        }
        for (Long userId : userIds) {
            if (userId == null) {
                continue;
            }
            User stub = User.builder().id(userId).build();
            result.put(userId, resolveFromAssignmentAndDefault(
                    stub, onDate, effectiveByUser.get(userId), companyDefault));
        }
        return result;
    }

    private ResolvedShiftResponse resolveInternal(User user, Long companyId, LocalDate onDate) {
        var assignmentOpt = shiftAssignmentRepository
                .findFirstByUser_IdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                        user.getId(), onDate);
        ShiftAssignment sa = assignmentOpt.orElse(null);
        Shift companyDefault = shiftRepository
                .findByCompanyIdAndIsDefaultTrueAndIsActiveTrue(companyId)
                .orElse(null);
        return resolveFromAssignmentAndDefault(user, onDate, sa, companyDefault);
    }

    private ResolvedShiftResponse resolveFromLoaded(User user, LocalDate onDate,
                                                    List<ShiftAssignment> historyDesc,
                                                    Shift companyDefault) {
        ShiftAssignment effective = null;
        for (ShiftAssignment sa : historyDesc) {
            if (!sa.getEffectiveFrom().isAfter(onDate)) {
                effective = sa;
                break;
            }
        }
        return resolveFromAssignmentAndDefault(user, onDate, effective, companyDefault);
    }

    private ResolvedShiftResponse resolveFromAssignmentAndDefault(
            User user, LocalDate onDate, ShiftAssignment sa, Shift companyDefault) {
        if (sa != null) {
            Shift shift = sa.getShift();
            if (shift != null && Boolean.TRUE.equals(shift.getIsActive())) {
                return ResolvedShiftResponse.builder()
                        .userId(user.getId())
                        .date(onDate)
                        .source(ShiftResolveSource.ASSIGNMENT)
                        .shift(toShiftResponse(shift))
                        .assignmentId(sa.getId())
                        .assignmentEffectiveFrom(sa.getEffectiveFrom())
                        .build();
            }
            log.warn("Effective assignment id={} points at inactive shift — falling back",
                    sa.getId());
        }

        if (companyDefault != null) {
            return ResolvedShiftResponse.builder()
                    .userId(user.getId())
                    .date(onDate)
                    .source(ShiftResolveSource.COMPANY_DEFAULT)
                    .shift(toShiftResponse(companyDefault))
                    .build();
        }

        return ResolvedShiftResponse.builder()
                .userId(user.getId())
                .date(onDate)
                .source(ShiftResolveSource.NONE)
                .shift(null)
                .build();
    }

    private void ensureCanViewUser(Long targetUserId) {
        // EMPLOYEE (without higher role) may only see self. ADMIN/HR/SA via hierarchy.
        if (SecurityUtil.hasRole("ADMIN") || SecurityUtil.hasRole("HR")
                || SecurityUtil.hasRole(ROLE_SUPERADMIN)) {
            return;
        }
        Long me = SecurityUtil.getCurrentUserId();
        if (me == null || !me.equals(targetUserId)) {
            throw new UnauthorizedException(CommonConstants.ERR_VIEW_OWN_SHIFT_ONLY);
        }
    }

    private void ensureUserInCompany(User user, Long companyId) {
        if (user.getCompany() == null || !companyId.equals(user.getCompany().getId())) {
            throw new UnauthorizedException(CommonConstants.ERR_EMPLOYEE_NOT_IN_COMPANY);
        }
    }

    private Long resolveCompanyId(Long pathCompanyId) {
        if (SecurityUtil.hasRole(ROLE_SUPERADMIN)) {
            if (pathCompanyId == null) {
                throw new BadRequestException(CommonConstants.ERR_COMPANY_ID_REQUIRED);
            }
            companyRepository.findById(pathCompanyId)
                    .orElseThrow(() -> new ResourceNotFoundException(CommonConstants.ERR_COMPANY_NOT_FOUND));
            return pathCompanyId;
        }
        Long callerCompanyId = SecurityUtil.getCurrentUserCompanyId();
        if (callerCompanyId == null) {
            throw new UnauthorizedException(CommonConstants.ERR_NOT_BOUND_TO_COMPANY);
        }
        if (pathCompanyId != null && !pathCompanyId.equals(callerCompanyId)) {
            throw new UnauthorizedException(CommonConstants.ERR_CANNOT_ACCESS_OTHER_COMPANY);
        }
        return callerCompanyId;
    }

    private ShiftAssignmentResponse toAssignmentResponse(ShiftAssignment sa) {
        User user = sa.getUser();
        Shift shift = sa.getShift();
        User createdBy = sa.getCreatedBy();
        return ShiftAssignmentResponse.builder()
                .id(sa.getId())
                .companyId(sa.getCompany() != null ? sa.getCompany().getId() : null)
                .userId(user != null ? user.getId() : null)
                .fullName(user != null ? user.getFullName() : null)
                .empCode(user != null ? user.getEmpCode() : null)
                .shiftId(shift != null ? shift.getId() : null)
                .shiftName(shift != null ? shift.getName() : null)
                .effectiveFrom(sa.getEffectiveFrom())
                .createdById(createdBy != null ? createdBy.getId() : null)
                .createdByName(createdBy != null ? createdBy.getFullName() : null)
                .createdAt(sa.getCreatedAt())
                .build();
    }

    private ShiftResponse toShiftResponse(Shift shift) {
        return ShiftResponse.builder()
                .id(shift.getId())
                .companyId(shift.getCompany() != null ? shift.getCompany().getId() : null)
                .name(shift.getName())
                .startTime(shift.getStartTime())
                .endTime(shift.getEndTime())
                .isOvernight(shift.getIsOvernight())
                .graceLateMinutes(shift.getGraceLateMinutes())
                .fullDayHours(shift.getFullDayHours())
                .halfDayHours(shift.getHalfDayHours())
                .breakMinutes(shift.getBreakMinutes())
                .breakPaid(shift.getBreakPaid())
                .isDefault(shift.getIsDefault())
                .isActive(shift.getIsActive())
                .createdAt(shift.getCreatedAt())
                .updatedAt(shift.getUpdatedAt())
                .build();
    }
}
