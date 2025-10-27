package com.example.final20.service;

import com.example.final20.dao.AdminPinRepository;
import com.example.final20.entities.AdminPin;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class AdminPinService {

    private final AdminPinRepository adminPinRepository;
    private final JavaMailSender mailSender;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AdminPinService(AdminPinRepository adminPinRepository, JavaMailSender mailSender) {
        this.adminPinRepository = adminPinRepository;
        this.mailSender = mailSender;
    }

    public boolean verifyPin(String inputPin) {
        AdminPin pin = adminPinRepository.findById(1L).orElse(null);
        return pin != null && encoder.matches(inputPin, pin.getPinHash());
    }

    public void updatePin(String newPin) {
        AdminPin pin = adminPinRepository.findById(1L).orElse(new AdminPin());
        pin.setPinHash(encoder.encode(newPin));
        adminPinRepository.save(pin);
    }

    public boolean pinExists() {
        return adminPinRepository.findById(1L).isPresent();
    }

    public void sendResetPinEmail(String toEmail, String resetLink) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setTo(toEmail);
            helper.setSubject("Скидання PIN-коду адміністратора");
            helper.setText(
                    "<p>Ви запросили скидання PIN-коду.</p>" +
                            "<p>Натисніть на посилання нижче, щоб скинути PIN:</p>" +
                            "<p><a href=\"" + resetLink + "\">Скинути PIN</a></p>",
                    true
            );

            mailSender.send(message);
        } catch (MessagingException e) {
            e.printStackTrace(); // у реальному проєкті — логер
        }
    }

    public void updateRecoveryCode(String code) {
        AdminPin pin = adminPinRepository.findById(1L).orElse(new AdminPin());
        pin.setRecoveryCodeHash(encoder.encode(code.trim()));
        adminPinRepository.save(pin);
    }

    public boolean verifyRecoveryCode(String inputCode) {
        AdminPin pin = adminPinRepository.findById(1L).orElse(null);
        return pin != null && pin.getRecoveryCodeHash() != null && encoder.matches(inputCode.trim(), pin.getRecoveryCodeHash());
    }

    public String generateVerificationToken() {
        return UUID.randomUUID().toString();
    }

    public void sendEmailVerification(String email) {
        AdminPin pin = getPin(); // отримуємо єдиний запис
        if (pin == null) return;

        String token = UUID.randomUUID().toString();
        pin.setVerificationToken(token);
        adminPinRepository.save(pin);

        String verifyUrl = "http://localhost:8080/admin/verify-email?token=" + token;
        String message = "Для підтвердження email натисніть на посилання:\n" + verifyUrl;

        SimpleMailMessage mailMessage = new SimpleMailMessage();
        mailMessage.setTo(email);
        mailMessage.setSubject("Підтвердження електронної пошти");
        mailMessage.setText(message);
        mailSender.send(mailMessage);
    }

    public boolean verifyEmailToken(String token) {
        AdminPin pin = adminPinRepository.findById(1L).orElse(null);
        if (pin != null && token.equals(pin.getVerificationToken())) {
            pin.setEmailVerified(true);
            pin.setVerificationToken(null);
            adminPinRepository.save(pin);
            return true;
        }
        return false;
    }

    public void setAdminEmail(String email, String token) {
        AdminPin pin = adminPinRepository.findById(1L).orElseThrow();
        pin.setEmail(email);
        pin.setVerificationToken(token);
        pin.setEmailVerified(false);
        adminPinRepository.save(pin);
    }

    public AdminPin getPin() {
        return adminPinRepository.findById(1L).orElse(null);
    }

    public void save(AdminPin pin) {
        adminPinRepository.save(pin);
    }

    public void savePin(String email, String pin, String recoveryCode) {
        AdminPin adminPin = new AdminPin();
        adminPin.setEmail(email);
        adminPin.setPinHash(encoder.encode(pin));
        adminPin.setRecoveryCodeHash(encoder.encode(recoveryCode));
        adminPin.setEmailVerified(false); // новий email — ще не підтверджений
        adminPinRepository.save(adminPin);
    }
}
