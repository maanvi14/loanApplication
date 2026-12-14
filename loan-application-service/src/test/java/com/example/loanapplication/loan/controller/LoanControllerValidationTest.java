package com.example.loanapplication.loan.controller;

import com.example.loanapplication.loan.service.LoanApprovalService;
import com.example.loanapplication.loan.entity.LoanApplication;
import com.example.loanapplication.loan.exception.ApplicantNotFoundException;
import com.example.loanapplication.loan.exception.UserServiceUnavailableException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@WebMvcTest(LoanController.class)
class LoanControllerValidationTest {
    @Autowired MockMvc mockMvc;
    @MockitoBean LoanApprovalService service;

    @Test void invalidInputReturns400WithoutCallingService() throws Exception {
        mockMvc.perform(post("/loans").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"userId":1,"loanAmount":0,"annualIncome":50000,"creditScore":700,"tenureMonths":24,"existingEmi":0}
                        """))
                .andExpect(status().isBadRequest());
        org.mockito.Mockito.verifyNoInteractions(service);
    }

    @Test void applicantErrorsMapTo404And503() throws Exception {
        when(service.submitLoanApplication(any(LoanApplication.class))).thenThrow(new ApplicantNotFoundException());
        mockMvc.perform(post("/loans").contentType(MediaType.APPLICATION_JSON).content(validRequest()))
                .andExpect(status().isNotFound());
        when(service.submitLoanApplication(any(LoanApplication.class))).thenThrow(new UserServiceUnavailableException());
        mockMvc.perform(post("/loans").contentType(MediaType.APPLICATION_JSON).content(validRequest()))
                .andExpect(status().isServiceUnavailable());
    }

    @Test void paginatedListingReturnsServiceResults() throws Exception {
        LoanApplication loan = new LoanApplication();
        loan.setUserId(42L); loan.setLoanAmount(new java.math.BigDecimal("20000"));
        loan.setStatus("APPROVED"); loan.setMonthlyEmi(new java.math.BigDecimal("1000.00"));
        when(service.getApplicationsForUser(eq(42L), any())).thenReturn(new PageImpl<>(java.util.List.of(loan), PageRequest.of(0, 20), 1));
        mockMvc.perform(get("/loans?userId=42&page=0&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("APPROVED"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    private String validRequest() {
        return """
                {"userId":42,"loanAmount":20000,"annualIncome":100000,"creditScore":700,"tenureMonths":12,"existingEmi":0}
                """;
    }
}
