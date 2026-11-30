package com.hrapp.security;

import com.hrapp.constant.CommonConstants;

import com.hrapp.entity.Company;
import com.hrapp.entity.User;
import com.hrapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Shared login / request-time access rules for employment status and company active flag.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AccountAccessService {

    private static final Map<String, String> BLOCKED_STATUS_MESSAGES = Map.of(
            "terminated", CommonConstants.ERR_ACCOUNT_TERMINATED,
            "resigned", CommonConstants.ERR_ACCOUNT_RESIGNED,
            "suspended", CommonConstants.ERR_ACCOUNT_SUSPENDED,
            "inactive", CommonConstants.ERR_ACCOUNT_INACTIVE
    );

    /** Statuses excluded from payroll and attendance reports. */
    public static final Set<String> WORKFORCE_EXCLUDED_STATUSES = Set.of(
            "Terminated", "Resigned", "Suspended", "Inactive");

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Optional<String> accessDeniedReason(Long userId) {
        if (userId == null) {
            return Optional.of(CommonConstants.ERR_NOT_AUTHENTICATED);
        }
        return userRepository.findById(userId)
                .map(this::accessDeniedReason)
                .orElse(Optional.of(CommonConstants.ERR_USER_NOT_FOUND));
    }

    public Optional<String> accessDeniedReason(User user) {
        if (user == null) {
            return Optional.of(CommonConstants.ERR_USER_NOT_FOUND);
        }
        Company company = user.getCompany();
        if (company != null && Boolean.FALSE.equals(company.getIsActive())) {
            return Optional.of(CommonConstants.ERR_COMPANY_ACCOUNT_INACTIVE);
        }
        String statusName = user.getStatus() != null ? user.getStatus().getName() : null;
        if (statusName == null || statusName.isBlank()) {
            return Optional.of(CommonConstants.ERR_ACCOUNT_NO_STATUS);
        }
        String blocked = BLOCKED_STATUS_MESSAGES.get(statusName.trim().toLowerCase(Locale.ROOT));
        return Optional.ofNullable(blocked);
    }

    public boolean isAccessAllowed(Long userId) {
        return accessDeniedReason(userId).isEmpty();
    }
}
