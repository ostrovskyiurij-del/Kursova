package com.example.final20.dao;

import com.example.final20.entities.AdminPin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AdminPinRepository extends JpaRepository<AdminPin, Long> {
}
