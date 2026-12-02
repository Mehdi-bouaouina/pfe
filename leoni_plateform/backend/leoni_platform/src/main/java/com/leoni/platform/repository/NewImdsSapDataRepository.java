package com.leoni.platform.repository;

import com.leoni.platform.entity.NewImdsSapData;
import com.leoni.platform.entity.SourceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NewImdsSapDataRepository extends JpaRepository<NewImdsSapData, Long> {

    List<NewImdsSapData> findBySourceTypeOrderByPartNumberAsc(SourceType sourceType);

    void deleteBySourceFileName(String sourceFileName);
}