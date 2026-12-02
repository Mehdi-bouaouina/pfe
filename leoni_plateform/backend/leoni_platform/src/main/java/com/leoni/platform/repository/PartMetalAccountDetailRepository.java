package com.leoni.platform.repository;

import com.leoni.platform.entity.PartMetalAccountDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface PartMetalAccountDetailRepository extends JpaRepository<PartMetalAccountDetail, Long> {

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM PartMetalAccountDetail d WHERE UPPER(d.metalName) = UPPER(:metalName)")
    void deleteByMetalNameIgnoreCase(@Param("metalName") String metalName);

    @Query(value = """
        select
            upper(p.part_number) as part_number,
            upper(d.metal_name) as metal_name,
            d.source_type as source_type,
            string_agg(distinct d.account_name, ', ' order by d.account_name) as accounts
        from part_metal_account_details d
        join parts p on d.part_id = p.id
        where upper(p.part_number) in (:partNumbers)
          and d.value is not null
          and d.value > 0
        group by upper(p.part_number), upper(d.metal_name), d.source_type
    """, nativeQuery = true)
    List<Object[]> findAccountsForRows(@Param("partNumbers") List<String> partNumbers);
}