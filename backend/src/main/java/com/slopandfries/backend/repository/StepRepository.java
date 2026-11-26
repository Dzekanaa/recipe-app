package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.Step;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StepRepository extends JpaRepository<Step, Long> {
}
