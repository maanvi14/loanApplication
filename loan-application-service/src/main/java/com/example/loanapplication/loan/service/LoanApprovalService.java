package com.example.loanapplication.loan.service;

import com.example.loanapplication.loan.entity.LoanApplication;
import com.example.loanapplication.loan.repository.LoanApplicationRepository;
import com.example.loanapplication.client.UserServiceClient;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

//We need the event class to create the event object and the publisher class to send it to Kafka.
import com.example.loanapplication.event.LoanStatusChangedEvent;
import com.example.loanapplication.event.LoanStatusChangedEventPublisher;
/*
 * MILESTONE 2:
 *
 * LoanApprovalService contains the business logic for evaluating
 * loan approval decisions.
 *
 * It is a Domain Service because it handles loan eligibility
 * and approval decisions separately from user management.
 */
@Service
public class LoanApprovalService {

    // Loan eligibility checks are applied in the requested order below.
    private static final int MIN_CREDIT_SCORE = 700;

    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final BigDecimal TWELVE = BigDecimal.valueOf(12);
    private static final BigDecimal HALF = new BigDecimal("0.50");
    private static final MathContext MC = new MathContext(24, RoundingMode.HALF_UP);
    @Value("${loan.annual-interest-rate}")
    private BigDecimal annualInterestRate;

    // Dependency used to communicate with the separate User Service.
    private final UserServiceClient userServiceClient;

    // Dependency used to save loan applications in the loan database.
    private final LoanApplicationRepository loanApplicationRepository;

    // Dependency used to publish loan status events to Kafka.
    private final LoanStatusChangedEventPublisher eventPublisher;

    /*
     * Constructor Injection:
     *
     * Spring provides all three required dependencies:
     * 1. LoanApplicationRepository – saves loan applications in MySQL.
     * 2. UserServiceClient – communicates with the separate User Service.
     * 3. LoanStatusChangedEventPublisher – publishes loan status events to Kafka.
     */
    public LoanApprovalService(
            LoanApplicationRepository loanApplicationRepository,
            UserServiceClient userServiceClient,
            LoanStatusChangedEventPublisher eventPublisher) {

        this.loanApplicationRepository = loanApplicationRepository;
        this.userServiceClient = userServiceClient;
        this.eventPublisher = eventPublisher;
    }

    /*
     * Evaluates a loan application using the defined business rules.
     *
     * Returns APPROVED if all rules are satisfied.
     * Otherwise, returns REJECTED.
     */
    public String evaluateLoan(LoanApplication application) {
        application.setMonthlyEmi(calculateEmi(application.getLoanAmount(), application.getTenureMonths()));
        String rejectionReason = null;
        if (application.getLoanAmount().compareTo(new BigDecimal("10000")) < 0 ||
                application.getLoanAmount().compareTo(new BigDecimal("1000000")) > 0) {
            rejectionReason = "AMOUNT_OUT_OF_RANGE";
        } else if (application.getTenureMonths() < 6 || application.getTenureMonths() > 60) {
            rejectionReason = "TENURE_OUT_OF_RANGE";
        } else if (application.getCreditScore() < MIN_CREDIT_SCORE) {
            rejectionReason = "LOW_CREDIT_SCORE";
        } else {
            BigDecimal monthlyIncome = application.getAnnualIncome().divide(TWELVE, MC);
            BigDecimal allowedPayment = monthlyIncome.multiply(HALF);
            if (application.getExistingEmi().add(application.getMonthlyEmi()).compareTo(allowedPayment) > 0) {
                rejectionReason = "NOT_AFFORDABLE";
            }
        }
        application.setRejectionReason(rejectionReason);
        if (rejectionReason != null) return "REJECTED";
        return "APPROVED";
    }

    private BigDecimal calculateEmi(BigDecimal principal, Integer tenureMonths) {
        BigDecimal monthlyRate = annualInterestRate.divide(new BigDecimal("1200"), MC);
        BigDecimal growth = ONE.add(monthlyRate, MC).pow(tenureMonths, MC);
        return principal.multiply(monthlyRate, MC).multiply(growth, MC)
                .divide(growth.subtract(ONE, MC), MC).setScale(2, RoundingMode.HALF_UP);
    }

    /*
     * 1. Checks whether the applicant exists in User Service.
     * 2. Evaluates the loan using business rules.
     * 3. Stores the approval decision.
     * 4. Saves the application in MySQL.
     * 5. Publishes the loan status event to Kafka.
     */
    public LoanApplication submitLoanApplication(LoanApplication application) {

        // A loan application must be associated with a user ID.
        if (application.getUserId() == null) {
            throw new IllegalArgumentException("User ID cannot be null");
        }

        // Call User Service to verify that the applicant exists.
        // If the user does not exist, the User Service returns an error.
        userServiceClient.getUserById(application.getUserId());

        // Evaluate the loan using the existing business rules.
        String decision = evaluateLoan(application);

        // Store the approval decision.
        application.setStatus(decision);

        // Save the application first so that the database generates its loan ID.
        LoanApplication savedApplication =
                loanApplicationRepository.save(application);

        // Create an event containing the saved loan details.
        LoanStatusChangedEvent event = new LoanStatusChangedEvent(
                savedApplication.getId(),
                savedApplication.getUserId(),
                savedApplication.getStatus(),
                savedApplication.getStatus().equals("APPROVED")
                        ? "Your loan has been approved"
                        : "Your loan has been rejected"
        );

        // Publish the event to Kafka.
        eventPublisher.publishEvent(event);

        // Return the saved loan application to the client.
        return savedApplication;
    }

    public Page<LoanApplication> getApplicationsForUser(Long userId, Pageable pageable) {
        return loanApplicationRepository.findByUserId(userId, pageable);
    }
}

