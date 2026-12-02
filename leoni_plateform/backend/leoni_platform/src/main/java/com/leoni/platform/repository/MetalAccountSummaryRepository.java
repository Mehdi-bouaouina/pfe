package com.leoni.platform.repository;

import com.leoni.platform.entity.MetalAccountSummary;
import com.leoni.platform.entity.SourceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MetalAccountSummaryRepository extends JpaRepository<MetalAccountSummary, Long> {

    Optional<MetalAccountSummary> findByMetalNameIgnoreCaseAndAccountNameIgnoreCaseAndSourceTypeAndPeriodMonthAndPeriodYear(
            String metalName,
            String accountName,
            SourceType sourceType,
            Integer periodMonth,
            Integer periodYear
    );

    List<MetalAccountSummary> findByMetalNameIgnoreCaseAndPeriodMonthAndPeriodYearOrderByAccountNameAsc(
            String metalName,
            Integer periodMonth,
            Integer periodYear
    );

    List<MetalAccountSummary> findByMetalNameIgnoreCaseAndSourceTypeAndPeriodMonthAndPeriodYearOrderByAccountNameAsc(
            String metalName,
            SourceType sourceType,
            Integer periodMonth,
            Integer periodYear
    );

    List<MetalAccountSummary> findBySourceType(SourceType sourceType);

    List<MetalAccountSummary> findByMetalNameIgnoreCaseOrderByAccountNameAsc(String metalName);

    List<MetalAccountSummary> findByMetalNameIgnoreCaseAndSourceTypeOrderByAccountNameAsc(
            String metalName,
            SourceType sourceType
    );

    // 🔥 FIX MEMORY PROBLEM (bulk delete)
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        DELETE FROM MetalAccountSummary s
        WHERE UPPER(s.metalName) = UPPER(:metalName)
        AND s.sourceType = :sourceType
        AND s.periodMonth = :periodMonth
        AND s.periodYear = :periodYear
    """)
    void deleteByMetalNameIgnoreCaseAndSourceTypeAndPeriodMonthAndPeriodYear(
            @Param("metalName") String metalName,
            @Param("sourceType") SourceType sourceType,
            @Param("periodMonth") Integer periodMonth,
            @Param("periodYear") Integer periodYear
    );
    @Query("""
    select count(distinct upper(m.accountName))
    from MetalAccountSummary m
    where m.sourceType = :sourceType
      and m.accountName is not null
      and trim(m.accountName) <> ''
""")
    Long countDistinctAccountsBySourceType(
            @Param("sourceType") SourceType sourceType
    );

    @Query("""
    select coalesce(sum(m.totalWeight), 0)
    from MetalAccountSummary m
    where m.sourceType = :sourceType
""")
    Double sumTotalWeightBySourceType(
            @Param("sourceType") SourceType sourceType
    );

}