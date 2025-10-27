package com.example.final20.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@Table(name = "tax_settings")
public class TaxSettings {

    @jakarta.persistence.Id
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tax_percent", precision = 5, scale = 2)
    private BigDecimal taxPercent;

    @Column(name = "military_tax_percent", precision = 5, scale = 2)
    private BigDecimal militaryTaxPercent;
}

