package com.example.final20.controllers;

import com.example.final20.dto.QrCodeService;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;


import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

@Getter
@Setter
@RestController
@RequestMapping("/api")
public class QrCodeController {

    private final QrCodeService qrCodeService;

    public QrCodeController(QrCodeService qrCodeService) {
        this.qrCodeService = qrCodeService;
    }

    @PostConstruct
    public void init() {
        generateNewQrValue();
    }

    @GetMapping("/qr/current")
    public String getCurrentQrValue() {
        return qrCodeService.getCurrentQrValue();
    }

    @PostMapping("/qr/generate")
    public String generateNewQrValue() {
        return qrCodeService.generateNewQrValue();
    }

    @GetMapping(value = "/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public @ResponseBody byte[] getQrImage() throws Exception {
        String value = qrCodeService.getCurrentQrValue();
        if (value == null) {
            value = qrCodeService.generateNewQrValue();
        }

        int width = 250;
        int height = 250;
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(value, BarcodeFormat.QR_CODE, width, height);

        BufferedImage bufferedImage = MatrixToImageWriter.toBufferedImage(bitMatrix);
        ByteArrayOutputStream pngOutputStream = new ByteArrayOutputStream();
        ImageIO.write(bufferedImage, "PNG", pngOutputStream);
        return pngOutputStream.toByteArray();
    }
}

