package com.example.final20.service;

import com.example.final20.dao.PhotoRepository;
import com.example.final20.dao.SalaryRepository;
import com.example.final20.dao.WorkTimeLogRepository;
import com.example.final20.entities.Photo;
import com.example.final20.entities.Salary;
import com.example.final20.entities.WorkTimeLog;
import com.itextpdf.io.font.FontProgram;
import com.itextpdf.io.font.FontProgramFactory;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.apache.commons.io.IOUtils;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfExportService {

    private final PhotoRepository photoRepository;
    private final WorkTimeLogRepository workTimeLogRepository;
    private final SalaryRepository salaryRepository;

    public PdfExportService(PhotoRepository photoRepository,
                            WorkTimeLogRepository workTimeLogRepository,
                            SalaryRepository salaryRepository) {
        this.photoRepository = photoRepository;
        this.workTimeLogRepository = workTimeLogRepository;
        this.salaryRepository = salaryRepository;
    }

    public byte[] generatePdfForEmployee(Long employeeId) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            InputStream fontStream = PdfExportService.class.getClassLoader().getResourceAsStream("fonts/DejaVuSans.ttf");
            if (fontStream == null) throw new RuntimeException("Шрифт не знайдено!");
            byte[] fontBytes = IOUtils.toByteArray(fontStream);
            FontProgram fontProgram = FontProgramFactory.createFont(fontBytes);
            PdfFont font = PdfFontFactory.createFont(fontProgram, PdfEncodings.IDENTITY_H, PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);

            Photo photo = photoRepository.findById(employeeId)
                    .orElseThrow(() -> new RuntimeException("Працівника не знайдено"));

            List<WorkTimeLog> logs = workTimeLogRepository.findAllByEmployeeId(employeeId);
            List<Salary> salaries = salaryRepository.findByEmployee(photo);

            PdfWriter writer = new PdfWriter(out);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document doc = new Document(pdfDoc, PageSize.A4);
            doc.setMargins(20, 20, 20, 20);
            doc.setFont(font);

            // Заголовок
            doc.add(new Paragraph("Звіт працівника").setFontSize(18).setBold().setTextAlignment(TextAlignment.CENTER));
            doc.add(new Paragraph(" "));

            // Фото
            if (photo.getPhoto() != null) {
                ImageData imageData = ImageDataFactory.create(photo.getPhoto());
                Image img = new Image(imageData).scaleToFit(100, 100);
                img.setHorizontalAlignment(HorizontalAlignment.CENTER);
                doc.add(img);
                doc.add(new Paragraph(" "));
            }

            // Інформація про працівника
            doc.add(new Paragraph("Ім’я: " + photo.getName()));
            doc.add(new Paragraph("Телефон: " + photo.getNumber_phone()));
            doc.add(new Paragraph("Email: " + photo.getEmail()));
            doc.add(new Paragraph("Адреса: " + photo.getAddress()));
            doc.add(new Paragraph("Досвід роботи: " + photo.getPrevious_work_experience()));

            long totalSeconds = photo.getTotalSeconds() != null ? photo.getTotalSeconds() : 0;
            long totalHours = totalSeconds / 3600;
            long totalMinutes = (totalSeconds % 3600) / 60;
            doc.add(new Paragraph("Загальний час: " + totalHours + " год " + totalMinutes + " хв"));
            doc.add(new Paragraph(" "));

            // Таблиця відвідувань
            doc.add(new Paragraph("Журнал відвідувань").setFontSize(14).setBold());

            Table table = new Table(UnitValue.createPercentArray(new float[]{3, 3, 3, 3}))
                    .useAllAvailableWidth()
                    .setTextAlignment(TextAlignment.CENTER);

            table.addHeaderCell(new Cell().add(new Paragraph("Дата")).setBold());
            table.addHeaderCell(new Cell().add(new Paragraph("Час приходу")).setBold());
            table.addHeaderCell(new Cell().add(new Paragraph("Час виходу")).setBold());
            table.addHeaderCell(new Cell().add(new Paragraph("Тривалість")).setBold());

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

            for (WorkTimeLog log : logs) {
                String checkIn = log.getCheckInTime() != null ? log.getCheckInTime().format(formatter) : "-";
                String checkOut = log.getCheckOutTime() != null ? log.getCheckOutTime().format(formatter) : "-";
                String durationStr = "-";

                if (log.getCheckInTime() != null && log.getCheckOutTime() != null) {
                    Duration duration = Duration.between(log.getCheckInTime(), log.getCheckOutTime());
                    long hours = duration.toHours();
                    long minutes = duration.toMinutes() % 60;
                    durationStr = hours + " год " + minutes + " хв";
                }

                table.addCell(log.getCheckInTime() != null ? log.getCheckInTime().toLocalDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "-");
                table.addCell(checkIn);
                table.addCell(checkOut);
                table.addCell(durationStr);
            }

            doc.add(table);

            // Перерва між таблицями
            doc.add(new AreaBreak());

            // Таблиця зарплат
            doc.add(new Paragraph("Історія нарахувань зарплати").setFontSize(14).setBold());

            Table salaryTable = new Table(UnitValue.createPercentArray(new float[]{3, 2, 2, 2, 2, 2, 2, 2, 3}))
                    .useAllAvailableWidth()
                    .setTextAlignment(TextAlignment.CENTER);

            salaryTable.addHeaderCell("Дата");
            salaryTable.addHeaderCell("Години");
            salaryTable.addHeaderCell("Погодинна ставка");
            salaryTable.addHeaderCell("К-сть днів");
            salaryTable.addHeaderCell("Премія");
            salaryTable.addHeaderCell("Штраф");
            salaryTable.addHeaderCell("ПДФО");
            salaryTable.addHeaderCell("Військовий збір");
            salaryTable.addHeaderCell("До виплати");

            for (Salary s : salaries) {
                salaryTable.addCell(s.getCalculationDate().toString());
                salaryTable.addCell(s.getHoursWorked().toString());
                salaryTable.addCell(s.getHourlyRate().toString());
                salaryTable.addCell(String.valueOf(s.getDaysWorked()));
                salaryTable.addCell(s.getBonus().toString());
                salaryTable.addCell(s.getPenalty().toString());
                salaryTable.addCell(s.getTaxPercent() + "%");
                salaryTable.addCell(s.getMilitaryTaxPercent() + "%");
                salaryTable.addCell(s.getFinalSalary() + " грн");
            }

            doc.add(salaryTable);
            doc.close();
        } catch (Exception e) {
            e.printStackTrace();
        }

        return out.toByteArray();
    }
}
