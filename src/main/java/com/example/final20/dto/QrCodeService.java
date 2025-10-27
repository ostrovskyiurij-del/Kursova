package com.example.final20.dto;

import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Getter
@Setter
@Service
public class QrCodeService {

    private String currentQrValue;

    public QrCodeService() {
        generateNewQrValue();
    }

    public String generateNewQrValue() {
        currentQrValue = "attendance:" + UUID.randomUUID();
        return currentQrValue;
    }
}