package com.example.final20.dao;

import com.example.final20.entities.Photo;
import com.example.final20.entities.Salary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SalaryRepository extends JpaRepository<Salary, Long> {
    List<Salary> findByEmployee(Photo employee);
}