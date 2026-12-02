package com.hrapp.repository;

import com.hrapp.entity.Advance;
import com.hrapp.enums.AdvanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AdvanceRepository extends JpaRepository<Advance, Long> {

    /**
     * Legacy one-shot advances ({@code installmentCount} null) scheduled for the
     * given month and not yet recovered. Installment advances are handled via
     * {@code advance_installments}.
     */
    @Query("SELECT a FROM Advance a WHERE a.user.id = :userId "
            + "AND a.deductFromMonth = :deductFromMonth "
            + "AND a.deductFromYear = :deductFromYear "
            + "AND a.status = :status "
            + "AND a.isRecovered = :isRecovered "
            + "AND a.installmentCount IS NULL")
    List<Advance> findLegacyRecoverableForMonth(
            @Param("userId") Long userId,
            @Param("deductFromMonth") Integer deductFromMonth,
            @Param("deductFromYear") Integer deductFromYear,
            @Param("status") AdvanceStatus status,
            @Param("isRecovered") Boolean isRecovered);

    /**
     * Employee-side history feed — newest request first. JOIN FETCH on user
     * and approvedBy so response building doesn't trigger lazy loads.
     */
    @Query("SELECT a FROM Advance a " +
            "JOIN FETCH a.user " +
            "LEFT JOIN FETCH a.approvedBy " +
            "WHERE a.user.id = :userId " +
            "ORDER BY a.createdAt DESC")
    List<Advance> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);

    /** Used by the request-advance pre-check to block duplicate PENDING requests. */
    @Query("SELECT a FROM Advance a " +
            "JOIN FETCH a.user " +
            "LEFT JOIN FETCH a.approvedBy " +
            "WHERE a.user.id = :userId AND a.status = :status")
    List<Advance> findByUserIdAndStatus(
            @Param("userId") Long userId,
            @Param("status") AdvanceStatus status);

    long countByUserIdAndStatus(Long userId, AdvanceStatus status);

    /** Admin/HR pending queue — newest first (web list default). */
    @Query("SELECT a FROM Advance a " +
            "JOIN FETCH a.user u " +
            "LEFT JOIN FETCH a.approvedBy " +
            "WHERE u.company.id = :companyId AND a.status = :status " +
            "ORDER BY a.createdAt DESC")
    List<Advance> findByUser_CompanyIdAndStatus(
            @Param("companyId") Long companyId,
            @Param("status") AdvanceStatus status);

    /** Paginated variant for the admin pending queue. */
    @EntityGraph(attributePaths = {"user", "approvedBy"})
    Page<Advance> findByUser_CompanyIdAndStatus(
            Long companyId, AdvanceStatus status, Pageable pageable);

    /**
     * Pending queue excluding the caller's own requests (same idea as leave pending).
     */
    @EntityGraph(attributePaths = {"user", "approvedBy"})
    Page<Advance> findByUser_CompanyIdAndStatusAndUser_IdNot(
            Long companyId, AdvanceStatus status, Long excludeUserId, Pageable pageable);

    /** Pending-queue size for the ops dashboard badge. */
    long countByUser_CompanyIdAndStatus(Long companyId, AdvanceStatus status);

    /** Full company history — newest first. */
    @Query("SELECT a FROM Advance a " +
            "JOIN FETCH a.user u " +
            "LEFT JOIN FETCH a.approvedBy " +
            "WHERE u.company.id = :companyId " +
            "ORDER BY a.createdAt DESC")
    List<Advance> findByUser_CompanyIdOrderByCreatedAtDesc(@Param("companyId") Long companyId);

    /** Paginated company history. Default order is encoded in the method name. */
    @EntityGraph(attributePaths = {"user", "approvedBy"})
    Page<Advance> findByUser_CompanyIdOrderByCreatedAtDesc(Long companyId, Pageable pageable);

    /** Company advances with optional status / employee filters (newest first via Pageable sort). */
    @EntityGraph(attributePaths = {"user", "approvedBy"})
    @Query("SELECT a FROM Advance a WHERE a.user.company.id = :companyId "
            + "AND (:status IS NULL OR a.status = :status) "
            + "AND (:employeeId IS NULL OR a.user.id = :employeeId)")
    Page<Advance> findCompanyFiltered(
            @Param("companyId") Long companyId,
            @Param("status") AdvanceStatus status,
            @Param("employeeId") Long employeeId,
            Pageable pageable);
}
