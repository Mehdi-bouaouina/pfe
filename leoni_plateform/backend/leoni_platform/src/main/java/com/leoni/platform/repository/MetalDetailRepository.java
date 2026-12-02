package com.leoni.platform.repository;

import com.leoni.platform.dto.MetalAccountWeightDto;
import com.leoni.platform.dto.MetalDetailResponseDto;
import com.leoni.platform.entity.MetalDetail;
import com.leoni.platform.entity.Part;
import com.leoni.platform.entity.SourceType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import org.springframework.data.jpa.repository.Modifying;

import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import com.leoni.platform.dto.MetalSummaryDto;


public interface MetalDetailRepository extends JpaRepository<MetalDetail, Long> {

    Optional<MetalDetail> findByPartAndMetalNameIgnoreCaseAndSourceType(
            Part part,
            String metalName,
            SourceType sourceType
    );

    List<MetalDetail> findByPart_Id(Long partId);

    List<MetalDetail> findByPart_PartNumber(String partNumber);

    List<MetalDetail> findByPart_PartNumberOrderByMetalNameAscSourceTypeAsc(String partNumber);

    Optional<MetalDetail> findByPart_PartNumberAndMetalNameIgnoreCaseAndSourceType(
            String partNumber,
            String metalName,
            SourceType sourceType
    );

    boolean existsByPart_PartNumber(String partNumber);

    List<MetalDetail> findByPartInAndMetalNameIgnoreCase(Collection<Part> parts, String metalName);

    @Query("""
        select coalesce(sum(md.weight), 0)
        from MetalDetail md
        where md.sourceType = :sourceType
    """)
    Double sumWeightBySourceType(@Param("sourceType") SourceType sourceType);

    @Query("""
        select coalesce(sum(md.weight), 0)
        from MetalDetail md
        where upper(md.metalName) = upper(:metalName)
          and md.sourceType = :sourceType
    """)
    Double sumWeightByMetalAndSourceType(
            @Param("metalName") String metalName,
            @Param("sourceType") SourceType sourceType
    );

    @Query("""
        select coalesce(sum(coalesce(md.weight, 0)), 0)
        from MetalDetail md
        join md.part p
        where upper(p.partNumber) = upper(:partNumber)
          and upper(md.metalName) = upper(:metalName)
          and md.sourceType = :sourceType
    """)
    Double sumWeightByPartNumberAndMetalAndSourceType(
            @Param("partNumber") String partNumber,
            @Param("metalName") String metalName,
            @Param("sourceType") SourceType sourceType
    );

    @Query("""
        SELECT md
        FROM MetalDetail md
        JOIN FETCH md.part p
        WHERE p.partNumber IN :partNumbers
    """)
    List<MetalDetail> findAllWithPartByPartNumbers(@Param("partNumbers") List<String> partNumbers);

    @Query("""
        select coalesce(sum(coalesce(md.weight, 0) * coalesce(p.quantity, 0)), 0)
        from MetalDetail md
        join md.part p
        where upper(p.partNumber) = upper(:partNumber)
          and upper(md.metalName) = upper(:metalName)
          and md.sourceType = :sourceType
    """)
    Double sumTechnicalTotalWeightByPartNumberAndMetal(
            @Param("partNumber") String partNumber,
            @Param("metalName") String metalName,
            @Param("sourceType") SourceType sourceType
    );

    @Query("""
        select new com.leoni.platform.dto.MetalAccountWeightDto(
            upper(coalesce(a.accountName, 'UNKNOWN')),
            coalesce(sum(md.weight), 0)
        )
        from MetalDetail md
        join md.part p
        left join p.account a
        where upper(md.metalName) = upper(:metalName)
          and md.sourceType = :sourceType
        group by upper(coalesce(a.accountName, 'UNKNOWN'))
        order by coalesce(sum(md.weight), 0) desc
    """)
    List<MetalAccountWeightDto> sumWeightByMetalAndSourceTypeGroupedByAccount(
            @Param("metalName") String metalName,
            @Param("sourceType") SourceType sourceType
    );

    @Query("""
    select new com.leoni.platform.dto.MetalDetailResponseDto(
        md.id,
        md.metalName,
        md.weight,
        null,
        p.systemName,
        p.partNumber,
        p.leoniPNumber,
        p.partName,
        p.plant,
        p.region,
        p.supplierPn,
        p.materialGroup,
        p.quantity,
        p.mdmNumber,
        p.status,
        cast(md.sourceType as string),
        c.name,
        s.supplierNumber,
        s.supplierName,
        s.motherCompany,
        a.accountName,
        md.weight
    )
    from MetalDetail md
    join md.part p
    left join p.category c
    left join p.supplier s
    left join p.account a
    where (:search is null or :search = '' or
           lower(coalesce(p.partNumber, '')) like lower(concat('%', :search, '%')) or
           lower(coalesce(p.leoniPNumber, '')) like lower(concat('%', :search, '%')) or
           lower(coalesce(md.metalName, '')) like lower(concat('%', :search, '%')))
      and (:metalName is null or :metalName = '' or upper(md.metalName) = upper(:metalName))
      and (:region is null or :region = '' or lower(coalesce(p.region, '')) = lower(:region))
      and (:sourceType is null or md.sourceType = :sourceType)
    order by md.id desc
""")
    List<MetalDetailResponseDto> searchMetalRowsSimpleFast(
            @Param("search") String search,
            @Param("metalName") String metalName,
            @Param("region") String region,
            @Param("sourceType") SourceType sourceType,
            Pageable pageable
    );

    @Query("""
    select new com.leoni.platform.dto.MetalDetailResponseDto(
        md.id,
        md.metalName,
        pad.value,
        null,
        p.systemName,
        p.partNumber,
        p.leoniPNumber,
        p.partName,
        p.plant,
        p.region,
        p.supplierPn,
        p.materialGroup,
        p.quantity,
        p.mdmNumber,
        p.status,
        cast(md.sourceType as string),
        c.name,
        s.supplierNumber,
        s.supplierName,
        s.motherCompany,
        pad.accountName,
        pad.value
    )
    from MetalDetail md
    join md.part p
    join PartMetalAccountDetail pad
        on pad.part = p
       and upper(pad.metalName) = upper(md.metalName)
       and pad.sourceType = md.sourceType
    left join p.category c
    left join p.supplier s
    where pad.value is not null
      and pad.value > 0
      and (:search is null or :search = '' or
           lower(coalesce(p.partNumber, '')) like lower(concat('%', :search, '%')) or
           lower(coalesce(p.leoniPNumber, '')) like lower(concat('%', :search, '%')) or
           lower(coalesce(md.metalName, '')) like lower(concat('%', :search, '%')))
      and (:metalName is null or :metalName = '' or upper(md.metalName) = upper(:metalName))
      and (:region is null or :region = '' or lower(coalesce(p.region, '')) = lower(:region))
      and (:sourceType is null or md.sourceType = :sourceType)
    order by md.id desc
""")
    List<MetalDetailResponseDto> searchMetalRowsFast(
            @Param("search") String search,
            @Param("metalName") String metalName,
            @Param("region") String region,
            @Param("sourceType") SourceType sourceType,
            Pageable pageable
    );


    @Query("""
    select new com.leoni.platform.dto.MetalDetailResponseDto(
        md.id,
        md.metalName,
        pad.value,
        null,
        p.systemName,
        p.partNumber,
        p.leoniPNumber,
        p.partName,
        p.plant,
        p.region,
        p.supplierPn,
        p.materialGroup,
        p.quantity,
        p.mdmNumber,
        p.status,
        cast(md.sourceType as string),
        c.name,
        s.supplierNumber,
        s.supplierName,
        s.motherCompany,
        pad.accountName,
        pad.value
    )

    from MetalDetail md

    join md.part p

    join PartMetalAccountDetail pad
        on pad.part = p
       and upper(pad.metalName) = upper(md.metalName)
       and pad.sourceType = md.sourceType

    left join p.category c
    left join p.supplier s

    where pad.value is not null
      and pad.value > 0

      and (:search is null or :search = '' or
           lower(coalesce(p.partNumber, '')) like lower(concat('%', :search, '%')) or
           lower(coalesce(p.systemName, '')) like lower(concat('%', :search, '%')) or
           lower(coalesce(md.metalName, '')) like lower(concat('%', :search, '%')))

      and (:metalName is null or :metalName = '' or upper(md.metalName) = upper(:metalName))

      and (:plant is null or :plant = '' or lower(coalesce(p.plant, '')) = lower(:plant))

      and (:region is null or :region = '' or lower(coalesce(p.region, '')) = lower(:region))

      and (:supplier is null or :supplier = '' or lower(coalesce(s.supplierName, '')) like lower(concat('%', :supplier, '%')))

      and (:category is null or :category = '' or lower(coalesce(c.name, '')) like lower(concat('%', :category, '%')))

      and (:account is null or :account = '' or lower(coalesce(pad.accountName, '')) like lower(concat('%', :account, '%')))

      and (:materialGroup is null or :materialGroup = '' or lower(coalesce(p.materialGroup, '')) like lower(concat('%', :materialGroup, '%')))

      and (:sourceType is null or md.sourceType = :sourceType)
""")
    Page<MetalDetailResponseDto> searchMetalRows(
            @Param("search") String search,
            @Param("metalName") String metalName,
            @Param("plant") String plant,
            @Param("region") String region,
            @Param("supplier") String supplier,
            @Param("category") String category,
            @Param("account") String account,
            @Param("materialGroup") String materialGroup,
            @Param("sourceType") SourceType sourceType,
            Pageable pageable
    );

    @Query(value = """
    select distinct p.part_number
    from metal_details md
    join parts p on md.part_id = p.id
    where p.part_number is not null
      and p.leoni_p_number is not null
      and trim(p.leoni_p_number) <> ''
      and upper(p.leoni_p_number) like 'P%'
      and (
           :search is null
           or :search = ''
           or lower(coalesce(p.part_number, '')) like lower(concat('%', :search, '%'))
           or lower(coalesce(p.leoni_p_number, '')) like lower(concat('%', :search, '%'))
           or lower(coalesce(md.metal_name, '')) like lower(concat('%', :search, '%'))
      )
    order by p.part_number
    limit :limit offset :offset
""", nativeQuery = true)
    List<String> findDistinctPartNumbersForComparisonFast(
            @Param("search") String search,
            @Param("limit") int limit,
            @Param("offset") int offset
    );
    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM MetalDetail m WHERE UPPER(m.metalName) = UPPER(:metalName)")
    void deleteByMetalNameIgnoreCase(@Param("metalName") String metalName);
    @Query("""
    select count(distinct upper(md.metalName))
    from MetalDetail md
    where md.metalName is not null
      and trim(md.metalName) <> ''
""")
    Long countDistinctMetalNamesFast();

    @Query("""
    select count(distinct upper(a.accountName))
    from MetalDetail md
    join md.part p
    left join p.account a
    where a.accountName is not null
      and trim(a.accountName) <> ''
""")
    Long countDistinctAccountsFast();

    @Query("""
    select count(md.id)
    from MetalDetail md
""")
    Long countMetalRowsFast();

    @Query("""
    select new com.leoni.platform.dto.MetalSummaryDto(
        upper(md.metalName),
        coalesce(sum(md.weight), 0),
        count(md.id)
    )
    from MetalDetail md
    where md.metalName is not null
      and trim(md.metalName) <> ''
    group by upper(md.metalName)
    order by upper(md.metalName)
""")
    List<MetalSummaryDto> getMetalSummariesFast();


    @Query("""
    select
        p.partNumber,
        p.leoniPNumber,
        upper(md.metalName),
        cast(md.sourceType as string),
        coalesce(sum(md.weight), 0)
    from MetalDetail md
    join md.part p
    where p.partNumber in :partNumbers
    group by p.partNumber, p.leoniPNumber, upper(md.metalName), md.sourceType
""")
    List<Object[]> findComparisonAggByPartNumbers(@Param("partNumbers") List<String> partNumbers);

    @Query("""
    select distinct p.region
    from MetalDetail md
    join md.part p
    where p.region is not null
      and trim(p.region) <> ''
    order by p.region
""")
    List<String> findDistinctRegions();

    @Query("""
    select distinct s.motherCompany
    from MetalDetail md
    join md.part p
    left join p.supplier s
    where s.motherCompany is not null
      and trim(s.motherCompany) <> ''
    order by s.motherCompany
""")
    List<String> findDistinctMotherCompanies();


}