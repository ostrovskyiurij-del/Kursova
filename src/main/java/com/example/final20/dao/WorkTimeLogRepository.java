package com.example.final20.dao;

import com.example.final20.entities.Photo;
import com.example.final20.entities.WorkTimeLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface WorkTimeLogRepository extends JpaRepository<WorkTimeLog, Long> {
    List<WorkTimeLog> findByEmployee(Photo employee);

    @Query("SELECT w FROM WorkTimeLog w WHERE w.employee.id = :empId")
    List<WorkTimeLog> findAllByEmployeeId(@Param("empId") Long empId);

    @Transactional
    @Modifying
    @Query("DELETE FROM WorkTimeLog w WHERE w.employee.id = :employeeId")
    void deleteAllByEmployeeId(@Param("employeeId") Long employeeId);
    List<WorkTimeLog> findByEmployeeAndCheckInTimeBetween(Photo employee, LocalDateTime start, LocalDateTime end);
}