package com.example.final20.dto;

import org.springframework.stereotype.Service;

@Service
public class TimeService {
    public String formatSeconds(Long totalSeconds) {
        if (totalSeconds == null) return "0:00:00";
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return String.format("%d:%02d:%02d", hours, minutes, seconds);
    }
}