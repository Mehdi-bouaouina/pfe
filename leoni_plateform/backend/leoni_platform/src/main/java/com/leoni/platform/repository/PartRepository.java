package com.leoni.platform.repository;

import com.leoni.platform.dto.PartResponseDto;
import com.leoni.platform.entity.FileType;
import com.leoni.platform.entity.Part;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PartRepository extends JpaRepository<Part, Long> {

    Optional<Part> findByPartNumberAndFileType(String partNumber, FileType fileType);

    List<Part> findByPartNumberInAndFileType(Collection<String> partNumbers, FileType fileType);

    @Query("""
    SELECT new com.leoni.platform.dto.PartResponseDto(
        p.id, p.systemName, p.partNumber, p.leoniPNumber, p.partName,
        p.plant, p.region, p.supplierPn, p.materialGroup, p.quantity,
        p.mdmNumber, p.status, CAST(p.fileType as string),
        c.name, s.supplierNumber, s.supplierName, s.motherCompany,
        COALESCE(a.accountName, s.motherCompany, s.supplierName, 'UNKNOWN')
    )
    FROM Part p
    LEFT JOIN p.category c
    LEFT JOIN p.supplier s
    LEFT JOIN p.account a
    WHERE (:search IS NULL OR :search = '' OR
           LOWER(COALESCE(p.systemName, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
           LOWER(COALESCE(p.partNumber, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
           LOWER(COALESCE(p.leoniPNumber, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
           LOWER(COALESCE(p.partName, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
           LOWER(COALESCE(p.region, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
           LOWER(COALESCE(s.supplierName, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR
           LOWER(COALESCE(p.mdmNumber, '')) LIKE LOWER(CONCAT('%', :search, '%'))
    )
    AND (:plant IS NULL OR :plant = '' OR LOWER(COALESCE(p.plant, '')) = LOWER(:plant))
    AND (:fileType IS NULL OR p.fileType = :fileType)
    AND (:region IS NULL OR :region = '' OR LOWER(COALESCE(p.region, '')) = LOWER(:region))
    AND (:account IS NULL OR :account = '' OR LOWER(COALESCE(a.accountName, s.motherCompany, s.supplierName, 'UNKNOWN')) = LOWER(:account))
    AND (:supplierName IS NULL OR :supplierName = '' OR LOWER(COALESCE(s.supplierName, '')) = LOWER(:supplierName))
    AND (:category IS NULL OR :category = '' OR LOWER(COALESCE(c.name, '')) = LOWER(:category))
    """)
    Page<PartResponseDto> searchParts(
            @Param("search") String search,
            @Param("plant") String plant,
            @Param("fileType") FileType fileType,
            @Param("region") String region,
            @Param("account") String account,
            @Param("supplierName") String supplierName,
            @Param("category") String category,
            Pageable pageable
    );

    @Query("""
SELECT COUNT(DISTINCT p.supplier.id)
FROM Part p
WHERE p.supplier IS NOT NULL
""")
    Long countDistinctSupplierNames();
    @Query("""
SELECT COUNT(DISTINCT p.region)
FROM Part p
WHERE p.region IS NOT NULL
AND TRIM(p.region) <> ''
""")
    Long countDistinctRegions();

    @Query("""
SELECT COUNT(p)
FROM Part p
WHERE UPPER(p.status) = 'IMPORTED'
""")
    Long countImportedParts();



    @Query("SELECT DISTINCT p.plant FROM Part p WHERE p.plant IS NOT NULL AND p.plant <> '' ORDER BY p.plant")
    List<String> findDistinctPlants();

    @Query("SELECT DISTINCT p.region FROM Part p WHERE p.region IS NOT NULL AND p.region <> '' ORDER BY p.region")
    List<String> findDistinctRegions();

    @Query("""
SELECT DISTINCT COALESCE(a.accountName, s.motherCompany, s.supplierName, 'UNKNOWN')
FROM Part p
LEFT JOIN p.supplier s
LEFT JOIN p.account a
WHERE COALESCE(a.accountName, s.motherCompany, s.supplierName, 'UNKNOWN') <> 'UNKNOWN'
ORDER BY COALESCE(a.accountName, s.motherCompany, s.supplierName, 'UNKNOWN')
""")
    List<String> findDistinctAccounts();

    @Query("SELECT DISTINCT s.supplierName FROM Part p LEFT JOIN p.supplier s WHERE s.supplierName IS NOT NULL AND s.supplierName <> '' ORDER BY s.supplierName")
    List<String> findDistinctSupplierNames();

    @Query("SELECT DISTINCT c.name FROM Part p LEFT JOIN p.category c WHERE c.name IS NOT NULL AND c.name <> '' ORDER BY c.name")
    List<String> findDistinctCategories();

    long countByFileType(FileType fileType);
}