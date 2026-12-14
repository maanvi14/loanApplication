package com.example.loanapplication.loan.exception;

public class UserServiceUnavailableException extends RuntimeException {
    public UserServiceUnavailableException() { super("User service unavailable"); }
}
