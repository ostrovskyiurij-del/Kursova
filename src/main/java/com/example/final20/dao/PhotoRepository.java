package com.example.final20.dao;

import com.example.final20.entities.Photo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhotoRepository extends JpaRepository<Photo, Long> {
    Photo findByName(String name);
    Photo findByAuthKey(String authKey);
}