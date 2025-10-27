package com.example.final20.controllers;

import com.example.final20.entities.AdminPin;
import com.example.final20.service.AdminPinService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/admin")
public class AdminPinController {

    private final AdminPinService adminPinService;

    public AdminPinController(AdminPinService adminPinService) {
        this.adminPinService = adminPinService;
    }

    @GetMapping("/unlock")
    public String showUnlockPage(HttpSession session, Model model,
                                 @RequestParam(required = false) String error,
                                 @RequestParam(required = false) String resetSuccess,
                                 @ModelAttribute("message") String message,
                                 @ModelAttribute("error") String flashError) {
        boolean pinExists = adminPinService.pinExists();
        model.addAttribute("pinExists", pinExists);

        if (error != null) {
            model.addAttribute("error", "Неправильний PIN-код. Спробуйте ще раз.");
        }

        if (resetSuccess != null) {
            model.addAttribute("message", "PIN успішно оновлено. Увійдіть з новим PIN.");
        }

        if (message != null && !message.isEmpty()) {
            model.addAttribute("message", message);
        }
        if (flashError != null && !flashError.isEmpty()) {
            model.addAttribute("error", flashError);
        }

        return "admin/unlock";
    }


    @PostMapping("/unlock")
    public String processUnlock(@RequestParam String pin, HttpSession session) {
        if (adminPinService.verifyPin(pin)) {
            session.setAttribute("adminUnlocked", true);
            return "redirect:/";
        } else {
            return "redirect:/admin/unlock?error=true";
        }
    }

    @PostMapping("/create-pin")
    public String createPin(@RequestParam String email,
                            @RequestParam String newPin,
                            @RequestParam String recoveryCode,
                            RedirectAttributes redirectAttributes) {
        if (adminPinService.pinExists()) {
            redirectAttributes.addFlashAttribute("error", "PIN вже створено.");
            return "redirect:/admin/unlock";
        }

        adminPinService.savePin(email, newPin, recoveryCode);

        try {
            adminPinService.sendEmailVerification(email);
            redirectAttributes.addFlashAttribute("message", "PIN створено. Лист для підтвердження надіслано на email.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Помилка надсилання листа підтвердження: " + e.getMessage());
        }

        return "redirect:/admin/unlock";
    }

    @GetMapping("/change-pin")
    public String showChangePinForm() {
        return "admin/change-pin";
    }

    @PostMapping("/change-pin")
    public String changePin(@RequestParam String oldPin, @RequestParam String newPin) {
        if (adminPinService.verifyPin(oldPin)) {
            adminPinService.updatePin(newPin);
            return "redirect:/admin/dashboard?pinChanged";
        } else {
            return "redirect:/admin/change-pin?error";
        }
    }

    @GetMapping("/forgot-pin")
    public String forgotPinForm() {
        return "admin/forgot-pin";
    }

    @PostMapping("/reset-pin")
    public String resetPin(@RequestParam String recoveryCode, @RequestParam String newPin, HttpSession session) {
        if (adminPinService.verifyRecoveryCode(recoveryCode)) {
            adminPinService.updatePin(newPin);
            session.setAttribute("adminUnlocked", true);
            return "redirect:/admin/dashboard?reset=true";
        }
        return "redirect:/admin/forgot-pin?error";
    }

    @GetMapping("/dashboard")
    public String adminDashboard() {
        return "admin/dashboard";
    }

    @GetMapping("/reset-pin-form")
    public String showResetPinForm(@RequestParam(required = false) String token, Model model) {
        AdminPin pin = adminPinService.getPin();
        if (token == null || pin == null || !token.equals(pin.getVerificationToken())) {
            return "redirect:/admin/forgot-pin?error=invalidToken";
        }
        model.addAttribute("token", token);
        return "admin/reset-pin-form";
    }

    @PostMapping("/reset-pin-email")
    public String processResetFromEmail(@RequestParam String newPin, @RequestParam String token) {
        AdminPin pin = adminPinService.getPin();
        if (pin != null && token.equals(pin.getVerificationToken())) {
            adminPinService.updatePin(newPin);
            pin.setVerificationToken(null);
            adminPinService.save(pin);
            return "redirect:/admin/unlock?resetSuccess";
        }
        return "redirect:/admin/unlock?error=invalidToken";
    }

    @GetMapping("/change-recovery")
    public String showChangeRecoveryForm() {
        return "admin/change-recovery";
    }

    @PostMapping("/change-recovery")
    public String changeRecoveryCode(@RequestParam String oldRecoveryCode,
                                     @RequestParam String newRecoveryCode) {
        if (adminPinService.verifyRecoveryCode(oldRecoveryCode)) {
            adminPinService.updateRecoveryCode(newRecoveryCode);
            return "redirect:/admin/dashboard?recoveryChanged";
        } else {
            return "redirect:/admin/change-recovery?error";
        }
    }

    @GetMapping("/change-recovery-code-form")
    public String showChangeRecoveryCodeForm() {
        return "admin/change-recovery";
    }

    @GetMapping("/lock")
    public String lockAdmin(HttpSession session) {
        session.invalidate();
        return "redirect:/admin/lock-complete";
    }

    @GetMapping("/lock-complete")
    public String lockRedirect() {
        return "redirect:/admin/unlock";
    }

    @PostMapping("/send-verification")
    public String sendVerification(@RequestParam("email") String email, RedirectAttributes redirectAttributes) {
        adminPinService.sendEmailVerification(email);
        redirectAttributes.addFlashAttribute("message", "Посилання для підтвердження надіслано на email");
        return "redirect:/admin/unlock";
    }


    @GetMapping("/request-verification")
    public String requestEmailVerification(RedirectAttributes redirectAttributes) {
        AdminPin pin = adminPinService.getPin();
        if (pin == null || pin.getEmail() == null) {
            redirectAttributes.addFlashAttribute("error", "Email не встановлено.");
            return "redirect:/admin/dashboard";
        }

        adminPinService.sendEmailVerification(pin.getEmail());
        redirectAttributes.addFlashAttribute("message", "Лист для підтвердження надіслано.");
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/verify-email")
    public String verifyEmail(@RequestParam("token") String token, RedirectAttributes redirectAttributes) {
        AdminPin pin = adminPinService.getPin();
        if (pin != null && token.equals(pin.getVerificationToken())) {
            pin.setEmailVerified(true);
            pin.setVerificationToken(null);
            adminPinService.save(pin);
            redirectAttributes.addFlashAttribute("message", "Email успішно підтверджено!");
        } else {
            redirectAttributes.addFlashAttribute("error", "Невірний або протермінований токен.");
        }
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/send-reset-link")
    public String sendResetLink(HttpServletRequest request) {
        AdminPin pin = adminPinService.getPin();

        if (pin == null || pin.getEmail() == null || !Boolean.TRUE.equals(pin.getEmailVerified())) {
            return "redirect:/admin/forgot-pin?error=emailNotVerified";
        }

        String token = adminPinService.generateVerificationToken();
        pin.setVerificationToken(token);
        adminPinService.save(pin);

        String resetLink = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort()
                + "/admin/reset-pin-form?token=" + token;

        adminPinService.sendResetPinEmail(pin.getEmail(), resetLink);
        return "redirect:/admin/forgot-pin?sent";
    }

    @GetMapping("/")
    public String index(HttpSession session) {
        if (session.getAttribute("adminUnlocked") == null) {
            return "redirect:/admin/unlock";
        }
        return "index";
    }
}
