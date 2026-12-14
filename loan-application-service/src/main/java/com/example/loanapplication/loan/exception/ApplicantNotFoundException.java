package com.example.loanapplication.loan.exception;

public class ApplicantNotFoundException extends RuntimeException {
    public ApplicantNotFoundException() { super("Applicant not found"); }
}
