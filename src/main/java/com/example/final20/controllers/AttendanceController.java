package com.example.final20.controllers;

import com.example.final20.dao.WorkTimeLogRepository;
import com.example.final20.dto.*;
import com.example.final20.entities.Photo;
import com.example.final20.entities.WorkTimeLog;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;

@Controller
@RequestMapping("/attendance")
public class AttendanceController {

    private final JdbcTemplate jdbcTemplate;
    private final DateService dateService;
    private final QrCodeService qrCodeService;
    private final WorkTimeService workTimeService;
    private final WorkTimeLogRepository workTimeLogRepository;

    public AttendanceController(JdbcTemplate jdbcTemplate, DateService dateService, QrCodeService qrCodeService,
                                WorkTimeService workTimeService, WorkTimeLogRepository workTimeLogRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.dateService = dateService;
        this.qrCodeService = qrCodeService;
        this.workTimeService = workTimeService;
        this.workTimeLogRepository = workTimeLogRepository;
    }

    @PostMapping("/check-in/{employeeId}")
    public ResponseEntity<String> checkIn(@PathVariable Long employeeId) {
        String sql = "INSERT INTO work_time_log (employee_id, check_in_time) VALUES (?, NOW())";
        jdbcTemplate.update(sql, employeeId);
        return ResponseEntity.ok("Прихід зафіксовано");
    }

    @PostMapping("/check-out/{employeeId}")
    public ResponseEntity<String> checkOut(@PathVariable Long employeeId) {
        String sql = "UPDATE work_time_log SET check_out_time = NOW() " +
                "WHERE employee_id = ? AND check_out_time IS NULL ORDER BY check_in_time DESC LIMIT 1";
        int updated = jdbcTemplate.update(sql, employeeId);
        if (updated == 0) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Не знайдено активного запису про прихід");
        }
        return ResponseEntity.ok("Вихід зафіксовано");
    }

    @GetMapping("/qr-post/{action}/{employeeId}")
    public String showQrPost(@PathVariable String action,
                             @PathVariable Long employeeId,
                             Model model) {
        model.addAttribute("employeeId", employeeId);
        model.addAttribute("action", action);
        return "qr-post";
    }

    @GetMapping("/history/{employeeId}")
    public String employeeAttendanceHistory(@PathVariable Long employeeId, Model model) {
        String sql = "SELECT w.id, w.check_in_time, w.check_out_time, p.name " +
                "FROM work_time_log w JOIN add_photo p ON w.employee_id = p.id " +
                "WHERE w.employee_id = ? ORDER BY w.check_in_time DESC";
        List<AttendanceRecord> history = jdbcTemplate.query(sql, new Object[]{employeeId}, (rs, rowNum) -> {
            AttendanceRecord record = new AttendanceRecord();
            record.setId(rs.getLong("id"));
            record.setName(rs.getString("name"));
            record.setCheck_in_time(rs.getTimestamp("check_in_time").toLocalDateTime());
            record.setCheck_out_time(rs.getTimestamp("check_out_time") != null ?
                    rs.getTimestamp("check_out_time").toLocalDateTime() : null);
            return record;
        });

        model.addAttribute("history", history);
        model.addAttribute("hasHistory", !history.isEmpty());
        model.addAttribute("dateService", dateService);
        return "attendance-history";
    }

    @GetMapping("/calendar-data/{employeeId}")
    @ResponseBody
    public List<Map<String, Object>> getCalendarData(@PathVariable Long employeeId) {
        String sql = """
        SELECT w.id, w.check_in_time, w.check_out_time, p.name
        FROM work_time_log w
        JOIN add_photo p ON w.employee_id = p.id
        WHERE w.employee_id = ?
    """;

        return jdbcTemplate.query(sql, new Object[]{employeeId}, (rs, rowNum) -> {
            Map<String, Object> event = new HashMap<>();

            String name = rs.getString("name");
            LocalDateTime checkIn = rs.getTimestamp("check_in_time").toLocalDateTime();
            Timestamp checkOutTs = rs.getTimestamp("check_out_time");
            LocalDateTime checkOut = checkOutTs != null
                    ? checkOutTs.toLocalDateTime()
                    : checkIn.plusHours(1);

            event.put("title", name);
            event.put("start", checkIn.toString());
            event.put("end", checkOut.toString());

            if (checkOutTs != null) {
                event.put("color", "#28a745");
            } else {
                event.put("color", "#dc3545");
            }

            return event;
        });
    }

    @PostMapping("/delete/{id}")
    public String deleteAttendance(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        WorkTimeLog log = workTimeLogRepository.findById(id).orElseThrow();
        Long employeeId = log.getEmployee().getId();

        workTimeLogRepository.deleteById(id);

        redirectAttributes.addFlashAttribute("message", "Запис видалено");
        return "redirect:/attendance/history/" + employeeId;
    }


    @GetMapping
    public String attendancePage(HttpSession session, HttpServletResponse response, Model model) {
        if (session.getAttribute("adminUnlocked") == null) {
            return "redirect:/admin/unlock";
        }

        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        String photoSql = "SELECT id, name, number_phone, photo, auth_key FROM add_photo ORDER BY name";
        List<Photo> photos = jdbcTemplate.query(photoSql, (rs, rowNum) -> {
            Photo p = new Photo();
            p.setId(rs.getLong("id"));
            p.setName(rs.getString("name"));
            p.setNumber_phone(rs.getString("number_phone"));
            p.setPhoto(rs.getBytes("photo"));
            p.setAuthKey(rs.getString("auth_key"));
            return p;
        });

        List<Map<String, Object>> employees = jdbcTemplate.queryForList(
                "SELECT id, name, number_phone, photo FROM add_photo ORDER BY name"
        );
        Map<Long, Long> totalTimes = workTimeService.getTotalWorkTimes();
        for (Photo p : photos) {
            Long seconds = totalTimes.getOrDefault(p.getId(), 0L);
            p.setTotalSeconds(seconds);
        }

        String timeSql = """
        SELECT employee_id,
               MAX(CASE WHEN check_in_time IS NOT NULL THEN check_in_time END) AS last_check_in,
               MAX(CASE WHEN check_out_time IS NOT NULL THEN check_out_time END) AS last_check_out
        FROM work_time_log
        GROUP BY employee_id
    """;
        Map<Long, LocalDateTime> lastCheckIn = new HashMap<>();
        Map<Long, LocalDateTime> lastCheckOut = new HashMap<>();

        jdbcTemplate.query(timeSql, rs -> {
            long id = rs.getLong("employee_id");
            Timestamp checkIn = rs.getTimestamp("last_check_in");
            Timestamp checkOut = rs.getTimestamp("last_check_out");
            if (checkIn != null) lastCheckIn.put(id, checkIn.toLocalDateTime());
            if (checkOut != null) lastCheckOut.put(id, checkOut.toLocalDateTime());
        });

        for (Photo p : photos) {
            Long id = p.getId();
            p.setTotalSeconds(totalTimes.getOrDefault(id, 0L));
            p.setLastCheckIn(lastCheckIn.getOrDefault(id, null));
            p.setLastCheckOut(lastCheckOut.getOrDefault(id, null));

            LocalDateTime startOfMonth = LocalDateTime.now().withDayOfMonth(1).toLocalDate().atStartOfDay();
            LocalDateTime now = LocalDateTime.now();

            String workLogSql = """
        SELECT COUNT(DISTINCT DATE(check_in_time)) AS days
        FROM work_time_log
        WHERE employee_id = ? AND check_in_time BETWEEN ? AND ?
    """;

            Integer daysWorked = jdbcTemplate.queryForObject(
                    workLogSql,
                    new Object[]{id, Timestamp.valueOf(startOfMonth), Timestamp.valueOf(now)},
                    Integer.class
            );

            p.setDaysWorkedThisMonth(daysWorked);
        }

        String onWorkSql = "SELECT DISTINCT p.name FROM work_time_log w " +
                "JOIN add_photo p ON w.employee_id = p.id " +
                "WHERE w.check_out_time IS NULL";
        List<String> onWork = jdbcTemplate.query(onWorkSql, (rs, rowNum) -> rs.getString("name"));

        model.addAttribute("photos", photos);
        model.addAttribute("onWork", onWork);
        model.addAttribute("employees", employees);
        model.addAttribute("totalTimes", totalTimes);
        model.addAttribute("dateService", dateService);
        model.addAttribute("qrCodeService", qrCodeService);

        return "attendance";
    }
}
