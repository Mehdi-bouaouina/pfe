package com.leoni.platform.repository;

import com.leoni.platform.entity.PartMetalGlobal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface PartMetalGlobalRepository extends JpaRepository<PartMetalGlobal, Long> {

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM PartMetalGlobal g WHERE UPPER(TRIM(g.metalName)) = UPPER(TRIM(:metalName))")
    void deleteByMetalName(@Param("metalName") String metalName);
}