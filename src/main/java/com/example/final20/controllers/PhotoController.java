package com.example.final20.controllers;

import com.example.final20.dao.WorkTimeLogRepository;
import com.example.final20.service.PdfExportService;
import com.example.final20.entities.Photo;
import com.example.final20.dao.PhotoRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.tomcat.util.http.fileupload.ByteArrayOutputStream;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Controller
public class PhotoController {

    private final PdfExportService pdfExportService;
    private final WorkTimeLogRepository workTimeLogRepository;
    private final PhotoRepository photoRepository;

    public PhotoController(PhotoRepository photoRepository, PdfExportService pdfExportService, WorkTimeLogRepository workTimeLogRepository) {
        this.photoRepository = photoRepository;
        this.pdfExportService = pdfExportService;
        this.workTimeLogRepository = workTimeLogRepository;
    }

    @GetMapping("/photo/qrcode/{id}")
    @ResponseBody
    public ResponseEntity<byte[]> generateQrCode(@PathVariable Long id) {
        Photo photo = photoRepository.findById(id).orElse(null);
        if (photo == null || photo.getAuthKey() == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            String loginText = "AUTH:" + photo.getAuthKey();
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(loginText, BarcodeFormat.QR_CODE, 300, 300);

            ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngOutputStream);
            byte[] pngData = pngOutputStream.toByteArray();

            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .body(pngData);
        } catch (WriterException | IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/api/check-auth-status")
    @ResponseBody
    public Map<String, Object> checkAuthStatus(HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        Photo photo = (Photo) session.getAttribute("authenticatedUser");

        if (photo != null) {
            response.put("success", true);
        } else {
            response.put("error", true);
        }

        return response;
    }

    @GetMapping("/mobile-login")
    public String mobileLogin(@RequestParam("key") String key, HttpSession session, Model model) {
        Photo photo = photoRepository.findByAuthKey(key);
        if (photo == null) {
            return "error";
        }
        session.setAttribute("authenticatedUser", photo);
        model.addAttribute("photo", photo);
        return "mobile-dashboard";
    }

    @PostMapping("/photo/upload")
    public String uploadPhoto(@RequestParam("photo") MultipartFile file,
                              @RequestParam("name") String name, @RequestParam("number_phone") String number_phone,
                              @RequestParam("email") String email, @RequestParam("address") String address,
                              @RequestParam("previous_work_experience") String previous_work_experience) {
        try {
            if (!Objects.requireNonNull(file.getContentType()).startsWith("image/")) {
                throw new IllegalArgumentException("Файл не є зображенням.");
            }

            Photo photo = new Photo();
            photo.setName(name);
            photo.setNumber_phone(number_phone);
            photo.setEmail(email);
            photo.setAddress(address);
            photo.setPrevious_work_experience(previous_work_experience);
            photo.setPhoto(file.getBytes());
            photo.setContentType(file.getContentType());
            photo.setAuthKey(photo.generateRandomKey());

            photoRepository.save(photo);
        } catch (IOException e) {
            e.printStackTrace();
        }

        return "redirect:/";
    }

    @Transactional(readOnly = true)
    @GetMapping("/photo/{id}")
    @ResponseBody
    public ResponseEntity<byte[]> getPhoto(@PathVariable Long id) {
        Photo photo = photoRepository.findById(id).orElse(null);
        if (photo == null || photo.getPhoto() == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .body(photo.getPhoto());
    }

    @PostMapping("/photo/update/{id}")
    public String updatePhoto(@PathVariable Long id,
                              @RequestParam(value = "photo", required = false) MultipartFile file,
                              @RequestParam("name") String name,
                              @RequestParam("number_phone") String numberPhone,
                              @RequestParam("email") String email,
                              @RequestParam("address") String address,
                              @RequestParam("previous_work_experience") String experience) {
        try {
            Photo photo = photoRepository.findById(id).orElse(null);
            if (photo != null) {
                if (file != null && !file.isEmpty()) {
                    photo.setPhoto(file.getBytes());
                    photo.setContentType(file.getContentType());
                }
                photo.setName(name);
                photo.setNumber_phone(numberPhone);
                photo.setEmail(email);
                photo.setAddress(address);
                photo.setPrevious_work_experience(experience);

                photoRepository.save(photo);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return "redirect:/";
    }

    @PostMapping("/photo/reorder")
    @ResponseBody
    public ResponseEntity<?> reorderPhotos(@RequestBody List<Long> orderedIds) {
        for (int i = 0; i < orderedIds.size(); i++) {
            Photo photo = photoRepository.findById(orderedIds.get(i)).orElse(null);
            if (photo != null) {
                photo.setPosition(i);
                photoRepository.save(photo);
            }
        }
        return ResponseEntity.ok().build();
    }

    @GetMapping("/adds")
    public String showAddForm() {
        return "adds";
    }

    @GetMapping("/photo/edit/{id}")
    public String editPhotoForm(@PathVariable Long id, Model model) {
        Photo photo = photoRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Invalid photo Id:" + id));
        model.addAttribute("photo", photo);
        return "edit-photo";
    }

    @PostMapping("/photo/delete/{id}")
    public String deletePhoto(@PathVariable Long id) {
        workTimeLogRepository.deleteAllByEmployeeId(id);
        photoRepository.deleteById(id);
        return "redirect:/";
    }

    @GetMapping("/photo/export-and-delete/{id}")
    public ResponseEntity<byte[]> exportAndDelete(@PathVariable Long id) {
        byte[] pdfBytes = pdfExportService.generatePdfForEmployee(id);

        workTimeLogRepository.deleteAllByEmployeeId(id);
        photoRepository.deleteById(id);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Журнал_відвідувань_" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/photo/export/{id}")
    public ResponseEntity<byte[]> exportWithoutDelete(@PathVariable Long id) {
        byte[] pdfBytes = pdfExportService.generatePdfForEmployee(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Журнал_відвідувань_" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/")
    public String index(HttpSession session, HttpServletResponse response, Model model) {
        if (session.getAttribute("adminUnlocked") == null) {
            return "redirect:/admin/unlock";
        }

        // Забороняємо кешування
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        List<Photo> photos = photoRepository.findAll(Sort.by("position"));
        model.addAttribute("photos", photos);

        return "index";
    }

}
