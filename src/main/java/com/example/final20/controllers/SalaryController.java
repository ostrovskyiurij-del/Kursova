package com.example.final20.controllers;

import com.example.final20.dao.PhotoRepository;
import com.example.final20.dao.SalaryRepository;
import com.example.final20.dao.WorkTimeLogRepository;
import com.example.final20.entities.Photo;
import com.example.final20.entities.Salary;
import com.example.final20.entities.TaxSettings;
import com.example.final20.entities.WorkTimeLog;
import com.example.final20.service.TaxSettingsService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;;

@Controller
@RequestMapping("/salary")
public class SalaryController {

    private final PhotoRepository photoRepository;
    private final SalaryRepository salaryRepository;
    private final WorkTimeLogRepository workTimeLogRepository;
    private final TaxSettingsService taxSettingsService;
    private final JdbcTemplate jdbcTemplate;

    public SalaryController(PhotoRepository photoRepository,
                            SalaryRepository salaryRepository,
                            WorkTimeLogRepository workTimeLogRepository,
                            TaxSettingsService taxSettingsService, JdbcTemplate jdbcTemplate) {
        this.photoRepository = photoRepository;
        this.salaryRepository = salaryRepository;
        this.workTimeLogRepository = workTimeLogRepository;
        this.taxSettingsService = taxSettingsService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostMapping("/submit")
    public String submitSalary(@RequestParam Long photoId,
                               @RequestParam String salaryType,
                               @RequestParam(required = false) BigDecimal hourlyRate,
                               @RequestParam(required = false) BigDecimal dailyRate,
                               @RequestParam BigDecimal bonus,
                               @RequestParam BigDecimal penalty,
                               @RequestParam(required = false) BigDecimal taxPercent,
                               @RequestParam(required = false) BigDecimal militaryPercent) {

        if (taxPercent == null || militaryPercent == null) {
            TaxSettings settings = taxSettingsService.getSettings();
            taxPercent = settings.getTaxPercent();
            militaryPercent = settings.getMilitaryTaxPercent();
        }

        Photo employee = photoRepository.findById(photoId).orElseThrow();

        LocalDate firstDayOfMonth = LocalDate.now().withDayOfMonth(1);
        LocalDateTime startOfMonth = firstDayOfMonth.atStartOfDay();
        LocalDateTime now = LocalDateTime.now();

        BigDecimal hoursWorked = BigDecimal.ZERO;
        BigDecimal daysWorked = BigDecimal.ZERO;

        if ("hourly".equalsIgnoreCase(salaryType)) {
            // Обчислити сумарні години
            List<WorkTimeLog> logs = workTimeLogRepository.findByEmployeeAndCheckInTimeBetween(employee, startOfMonth, now);

            long totalSeconds = logs.stream()
                    .filter(log -> log.getCheckInTime() != null && log.getCheckOutTime() != null)
                    .mapToLong(log -> Duration.between(log.getCheckInTime(), log.getCheckOutTime()).getSeconds())
                    .sum();

            hoursWorked = BigDecimal.valueOf(totalSeconds)
                    .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP);
        } else if ("daily".equalsIgnoreCase(salaryType)) {
            // Обчислити кількість днів з відмітками (пікання)
            List<WorkTimeLog> logs = workTimeLogRepository.findByEmployeeAndCheckInTimeBetween(employee, startOfMonth, now);

            // Визначимо унікальні дати, коли працівник був на роботі
            daysWorked = BigDecimal.valueOf(logs.stream()
                    .filter(log -> log.getCheckInTime() != null)
                    .map(log -> log.getCheckInTime().toLocalDate())
                    .distinct()
                    .count());
        }

        BigDecimal baseSalary;
        if ("hourly".equalsIgnoreCase(salaryType)) {
            baseSalary = hourlyRate.multiply(hoursWorked);
        } else {
            baseSalary = dailyRate.multiply(daysWorked);
        }

        BigDecimal tax = baseSalary.multiply(taxPercent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal military = baseSalary.multiply(militaryPercent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        BigDecimal finalSalary = baseSalary.add(bonus).subtract(penalty).subtract(tax).subtract(military);

        Salary salary = new Salary();
        salary.setEmployee(employee);
        salary.setCalculationDate(LocalDate.now());
        salary.setHoursWorked(hoursWorked);
        salary.setHourlyRate(hourlyRate != null ? hourlyRate : BigDecimal.ZERO);
        salary.setDailyRate(dailyRate != null ? dailyRate : BigDecimal.ZERO);
        salary.setBonus(bonus);
        salary.setPenalty(penalty);
        salary.setTaxPercent(taxPercent);
        salary.setMilitaryTaxPercent(militaryPercent);
        salary.setFinalSalary(finalSalary);
        salary.setDaysWorked(daysWorked.intValue());

        salaryRepository.save(salary);

        return "redirect:/salary/history/" + photoId;
    }

    @GetMapping("/calculate/{id}")
    public String showCalculateForm(@PathVariable Long id, Model model) {
        Photo employee = photoRepository.findById(id).orElseThrow();
        TaxSettings taxSettings = taxSettingsService.getSettings();

        model.addAttribute("employee", employee);
        model.addAttribute("taxSettings", taxSettings);
        return "salary/calculate";
    }


    @GetMapping("/history/{id}")
    public String viewSalaryHistory(@PathVariable Long id, Model model) {
        Photo employee = photoRepository.findById(id).orElseThrow();
        List<Salary> salaryList = salaryRepository.findByEmployee(employee);
        model.addAttribute("employee", employee);
        model.addAttribute("salaryList", salaryList);
        return "salary/history";
    }

    @PostMapping("/delete/{id}")
    public String deleteSalaryRecord(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        Salary salary = salaryRepository.findById(id).orElseThrow();
        Long employeeId = salary.getEmployee().getId();
        salaryRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("message", "Запис видалено");
        return "redirect:/salary/history/" + employeeId;
    }
}
