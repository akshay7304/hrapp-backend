package com.hrapp.repository;

import com.hrapp.entity.AdvanceInstallment;
import com.hrapp.enums.AdvanceInstallmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface AdvanceInstallmentRepository extends JpaRepository<AdvanceInstallment, Long> {

    List<AdvanceInstallment> findByAdvanceIdOrderByInstallmentNoAsc(Long advanceId);

    @Query("SELECT i FROM AdvanceInstallment i JOIN FETCH i.advance "
            + "WHERE i.advance.id IN :advanceIds "
            + "ORDER BY i.advance.id ASC, i.installmentNo ASC")
    List<AdvanceInstallment> findByAdvanceIdInOrderByInstallmentNoAsc(
            @Param("advanceIds") Collection<Long> advanceIds);

    @EntityGraph(attributePaths = {"advance", "advance.user"})
    @Query("SELECT i FROM AdvanceInstallment i "
            + "WHERE i.advance.user.id = :userId "
            + "AND i.month = :month AND i.year = :year "
            + "AND i.status = :status")
    List<AdvanceInstallment> findPendingForUserMonth(
            @Param("userId") Long userId,
            @Param("month") Integer month,
            @Param("year") Integer year,
            @Param("status") AdvanceInstallmentStatus status);
}
