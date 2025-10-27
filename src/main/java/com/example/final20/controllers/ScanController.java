package com.example.final20.controllers;

import com.example.final20.dao.PhotoRepository;
import com.example.final20.dto.QrCodeService;
import com.example.final20.dto.ScanRequest;
import com.example.final20.entities.Photo;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ScanController {

    private final JdbcTemplate jdbcTemplate;
    private final PhotoRepository photoRepository;
    private final QrCodeService qrCodeService;

    public ScanController(JdbcTemplate jdbcTemplate, PhotoRepository photoRepository, QrCodeService qrCodeService) {
        this.jdbcTemplate = jdbcTemplate;
        this.photoRepository = photoRepository;
        this.qrCodeService = qrCodeService;
    }

    @GetMapping("/user/by-key")
    @ResponseBody
    public ResponseEntity<?> getUserByKey(@RequestParam String key) {
        Photo user = photoRepository.findByAuthKey(key);
        if (user != null) {
            Map<String, Object> response = new HashMap<>();
            response.put("id", user.getId());
            response.put("name", user.getName());
            response.put("email", user.getEmail());
            response.put("number_phone", user.getNumber_phone());

            String photo = "http://192.168.1.20:8080/photo/" + user.getId();
            response.put("photo", photo);

            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Користувача не знайдено");
        }
    }

    @PostMapping("/scan")
    public ResponseEntity<String> scan(@RequestBody ScanRequest request) {
        String key = request.getEmployee_key();
        String action = request.getAction();
        String qrCode = request.getQrCode();

        List<Integer> ids = jdbcTemplate.queryForList(
                "SELECT id FROM add_photo WHERE auth_key = ?", Integer.class, key);
        if (ids.isEmpty()) return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Невірний ключ");

        if (qrCode == null || qrCode.isEmpty()) {
            return ResponseEntity.badRequest().body("QR-код відсутній");
        }

        String cleanQr = qrCode.trim().replaceAll("^'|'$", "");
        if (!cleanQr.equals(qrCodeService.getCurrentQrValue())) {
            return ResponseEntity.badRequest().body("QR-код недійсний або застарілий");
        }

        int employeeId = ids.get(0);
        LocalDateTime now = LocalDateTime.now();

        if ("check-in".equalsIgnoreCase(action)) {
            jdbcTemplate.update("INSERT INTO work_time_log (employee_id, check_in_time) VALUES (?, ?)",
                    employeeId, Timestamp.valueOf(now));
            return ResponseEntity.ok("Час приходу збережено");
        } else if ("check-out".equalsIgnoreCase(action)) {
            int updated = jdbcTemplate.update(
                    "UPDATE work_time_log SET check_out_time = ? WHERE employee_id = ? AND check_out_time IS NULL ORDER BY check_in_time DESC LIMIT 1",
                    Timestamp.valueOf(now), employeeId);
            if (updated == 0)
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Немає відкритого запису для виходу");
            return ResponseEntity.ok("Час виходу збережено");
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Невірна дія");
        }
    }
}

