package com.example.final20.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Random;

@Getter
@Setter
@Entity
@Table(name = "add_photo")
public class Photo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 50)
    private String name;

    @Column(name = "number_phone", length = 50)
    private String number_phone;

    @Column(name = "email", length = 200)
    private String email;

    @Column(name = "address", length = 300)
    private String address;

    @Column(name = "previous_work_experience", length = 500)
    private String previous_work_experience;

    @Column(name = "position")
    private Integer position;

    @Column(name = "auth_key", length = 100)
    private String authKey;

    public String generateRandomKey() {
        int length = 20;
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    @PrePersist
    public void prePersist() {
        if (this.authKey == null || this.authKey.isEmpty()) {
            this.authKey = generateRandomKey();
        }
    }

    private Long totalSeconds;

    @Lob
    @Column(name = "photo", columnDefinition = "LONGBLOB")
    private byte[] photo;

    @Column(name = "content_type")
    private String contentType;


    public String getPhotoBase64() {
        return this.photo != null ? Base64.getEncoder().encodeToString(this.photo) : null;
    }

    private LocalDateTime lastCheckIn;
    private LocalDateTime lastCheckOut;

    @OneToMany(mappedBy = "employee", cascade = CascadeType.ALL)
    private List<Salary> salaries;

    @Transient
    private Integer daysWorkedThisMonth;
}

