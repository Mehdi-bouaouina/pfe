package com.leoni.platform.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "accounts")
@Getter
@Setter
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String accountNumber;

    @Column(nullable = false)
    private String accountName;

    private String region;

    public Account() {
    }

    public Account(String accountNumber, String accountName, String region) {
        this.accountNumber = accountNumber;
        this.accountName = accountName;
        this.region = region;
    }
}