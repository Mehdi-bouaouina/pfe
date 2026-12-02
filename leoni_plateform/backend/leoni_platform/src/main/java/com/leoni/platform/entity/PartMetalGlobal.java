package com.leoni.platform.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "part_metal_global")
@Getter
@Setter
public class PartMetalGlobal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "part_id", nullable = false)
    private Part part;

    @Column(name = "metal_name", nullable = false)
    private String metalName;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false)
    private SourceType sourceType;

    @Column(name = "g_per_pc")
    private Double gPerPc;

    @Column(name = "kg_per_pc")
    private Double kgPerPc;
}