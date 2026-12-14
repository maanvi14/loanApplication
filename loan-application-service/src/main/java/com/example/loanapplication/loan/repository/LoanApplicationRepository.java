package com.example.loanapplication.loan.repository;

import com.example.loanapplication.loan.entity.LoanApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/*
 * Repository layer:
 * Handles database operations for LoanApplication.
 *
 * JpaRepository provides ready-made methods such as:
 * save(), findById(), findAll(), deleteById().
 */
public interface LoanApplicationRepository
        extends JpaRepository<LoanApplication, Long> {
    Page<LoanApplication> findByUserId(Long userId, Pageable pageable);
}
