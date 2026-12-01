package com.hrapp.controller;

import com.hrapp.ApiResponse;
import com.hrapp.constant.CommonConstants;
import com.hrapp.dto.request.CreateEmployeeRequest;
import com.hrapp.dto.request.UpdateEmployeeRequest;
import com.hrapp.dto.request.UpdateEmployeeStatusRequest;
import com.hrapp.dto.response.EmployeeResponse;
import com.hrapp.dto.response.EmployeeSetupResponse;
import com.hrapp.dto.response.PageResponse;
import com.hrapp.dto.response.SalaryAdjustmentResponse;
import com.hrapp.dto.response.SalaryStructureResponse;
import com.hrapp.service.EmployeeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/employees")
@RequiredArgsConstructor
@Tag(name = "03. Employee Management")
public class EmployeeController {

    private final EmployeeService employeeService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> createEmployee(
            @Valid @RequestBody CreateEmployeeRequest request) {
        EmployeeResponse response = employeeService.createEmployee(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, CommonConstants.MSG_EMPLOYEE_CREATED));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<PageResponse<EmployeeResponse>>> getAllEmployees(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long statusId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResponse<EmployeeResponse> employees =
                employeeService.getAllEmployees(departmentId, statusId, search, page, size);
        return ResponseEntity.ok(ApiResponse.success(employees, CommonConstants.MSG_EMPLOYEES_RETRIEVED));
    }

    /** Create/edit form dropdowns. Declared before {@code /{id}}. */
    @GetMapping("/setup")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<EmployeeSetupResponse>> getEmployeeSetup() {
        EmployeeSetupResponse response = employeeService.getEmployeeSetup();
        return ResponseEntity.ok(ApiResponse.success(response, CommonConstants.MSG_EMPLOYEE_SETUP_RETRIEVED));
    }

    /** Logged-in user's own employee record. Declared before {@code /{id}}. */
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getMyProfile() {
        EmployeeResponse response = employeeService.getMyProfile();
        return ResponseEntity.ok(ApiResponse.success(response, CommonConstants.MSG_PROFILE_RETRIEVED));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getEmployeeById(@PathVariable Long id) {
        EmployeeResponse response = employeeService.getEmployeeById(id);
        return ResponseEntity.ok(ApiResponse.success(response, CommonConstants.MSG_EMPLOYEE_RETRIEVED));
    }

    /** Same payload as {@code GET /payroll/salary-structure/{userId}}. */
    @GetMapping("/{id}/salary-structure")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<List<SalaryStructureResponse>>> getEmployeeSalaryStructure(
            @PathVariable("id") Long id) {
        List<SalaryStructureResponse> data = employeeService.getEmployeeSalaryStructure(id);
        return ResponseEntity.ok(ApiResponse.success(data, CommonConstants.MSG_SALARY_STRUCTURES_FETCHED));
    }

    /**
     * Pass {@code month} and {@code year} together for one month,
     * or omit both for the full adjustment history.
     */
    @GetMapping("/{id}/adjustments")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<List<SalaryAdjustmentResponse>>> getEmployeeAdjustments(
            @PathVariable("id") Long id,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {
        List<SalaryAdjustmentResponse> data = employeeService.getEmployeeAdjustments(id, month, year);
        return ResponseEntity.ok(ApiResponse.success(data, CommonConstants.MSG_ADJUSTMENTS_FETCHED));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEmployeeRequest request) {
        EmployeeResponse response = employeeService.updateEmployee(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, CommonConstants.MSG_EMPLOYEE_UPDATED));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> updateEmployeeStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEmployeeStatusRequest request) {
        EmployeeResponse response = employeeService.updateEmployeeStatus(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, CommonConstants.MSG_EMPLOYEE_STATUS_UPDATED));
    }

    /**
     * Issues a new one-time temporary password for the employee.
     * Response includes {@code temporaryPassword}; show it once to HR/Admin.
     */
    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> resetEmployeePassword(@PathVariable Long id) {
        EmployeeResponse response = employeeService.resetEmployeePassword(id);
        return ResponseEntity.ok(ApiResponse.success(response, CommonConstants.MSG_PASSWORD_RESET));
    }
}
