package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.Photo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhotoRepository extends JpaRepository<Photo, Long> {
}
