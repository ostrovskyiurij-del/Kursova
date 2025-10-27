package com.example.final20.dto;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Setter
@Getter
public class AttendanceRecord {
    private Long id;
    private String name;
    private LocalDateTime check_in_time;
    private LocalDateTime check_out_time;

    public String toCalendarEvent() {
        return "{"
                + "\"title\": \"" + name + "\","
                + "\"start\": \"" + check_in_time + "\","
                + "\"end\": \"" + (check_out_time != null ? check_out_time : check_in_time.plusHours(1)) + "\""
                + "}";
    }
}