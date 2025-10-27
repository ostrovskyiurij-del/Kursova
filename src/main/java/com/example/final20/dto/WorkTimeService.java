package com.example.final20.dto;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class WorkTimeService {

    private final JdbcTemplate jdbcTemplate;

    public WorkTimeService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<Long, Long> getTotalWorkTimes() {
        String sql = """
        SELECT employee_id, 
               SUM(TIMESTAMPDIFF(SECOND, check_in_time, check_out_time)) AS total_seconds
        FROM work_time_log
        WHERE check_in_time IS NOT NULL AND check_out_time IS NOT NULL
        GROUP BY employee_id
    """;

        return jdbcTemplate.query(sql, rs -> {
            Map<Long, Long> result = new HashMap<>();
            while (rs.next()) {
                result.put(rs.getLong("employee_id"), rs.getLong("total_seconds"));
            }
            return result;
        });
    }
}
