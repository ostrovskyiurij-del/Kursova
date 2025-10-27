package com.example.final20.service;

import com.example.final20.dao.TaxSettingsRepository;
import com.example.final20.entities.TaxSettings;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class TaxSettingsService {

    private final TaxSettingsRepository taxSettingsRepository;

    public TaxSettingsService(TaxSettingsRepository taxSettingsRepository) {
        this.taxSettingsRepository = taxSettingsRepository;
    }

    public TaxSettings getSettings() {
        return taxSettingsRepository.findAll()
                .stream()
                .findFirst()
                .orElseGet(() -> {
                    TaxSettings settings = new TaxSettings();
                    settings.setTaxPercent(BigDecimal.valueOf(18));
                    settings.setMilitaryTaxPercent(BigDecimal.valueOf(1.5));
                    return taxSettingsRepository.save(settings);
                });
    }

    public TaxSettings saveSettings(TaxSettings settings) {
        return taxSettingsRepository.save(settings);
    }
}

