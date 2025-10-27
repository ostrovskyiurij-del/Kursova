package com.example.final20.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class AdminPin {
    @Id
    private Long id = 1L;

    @Column(nullable = false)
    private String pinHash;

    @Column
    private String recoveryCodeHash;

    @Column
    private String email;

    @Column
    private boolean emailVerified;

    public Boolean getEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(Boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    @Column
    private String verificationToken;
}
