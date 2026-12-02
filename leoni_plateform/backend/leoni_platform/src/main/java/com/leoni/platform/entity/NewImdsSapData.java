package com.leoni.platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "new_imds_sap_data")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NewImdsSapData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String partNumber;

    private String metalName;

    private Double weight;

    @Enumerated(EnumType.STRING)
    private SourceType sourceType;

    private String sourceFileName;

    private LocalDateTime importedAt;

    @PrePersist
    public void prePersist() {
        this.importedAt = LocalDateTime.now();
    }
}