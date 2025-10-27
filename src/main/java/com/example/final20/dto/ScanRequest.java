package com.example.final20.dto;


import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScanRequest {
    private String employee_key;
    private String action;
    private String qrCode;
}
