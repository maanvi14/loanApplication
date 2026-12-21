package com.example.loanapplication.loan.service;

import com.example.loanapplication.client.UserServiceClient;
import com.example.loanapplication.loan.entity.LoanApplication;
import com.example.loanapplication.loan.repository.LoanApplicationRepository;
import com.example.loanapplication.loan.exception.ApplicantNotFoundException;
import com.example.loanapplication.loan.exception.UserServiceUnavailableException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.loanapplication.event.LoanStatusChangedEventPublisher;
class LoanApprovalServiceTest {
    private LoanApplicationRepository repository;
    private UserServiceClient userClient;
    private LoanStatusChangedEventPublisher eventPublisher;
    private LoanApprovalService service;

    @BeforeEach
    void setUp() {
        repository = mock(LoanApplicationRepository.class);
        userClient = mock(UserServiceClient.class);
        eventPublisher = mock(LoanStatusChangedEventPublisher.class);
        service = new LoanApprovalService(repository, userClient, eventPublisher);
        ReflectionTestUtils.setField(service, "annualInterestRate", new BigDecimal("12"));
    }

    private LoanApplication request(String amount, int months, int score, String income, String existing) {
        LoanApplication loan = new LoanApplication();
        loan.setUserId(1L);
        loan.setLoanAmount(new BigDecimal(amount));
        loan.setTenureMonths(months);
        loan.setCreditScore(score);
        loan.setAnnualIncome(new BigDecimal(income));
        loan.setExistingEmi(new BigDecimal(existing));
        return loan;
    }

    @Test void amountRangeAndInclusiveBoundaries() {
        assertEquals("AMOUNT_OUT_OF_RANGE", reason(request("9999.99", 24, 700, "1000000", "0")));
        assertNull(reason(request("10000", 24, 700, "1000000", "0")));
        assertNull(reason(request("1000000", 60, 700, "100000000", "0")));
        assertEquals("AMOUNT_OUT_OF_RANGE", reason(request("1000000.01", 24, 700, "100000000", "0")));
    }

    @Test void tenureRangeAndInclusiveBoundaries() {
        assertEquals("TENURE_OUT_OF_RANGE", reason(request("20000", 5, 700, "1000000", "0")));
        assertNull(reason(request("20000", 6, 700, "1000000", "0")));
        assertNull(reason(request("20000", 60, 700, "1000000", "0")));
        assertEquals("TENURE_OUT_OF_RANGE", reason(request("20000", 61, 700, "1000000", "0")));
    }

    @Test void creditThresholdAndFirstFailureOrder() {
        assertEquals("LOW_CREDIT_SCORE", reason(request("20000", 24, 699, "1000000", "0")));
        assertNull(reason(request("20000", 24, 700, "1000000", "0")));
        assertEquals("AMOUNT_OUT_OF_RANGE", reason(request("9999", 5, 500, "1", "0")));
    }

    @Test void affordabilityInclusiveBoundaryAndFailure() {
        LoanApplication probe = request("200000", 24, 700, "1000000", "0");
        service.evaluateLoan(probe);
        BigDecimal exactAnnualIncome = probe.getMonthlyEmi().multiply(new BigDecimal("24"));
        assertNull(reason(request("200000", 24, 700, exactAnnualIncome.toPlainString(), "0")));
        assertEquals("NOT_AFFORDABLE", reason(request("200000", 24, 700, "200000", "0")));
    }

    @Test void computesRequestedEmiWithHalfUpRounding() {
        LoanApplication loan = request("200000", 24, 700, "300000", "0");
        service.evaluateLoan(loan);
        assertEquals(new BigDecimal("9414.69"), loan.getMonthlyEmi());
    }

    @Test void submitsByCheckingUserBeforeRulesAndSavingEitherDecision() {
        LoanApplication loan = request("5000", 24, 700, "300000", "0");
        when(repository.save(loan)).thenReturn(loan);
        assertSame(loan, service.submitLoanApplication(loan));
        verify(userClient).getUserById(1L);
        verify(repository).save(loan);
        assertEquals("AMOUNT_OUT_OF_RANGE", loan.getRejectionReason());
        assertEquals("REJECTED", loan.getStatus());
    }

    @Test void approvedDecisionIsSaved() {
        LoanApplication loan = request("200000", 24, 700, "300000", "0");
        when(repository.save(loan)).thenReturn(loan);
        service.submitLoanApplication(loan);
        assertEquals("APPROVED", loan.getStatus());
        assertNull(loan.getRejectionReason());
        verify(repository).save(loan);
    }

    @Test void unknownApplicantAndUnavailableUserServiceSaveNothing() {
        LoanApplication loan = request("200000", 24, 700, "300000", "0");
        when(userClient.getUserById(1L)).thenThrow(new ApplicantNotFoundException());
        assertThrows(ApplicantNotFoundException.class, () -> service.submitLoanApplication(loan));
        verifyNoInteractions(repository);

        org.mockito.Mockito.doThrow(new UserServiceUnavailableException()).when(userClient).getUserById(1L);
        assertThrows(UserServiceUnavailableException.class, () -> service.submitLoanApplication(loan));
        verifyNoInteractions(repository);
    }

    @Test void listsApplicationsUsingUserScopedPageQuery() {
        var pageable = PageRequest.of(0, 10);
        when(repository.findByUserId(1L, pageable)).thenReturn(new PageImpl<>(java.util.List.of()));
        assertTrue(service.getApplicationsForUser(1L, pageable).isEmpty());
        verify(repository).findByUserId(1L, pageable);
    }

    private String reason(LoanApplication loan) {
        service.evaluateLoan(loan);
        return loan.getRejectionReason();
    }
}
