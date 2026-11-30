package com.hrapp.controller;

import com.hrapp.ApiResponse;
import com.hrapp.constant.CommonConstants;
import com.hrapp.dto.request.ManualAttendanceRequest;
import com.hrapp.dto.request.SetOvertimeRequest;
import com.hrapp.dto.response.AttendanceResponse;
import com.hrapp.dto.response.PageResponse;
import com.hrapp.service.AttendanceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/attendance")
@RequiredArgsConstructor
@Tag(name = "09. Attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    /**
     * FE GUIDANCE - Multiple punch support:
     * - Call check-in when employee starts or resumes work
     * - Call check-out when employee stops work (any time while checked in)
     * - After checkout, employee can check in again the same day
     * - Use isCheckedIn for the home-screen button:
     *   isCheckedIn = true → show "Check Out"
     *   isCheckedIn = false → show "Check In"
     * - Show punches list so employee can see all sessions
     * - workedHours and overtimeHours are exact durations HH:MM:SS (e.g. 08:29:57)
     *   summed from IN→OUT pairs; gaps between sessions are excluded
     * - Do NOT show attendance.status on home screen (reports only)
     */
    @PostMapping("/check-in")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> checkIn() {
        AttendanceResponse response = attendanceService.checkIn();
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, CommonConstants.MSG_CHECKED_IN));
    }

    /**
     * FE GUIDANCE:
     * Employee may check out at any time while isCheckedIn = true.
     * Multiple check-in/check-out cycles per day are allowed.
     */
    @PostMapping("/check-out")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> checkOut() {
        AttendanceResponse response = attendanceService.checkOut();
        return ResponseEntity.ok(ApiResponse.success(response, CommonConstants.MSG_CHECKED_OUT));
    }

    @GetMapping("/today")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> getTodayAttendance() {
        AttendanceResponse response = attendanceService.getTodayAttendance();
        return ResponseEntity.ok(ApiResponse.success(response, CommonConstants.MSG_TODAY_ATTENDANCE_RETRIEVED));
    }

    @GetMapping("/my-history")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<ApiResponse<PageResponse<AttendanceResponse>>> getMyAttendanceHistory(
            @RequestParam int month,
            @RequestParam int year,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<AttendanceResponse> history =
                attendanceService.getMyAttendanceHistory(month, year, page, size);
        return ResponseEntity.ok(ApiResponse.success(history, CommonConstants.MSG_ATTENDANCE_HISTORY_RETRIEVED));
    }

    @GetMapping("/company/today")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<PageResponse<AttendanceResponse>>> getCompanyAttendanceToday(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<AttendanceResponse> attendance =
                attendanceService.getCompanyAttendanceToday(page, size);
        return ResponseEntity.ok(ApiResponse.success(attendance, CommonConstants.MSG_COMPANY_ATTENDANCE_RETRIEVED));
    }

    @GetMapping("/employee/{id}/history")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<PageResponse<AttendanceResponse>>> getEmployeeAttendanceHistory(
            @PathVariable("id") Long employeeId,
            @RequestParam int month,
            @RequestParam int year,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<AttendanceResponse> history =
                attendanceService.getEmployeeAttendanceHistory(employeeId, month, year, page, size);
        return ResponseEntity.ok(ApiResponse.success(history, CommonConstants.MSG_EMPLOYEE_ATTENDANCE_HISTORY_RETRIEVED));
    }

    @PostMapping("/manual")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> markManualAttendance(
            @Valid @RequestBody ManualAttendanceRequest request) {
        AttendanceResponse response = attendanceService.markManualAttendance(request);
        return ResponseEntity.ok(ApiResponse.success(response, CommonConstants.MSG_MANUAL_ATTENDANCE_RECORDED));
    }

    @PostMapping("/{attendanceId}/overtime")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<AttendanceResponse>> setOvertime(
            @PathVariable Long attendanceId,
            @Valid @RequestBody SetOvertimeRequest request) {
        AttendanceResponse response = attendanceService.setOvertime(attendanceId, request);
        return ResponseEntity.ok(ApiResponse.success(response, CommonConstants.MSG_OVERTIME_UPDATED));
    }

    @PostMapping("/auto-checkout")
    @PreAuthorize("hasAnyRole('SUPERADMIN','ADMIN','HR')")
    public ResponseEntity<ApiResponse<String>> triggerAutoCheckout(
            @RequestParam(required = false) Long companyId) {
        int count = attendanceService.autoCheckoutMissedForCaller(companyId);
        return ResponseEntity.ok(ApiResponse.success(
                null,
                CommonConstants.autoCheckoutProcessed(count)));
    }
}
