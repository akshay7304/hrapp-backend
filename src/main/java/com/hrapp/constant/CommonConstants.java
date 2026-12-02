package com.hrapp.constant;

/**
 * Central API response and shared user-facing messages.
 * Change wording here instead of editing individual controllers.
 */
public final class CommonConstants {

    private CommonConstants() {
    }

    // Auth
    public static final String MSG_LOGIN_SUCCESS = "Login successful";
    public static final String MSG_TOKEN_REFRESHED = "Token refreshed successfully";
    public static final String MSG_PASSWORD_CHANGED = "Password changed successfully";
    public static final String MSG_PASSWORD_RESET =
            "Password reset successfully. Share the temporary password securely.";

    // Home / Health
    public static final String MSG_HOME_RETRIEVED = "Home data retrieved successfully";
    public static final String MSG_HEALTH_OK = "Service is healthy";

    // Company
    public static final String MSG_COMPANY_CREATED = "Company created successfully";
    public static final String MSG_COMPANIES_FETCHED = "Companies retrieved successfully";
    public static final String MSG_COMPANY_FETCHED = "Company retrieved successfully";
    public static final String MSG_COMPANY_UPDATED = "Company updated successfully";
    public static final String MSG_COMPANY_STATUS_UPDATED = "Company status updated successfully";
    public static final String MSG_COMPANY_SETTINGS_RETRIEVED = "Company settings retrieved successfully";
    public static final String MSG_COMPANY_SETTINGS_UPDATED = "Company settings updated successfully";
    public static final String MSG_COMPANY_ADMINS_FETCHED = "Company admins retrieved successfully";
    public static final String MSG_ADMIN_ASSIGNED = "Admin assigned successfully";
    public static final String MSG_ADMIN_REVOKED = "Admin access revoked successfully";

    // Employee
    public static final String MSG_EMPLOYEE_CREATED = "Employee created successfully";
    public static final String MSG_EMPLOYEES_RETRIEVED = "Employees retrieved successfully";
    public static final String MSG_EMPLOYEE_SETUP_RETRIEVED = "Employee setup data retrieved successfully";
    public static final String MSG_PROFILE_RETRIEVED = "Profile retrieved successfully";
    public static final String MSG_EMPLOYEE_RETRIEVED = "Employee retrieved successfully";
    public static final String MSG_EMPLOYEE_UPDATED = "Employee updated successfully";
    public static final String MSG_EMPLOYEE_STATUS_UPDATED = "Employee status updated successfully";

    // Department / Designation / Role
    public static final String MSG_DEPARTMENT_CREATED = "Department created successfully";
    public static final String MSG_DEPARTMENTS_RETRIEVED = "Departments retrieved successfully";
    public static final String MSG_DEPARTMENT_UPDATED = "Department updated successfully";
    public static final String MSG_DEPARTMENT_DELETED = "Department deleted successfully";
    public static final String MSG_DESIGNATION_CREATED = "Designation created successfully";
    public static final String MSG_DESIGNATIONS_RETRIEVED = "Designations retrieved successfully";
    public static final String MSG_DESIGNATION_UPDATED = "Designation updated successfully";
    public static final String MSG_DESIGNATION_DELETED = "Designation deleted successfully";
    public static final String MSG_ROLES_RETRIEVED = "Roles retrieved successfully";

    // Attendance
    public static final String MSG_CHECKED_IN = "Checked in successfully";
    public static final String MSG_CHECKED_OUT = "Checked out successfully";
    public static final String MSG_TODAY_ATTENDANCE_RETRIEVED = "Today attendance retrieved successfully";
    public static final String MSG_ATTENDANCE_HISTORY_RETRIEVED = "Attendance history retrieved successfully";
    public static final String MSG_COMPANY_ATTENDANCE_RETRIEVED = "Company attendance retrieved successfully";
    public static final String MSG_EMPLOYEE_ATTENDANCE_HISTORY_RETRIEVED =
            "Employee attendance history retrieved successfully";
    public static final String MSG_MANUAL_ATTENDANCE_RECORDED = "Manual attendance recorded successfully";
    public static final String MSG_OVERTIME_UPDATED = "Overtime updated successfully";
    public static final String MSG_AUTO_CHECKOUT_PROCESSED = "Auto checkout completed for %d record(s)";

    // Leave
    public static final String MSG_LEAVE_BALANCES_FETCHED = "Leave balances retrieved successfully";
    public static final String MSG_LEAVE_BALANCES_INITIALIZED = "Leave balances initialized successfully";
    public static final String MSG_LEAVE_APPLIED = "Leave request submitted successfully";
    public static final String MSG_LEAVE_ACTION_RECORDED = "Leave request updated successfully";
    public static final String MSG_LEAVE_REQUESTS_FETCHED = "Leave requests retrieved successfully";
    public static final String MSG_LEAVE_HISTORY_FETCHED = "Leave history retrieved successfully";
    public static final String MSG_PENDING_LEAVE_REQUESTS_FETCHED = "Pending leave requests retrieved successfully";
    public static final String MSG_LEAVE_CANCELLED = "Leave request cancelled successfully";
    public static final String MSG_LEAVE_TYPE_CREATED = "Leave type created successfully";
    public static final String MSG_LEAVE_TYPES_RETRIEVED = "Leave types retrieved successfully";
    public static final String MSG_LEAVE_TYPE_UPDATED = "Leave type updated successfully";
    public static final String MSG_LEAVE_TYPE_DELETED = "Leave type deleted successfully";

    // Advance
    public static final String MSG_ADVANCE_REQUESTED = "Advance request submitted successfully";
    public static final String MSG_ADVANCES_FETCHED = "Advances retrieved successfully";
    public static final String MSG_ADVANCE_CANCELLED = "Advance request cancelled successfully";
    public static final String MSG_PENDING_ADVANCES_FETCHED = "Pending advances retrieved successfully";
    public static final String MSG_ADVANCE_ACTION_RECORDED = "Advance request updated successfully";
    public static final String MSG_ADVANCE_FETCHED = "Advance retrieved successfully";

    // Payroll
    public static final String MSG_SALARY_STRUCTURE_SAVED = "Salary structure saved successfully";
    public static final String MSG_SALARY_STRUCTURES_FETCHED = "Salary structures retrieved successfully";
    public static final String MSG_ADJUSTMENT_CREATED = "Salary adjustment created successfully";
    public static final String MSG_ADJUSTMENTS_FETCHED = "Salary adjustments retrieved successfully";
    public static final String MSG_ADJUSTMENT_DELETED = "Salary adjustment deleted successfully";
    public static final String MSG_PAYROLL_RUN_COMPLETED = "Payroll run completed successfully";
    public static final String MSG_PAYROLL_FETCHED = "Payroll retrieved successfully";
    public static final String MSG_PAYSLIP_FETCHED = "Payslip retrieved successfully";
    public static final String MSG_PAYSLIP_MARKED_PAID = "Payslip marked as paid successfully";

    // Reports
    public static final String MSG_ATTENDANCE_REPORT_GENERATED = "Attendance report generated successfully";
    public static final String MSG_SALARY_REPORT_GENERATED = "Salary report generated successfully";
    public static final String MSG_LEAVE_REPORT_GENERATED = "Leave report generated successfully";
    public static final String MSG_ADVANCE_REPORT_GENERATED = "Advance report generated successfully";

    // Holiday
    public static final String MSG_HOLIDAY_CREATED = "Holiday created successfully";
    public static final String MSG_HOLIDAYS_RETRIEVED = "Holidays retrieved successfully";
    public static final String MSG_HOLIDAY_UPDATED = "Holiday updated successfully";
    public static final String MSG_HOLIDAY_DELETED = "Holiday deleted successfully";
    public static final String MSG_HOLIDAY_PRESETS_RETRIEVED = "Holiday presets retrieved successfully";

    // Shift
    public static final String MSG_SHIFT_CREATED = "Shift created successfully";
    public static final String MSG_SHIFTS_RETRIEVED = "Shifts retrieved successfully";
    public static final String MSG_SHIFT_ASSIGNED = "Shift assigned successfully";
    public static final String MSG_SHIFT_ASSIGNMENT_HISTORY_RETRIEVED =
            "Shift assignment history retrieved successfully";
    public static final String MSG_SHIFT_RESOLVED = "Shift resolved successfully";
    public static final String MSG_SHIFT_RETRIEVED = "Shift retrieved successfully";
    public static final String MSG_SHIFT_UPDATED = "Shift updated successfully";
    public static final String MSG_SHIFT_DEACTIVATED = "Shift deactivated successfully";
    public static final String MSG_SHIFT_REACTIVATED = "Shift reactivated successfully";

    // Shift rotation
    public static final String MSG_ROTATION_CREATED = "Rotation created successfully";
    public static final String MSG_ROTATIONS_RETRIEVED = "Rotations retrieved successfully";
    public static final String MSG_ROTATION_RETRIEVED = "Rotation retrieved successfully";
    public static final String MSG_ROTATION_UPDATED = "Rotation updated successfully";
    public static final String MSG_ROTATION_DELETED = "Rotation deleted successfully";
    public static final String MSG_MEMBERS_ADDED = "Members added successfully";
    public static final String MSG_MEMBERS_RETRIEVED = "Members retrieved successfully";
    public static final String MSG_MEMBER_REMOVED = "Member removed successfully";
    public static final String MSG_DRAFT_GENERATED = "Rotation draft generated successfully";
    public static final String MSG_DRAFT_RETRIEVED = "Rotation draft retrieved successfully";
    public static final String MSG_DRAFT_DELETED = "Rotation draft deleted successfully";
    public static final String MSG_DRAFT_ROW_UPDATED = "Rotation draft row updated successfully";
    public static final String MSG_DRAFT_CONFIRMED = "Rotation draft confirmed and assignments applied";

    // Thumb scanner
    public static final String MSG_PUNCH_RECORDED = "Punch recorded successfully";
    public static final String MSG_THUMB_LOGS_PROCESSED = "Thumb logs processed successfully";
    public static final String MSG_PENDING_THUMB_LOGS_FETCHED = "Pending thumb logs retrieved successfully";

    // Global exception handler
    public static final String MSG_ACCESS_DENIED =
            "Access denied. You do not have permission to perform this action.";
    public static final String MSG_VALIDATION_FAILED = "Validation failed";
    public static final String MSG_INVALID_REQUEST_BODY = "Invalid request format or missing request body";
    public static final String MSG_INVALID_PARAMETER = "Invalid value for parameter";
    public static final String MSG_METHOD_NOT_ALLOWED = "HTTP method not allowed for this endpoint";
    public static final String MSG_MOBILE_ALREADY_REGISTERED = "Mobile number is already registered";
    public static final String MSG_EMP_CODE_ALREADY_EXISTS = "Employee code already exists in this company";
    public static final String MSG_NAME_ALREADY_EXISTS = "A record with this name already exists";
    public static final String MSG_DATA_CONFLICT =
            "Data conflict. The record already exists or violates a constraint.";
    public static final String MSG_REQUIRED_PARAM_MISSING = "Required parameter is missing: %s";
    public static final String MSG_ENDPOINT_NOT_FOUND = "Endpoint not found";
    public static final String MSG_INTERNAL_ERROR = "Something went wrong. Please try again later.";

    // Exception messages (services / security)
    public static final String ERR_NOT_AUTHENTICATED = "Not authenticated";
    public static final String ERR_NOT_BOUND_TO_COMPANY = "Caller is not bound to a company";
    public static final String ERR_USER_NOT_BOUND_TO_COMPANY = "User is not bound to a company";
    public static final String ERR_CANNOT_ACCESS_OTHER_COMPANY = "Cannot access another company's data";
    public static final String ERR_COMPANY_ID_REQUIRED = "companyId is required";
    public static final String ERR_COMPANY_ID_REQUIRED_SA_CALLERS = "companyId is required for SUPERADMIN callers";
    public static final String ERR_COMPANY_ID_REQUIRED_SA_AUTO_CHECKOUT =
            "companyId is required for SUPERADMIN auto checkout";
    public static final String ERR_CANNOT_AUTO_CHECKOUT_OTHER_COMPANY =
            "Cannot run auto checkout for another company";
    public static final String ERR_CANNOT_MANAGE_ADMINS_OTHER_COMPANY =
            "Cannot manage admins for another company";

    public static final String ERR_COMPANY_NOT_FOUND = "Company not found";
    public static final String ERR_COMPANY_SETTINGS_NOT_CONFIGURED = "Company settings not configured";
    public static final String ERR_USER_NOT_FOUND = "User not found";
    public static final String ERR_EMPLOYEE_NOT_FOUND = "Employee not found";
    public static final String ERR_EMPLOYEE_NOT_FOUND_WITH_ID = "Employee not found: %s";
    public static final String ERR_PROFILE_NOT_FOUND = "Profile not found";
    public static final String ERR_ROLE_NOT_FOUND = "Role not found";
    public static final String ERR_STATUS_NOT_FOUND = "Status not found";
    public static final String ERR_DEPARTMENT_NOT_FOUND = "Department not found";
    public static final String ERR_DESIGNATION_NOT_FOUND = "Designation not found";
    public static final String ERR_HOLIDAY_NOT_FOUND = "Holiday not found";
    public static final String ERR_LEAVE_TYPE_NOT_FOUND = "Leave type not found";
    public static final String ERR_LEAVE_REQUEST_NOT_FOUND = "Leave request not found";
    public static final String ERR_ADVANCE_NOT_FOUND = "Advance not found";
    public static final String ERR_ATTENDANCE_NOT_FOUND = "Attendance not found";
    public static final String ERR_NO_CHECKIN_TODAY = "No check-in found for today";
    public static final String ERR_NO_ATTENDANCE_TODAY = "No attendance recorded for today";
    public static final String ERR_ADJUSTMENT_NOT_FOUND = "Adjustment not found";
    public static final String ERR_PAYSLIP_NOT_FOUND = "Payslip not found";
    public static final String ERR_SHIFT_NOT_FOUND = "Shift not found";
    public static final String ERR_SHIFT_NOT_FOUND_WITH_ID = "Shift not found: %s";
    public static final String ERR_ROTATION_NOT_FOUND = "Rotation not found";
    public static final String ERR_MEMBER_NOT_ON_ROTATION = "Member not found on this rotation";
    public static final String ERR_NO_OPEN_DRAFT = "No open draft for this rotation";
    public static final String ERR_DRAFT_ROW_NOT_FOUND = "Draft row not found for employee";
    public static final String ERR_ACTIONING_USER_NOT_FOUND = "Actioning user not found";
    public static final String ERR_APPROVING_USER_NOT_FOUND = "Approving user not found";
    public static final String ERR_CREATOR_USER_NOT_FOUND = "Creator user not found";
    public static final String ERR_GENERATING_USER_NOT_FOUND = "Generating user not found";
    public static final String ERR_MARKER_USER_NOT_FOUND = "Marker user not found";

    public static final String ERR_EMPLOYEE_NOT_IN_COMPANY = "Employee does not belong to this company";
    public static final String ERR_EMPLOYEE_NOT_IN_YOUR_COMPANY = "Employee does not belong to your company";
    public static final String ERR_EMPLOYEE_LABEL_NOT_IN_COMPANY = "%s does not belong to this company";
    public static final String ERR_NO_ACCESS_TO_EMPLOYEE = "You do not have access to this employee";
    public static final String ERR_VIEW_OWN_SHIFT_ONLY = "You can only view your own shift";
    public static final String ERR_CANCEL_OWN_LEAVES_ONLY = "You can only cancel your own leaves";
    public static final String ERR_CANCEL_OWN_ADVANCES_ONLY = "You can only cancel your own advances";
    public static final String ERR_NOT_ALLOWED_ASSIGN_ROLES = "Not allowed to assign roles";

    public static final String ERR_INVALID_OR_EXPIRED_REFRESH = "Invalid or expired refresh token";
    public static final String ERR_NOT_A_REFRESH_TOKEN = "Provided token is not a refresh token";
    public static final String ERR_REFRESH_TOKEN_USER_MISMATCH = "Refresh token does not match user";
    public static final String ERR_REFRESH_TOKEN_REVOKED = "Refresh token has been revoked";
    public static final String ERR_OLD_PASSWORD_INCORRECT = "Old password is incorrect";
    public static final String ERR_PASSWORDS_DO_NOT_MATCH = "Passwords do not match";
    public static final String ERR_NEW_PASSWORD_SAME_AS_OLD = "New password must be different from old password";
    public static final String ERR_ACCOUNT_LOCKED =
            "Account temporarily locked due to too many failed attempts. Try again after 30 minutes.";
    public static final String ERR_INVALID_CREDENTIALS_REMAINING =
            "Invalid mobile or password. %d attempts remaining.";
    public static final String ERR_ACCOUNT_TERMINATED = "Your account has been terminated";
    public static final String ERR_ACCOUNT_RESIGNED = "Your account has been resigned";
    public static final String ERR_ACCOUNT_SUSPENDED = "Your account has been suspended";
    public static final String ERR_ACCOUNT_INACTIVE = "Your account is inactive";
    public static final String ERR_COMPANY_ACCOUNT_INACTIVE =
            "Your company account is inactive. Please contact support.";
    public static final String ERR_ACCOUNT_NO_STATUS =
            "Your account has no status. Please contact your administrator.";

    public static final String ERR_PAGE_INDEX_NEGATIVE = "Page index must not be less than zero";
    public static final String ERR_PAGE_MUST_BE_ZERO_OR_GREATER = "Page must be zero or greater";
    public static final String ERR_PAGE_SIZE_RANGE = "Size must be between 1 and %d";
    public static final String ERR_MONTH_YEAR_REQUIRED = "month and year are required";
    public static final String ERR_MONTH_RANGE = "Month must be between 1 and 12";
    public static final String ERR_YEAR_REQUIRED = "year is required";
    public static final String ERR_YEAR_OUT_OF_RANGE = "Year is out of range";
    public static final String ERR_PROVIDE_BOTH_MONTH_YEAR = "Provide both month and year, or omit both";
    public static final String ERR_INVALID_DATE_FORMAT = "Invalid date format";
    public static final String ERR_TO_BEFORE_FROM = "To date cannot be before from date";
    public static final String ERR_EFFECTIVE_FROM_TOO_FAR =
            "Effective from cannot be more than 1 year in the future";

    public static final String ERR_FULL_NAME_REQUIRED = "Full name is required";
    public static final String ERR_ROLE_REQUIRED = "Role is required";
    public static final String ERR_DEFAULT_ADMIN_ORG_MISSING =
            "Default Administration department / Administrator designation missing";
    public static final String ERR_CANNOT_ASSIGN_SUPERADMIN = "Cannot assign SUPERADMIN";
    public static final String ERR_CANNOT_CHANGE_SUPERADMIN =
            "Cannot change SUPERADMIN via company admin APIs";
    public static final String ERR_CANNOT_RESET_SUPERADMIN_PASSWORD =
            "Cannot reset password for a SUPERADMIN account";
    public static final String ERR_CANNOT_REVOKE_LAST_ADMIN = "Cannot revoke the last company admin";
    public static final String ERR_USER_NOT_COMPANY_ADMIN = "User is not a company admin";
    public static final String ERR_USER_ALREADY_ADMIN = "User is already a company admin";
    public static final String ERR_FIELD_ALREADY_ADMIN = "Already an admin";
    public static final String ERR_DEVICE_SERIAL_IN_USE =
            "Device serial already registered to another company";
    public static final String ERR_FIELD_DEVICE_SERIAL_IN_USE = "Already in use";
    public static final String ERR_CANNOT_ASSIGN_NO_COMPANY =
            "Cannot assign %s. Employee has no company.";

    public static final String ERR_DEPT_NAME_EXISTS = "Department with this name already exists";
    public static final String ERR_DESIGNATION_NAME_EXISTS = "Designation with this name already exists";
    public static final String ERR_LEAVE_TYPE_NAME_EXISTS = "Leave type with this name already exists";
    public static final String ERR_HOLIDAY_DATE_EXISTS = "A holiday already exists on this date";
    public static final String ERR_SHIFT_NAME_EXISTS = "Shift with this name already exists";
    public static final String ERR_ROTATION_NAME_EXISTS = "Rotation with this name already exists";
    public static final String ERR_CANNOT_REACTIVATE_SHIFT_NAME =
            "Cannot reactivate. Another shift already uses the name '%s'.";
    public static final String ERR_CANNOT_UPDATE_INACTIVE_SHIFT =
            "Cannot update an inactive shift. Reactivate it first.";
    public static final String ERR_CANNOT_ASSIGN_INACTIVE_SHIFT = "Cannot assign an inactive shift";
    public static final String ERR_CANNOT_PROPOSE_INACTIVE_SHIFT = "Cannot propose an inactive shift";
    public static final String ERR_SHIFT_INACTIVE_WITH_ID = "Shift %s is inactive";
    public static final String ERR_HALF_DAY_HOURS_EXCEED_FULL =
            "Half day hours cannot exceed full day hours";
    public static final String ERR_CLEAR_THROUGH_BEFORE_EFFECTIVE =
            "clearThrough cannot be before effectiveFrom";
    public static final String ERR_EFFECTIVE_AFTER_PERIOD_END =
            "effectiveFrom cannot be after the draft period end (%s)";

    public static final String ERR_WEEK_OFF_REQUIRED = "weekOffDays (or legacy weekOffDay) is required";
    public static final String ERR_AT_LEAST_ONE_WEEK_OFF = "At least one week-off day is required";
    public static final String ERR_UNKNOWN_DEVICE = "Unknown device";
    public static final String ERR_INVALID_DEVICE_SECRET = "Invalid device secret";

    public static final String ERR_ALREADY_CHECKED_IN = "Already checked in. Please check out first.";
    public static final String ERR_NOT_CHECKED_IN = "Not checked in. Please check in first.";
    public static final String ERR_CANNOT_CHECKIN_WEEK_OFF = "Cannot check in on week off";
    public static final String ERR_CANNOT_CHECKIN_HOLIDAY = "Cannot check in on holiday";
    public static final String ERR_CANNOT_MARK_WEEK_OFF = "Cannot mark attendance on week off";
    public static final String ERR_CANNOT_MARK_HOLIDAY = "Cannot mark attendance on holiday";
    public static final String ERR_OVERTIME_NEGATIVE = "overtimeHours cannot be negative";

    public static final String ERR_LEAVE_ALREADY_EXISTS_DATES =
            "You already have a leave request for these dates";
    public static final String ERR_LEAVE_NOT_PENDING = "Leave is not pending";
    public static final String ERR_LEAVE_ALREADY_CANCELLED_OR_REJECTED =
            "Leave already cancelled or rejected";
    public static final String ERR_LEAVE_DATES_TOO_OLD =
            "Cannot apply leave for dates older than 30 days";
    public static final String ERR_HALF_DAY_NOT_ALLOWED = "Half day is not allowed for this leave type";
    public static final String ERR_HALF_DAY_SINGLE_DAY = "Half day must be a single day";
    public static final String ERR_HALF_DAY_TYPE_REQUIRED = "Half day type is required for half-day leave";
    public static final String ERR_HALF_DAY_NON_WORKING =
            "Half-day leave cannot be applied on a non-working day";
    public static final String ERR_NO_WORKING_DAYS_IN_RANGE = "Selected date range has no working days";
    public static final String ERR_INSUFFICIENT_LEAVE_BALANCE = "Insufficient leave balance";
    public static final String ERR_INSUFFICIENT_LEAVE_TO_APPROVE = "Insufficient leave balance to approve";
    public static final String ERR_REJECT_REASON_LEAVE_REQUIRED =
            "Reject reason is required when rejecting a leave";
    public static final String ERR_STATUS_APPROVED_OR_REJECTED = "Status must be APPROVED or REJECTED";
    public static final String ERR_CANNOT_DELETE_LEAVE_TYPE_BALANCES =
            "Cannot delete leave type: %d employee balance(s) exist. Deactivate or reassign balances instead.";
    public static final String ERR_CANNOT_DELETE_LEAVE_TYPE_REQUESTS =
            "Cannot delete leave type: %d leave request(s) reference it.";
    public static final String ERR_FIELD_BALANCES_EXIST = "Balances exist";
    public static final String ERR_FIELD_LEAVE_REQUESTS_EXIST = "Leave requests exist";

    public static final String ERR_PENDING_ADVANCE_EXISTS =
            "You already have a pending advance request";
    public static final String ERR_ADVANCE_NOT_PENDING = "Advance is not pending";
    public static final String ERR_ONLY_PENDING_ADVANCE_CANCEL =
            "Only pending advances can be cancelled";
    public static final String ERR_REJECT_REASON_ADVANCE_REQUIRED =
            "Reject reason is required when rejecting an advance";
    public static final String ERR_DEDUCT_MONTH_REQUIRED = "Deduct from month is required when approving";
    public static final String ERR_DEDUCT_YEAR_REQUIRED = "Deduct from year is required when approving";
    public static final String ERR_INSTALLMENT_COUNT_REQUIRED =
            "Installment count is required when approving (3 to 6)";
    public static final String ERR_INSTALLMENT_COUNT_RANGE =
            "Installment count must be 3, 4, 5, or 6";
    public static final String ERR_INSTALLMENT_EXCEEDS_SALARY =
            "Each installment must be less than or equal to the employee's monthly salary package. "
                    + "Choose more installments.";
    public static final String ERR_SALARY_STRUCTURE_REQUIRED_FOR_ADVANCE =
            "Employee has no salary structure; cannot approve advance recovery schedule";
    public static final String ERR_CANNOT_ACTION_OWN_ADVANCE =
            "You cannot approve or reject your own advance request. "
                    + "Please ask another HR or Admin to action it.";

    public static final String ERR_ADJUSTMENT_AMOUNT_POSITIVE =
            "Adjustment amount must be greater than zero";
    public static final String ERR_ADJUSTMENT_TYPE_REQUIRED = "Adjustment type is required";
    public static final String ERR_ADJUSTMENT_TYPE_INVALID =
            "Adjustment type must be ADDITION or DEDUCTION";
    public static final String ERR_CANNOT_DELETE_ADJUSTMENT_PAID =
            "Cannot delete adjustment for paid payroll";
    public static final String ERR_ALREADY_MARKED_PAID = "Already marked as paid";

    public static final String ERR_ROTATION_NEEDS_TWO_SHIFTS =
            "Rotation needs at least 2 shifts in the cycle";
    public static final String ERR_ROTATION_CYCLE_TWO_SHIFTS =
            "Rotation cycle requires at least 2 shifts";
    public static final String ERR_ADD_MEMBERS_BEFORE_DRAFT =
            "Add members before generating a draft";
    public static final String ERR_DRAFT_HAS_NO_ROWS = "Draft has no rows to confirm";
    public static final String ERR_PERIOD_UNIT_REQUIRED = "periodUnit is required";
    public static final String ERR_PERIOD_LENGTH_MIN = "periodLength must be >= 1";
    public static final String ERR_EMPLOYEE_ALREADY_ON_ROTATION =
            "%s is already on rotation '%s'";
    public static final String ERR_USER_NO_LONGER_EXISTS = "User no longer exists";
    public static final String ERR_ROLE_NOT_CONFIGURED = "Role '%s' is not configured";
    public static final String ERR_STATUS_NOT_CONFIGURED = "'%s' status is not configured";
    public static final String ERR_COMPANY_INACTIVE_OR_MISSING = "Company is inactive or does not exist";
    public static final String ERR_LEAVE_BALANCE_NOT_INITIALIZED = "Leave balance not initialized";

    public static String autoCheckoutProcessed(int count) {
        return String.format(MSG_AUTO_CHECKOUT_PROCESSED, count);
    }

    public static String requiredParameterMissing(String parameterName) {
        return String.format(MSG_REQUIRED_PARAM_MISSING, parameterName);
    }

    public static String employeeNotFoundWithId(Object id) {
        return String.format(ERR_EMPLOYEE_NOT_FOUND_WITH_ID, id);
    }

    public static String shiftNotFoundWithId(Object id) {
        return String.format(ERR_SHIFT_NOT_FOUND_WITH_ID, id);
    }

    public static String shiftInactiveWithId(Object id) {
        return String.format(ERR_SHIFT_INACTIVE_WITH_ID, id);
    }

    public static String pageSizeOutOfRange(int maxPageSize) {
        return String.format(ERR_PAGE_SIZE_RANGE, maxPageSize);
    }

    public static String employeeLabelNotInCompany(String label) {
        return String.format(ERR_EMPLOYEE_LABEL_NOT_IN_COMPANY, label);
    }

    public static String employeeAlreadyOnRotation(String label, String rotationName) {
        return String.format(ERR_EMPLOYEE_ALREADY_ON_ROTATION, label, rotationName);
    }

    public static String effectiveFromAfterPeriodEnd(Object periodEnd) {
        return String.format(ERR_EFFECTIVE_AFTER_PERIOD_END, periodEnd);
    }

    public static String cannotReactivateShiftName(String name) {
        return String.format(ERR_CANNOT_REACTIVATE_SHIFT_NAME, name);
    }

    public static String cannotAssignNoCompany(String assignment) {
        return String.format(ERR_CANNOT_ASSIGN_NO_COMPANY, assignment);
    }

    public static String invalidCredentialsRemaining(int remaining) {
        return String.format(ERR_INVALID_CREDENTIALS_REMAINING, remaining);
    }

    public static String cannotDeleteLeaveTypeBalances(long count) {
        return String.format(ERR_CANNOT_DELETE_LEAVE_TYPE_BALANCES, count);
    }

    public static String cannotDeleteLeaveTypeRequests(long count) {
        return String.format(ERR_CANNOT_DELETE_LEAVE_TYPE_REQUESTS, count);
    }

    public static String roleNotConfigured(String roleName) {
        return String.format(ERR_ROLE_NOT_CONFIGURED, roleName);
    }

    public static String statusNotConfigured(String statusName) {
        return String.format(ERR_STATUS_NOT_CONFIGURED, statusName);
    }
}
