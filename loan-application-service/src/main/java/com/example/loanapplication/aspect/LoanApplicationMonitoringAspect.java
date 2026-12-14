package com.example.loanapplication.aspect;

// AOP imports: Used to define pointcuts and different types of advice.
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;

// Spring import: Registers this class as a Spring-managed component.
import org.springframework.stereotype.Component;

// Logger imports: Used for application monitoring and debugging.
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * LoanApplicationMonitoringAspect
 *
 * PURPOSE:
 * Centralizes logging and performance monitoring (cross-cutting concerns) for the Loan Application Service.
 *
 * It monitors:
 * 1. LoanApprovalService - Internal loan approval business logic.
 * 2. UserServiceClient - Outgoing HTTP calls to the separate User Service.
 *
 * WHY AOP?
 * Logging and performance tracking are common requirements across methods.
 * Instead of repeating this code inside every business method, Spring AOP intercepts method calls through proxies and executes the advice automatically.
 */

@Aspect //@Aspect tells Spring that this class contains pointcuts and advice methods.

@Component //@Component registers this Aspect as a Spring bean so Spring can detect and use it.

public class LoanApplicationMonitoringAspect {

    // =========================================================================
    // LOGGER SETUP
    // =========================================================================

    // Creates a logger to print monitoring messages in the application console.
    //
    // private -> Accessible only within this class.
    // static  -> One shared logger for this class.
    // final   -> The logger reference cannot be reassigned.
    // getLogger() -> Associates log messages with this Aspect class.

    private static final Logger log =
            LoggerFactory.getLogger(LoanApplicationMonitoringAspect.class);


    // =========================================================================
    // POINTCUT 1: Monitoring LoanApprovalService, Real-world example: Like selecting all loan-related operations, such as loan approval, EMI calculation and loan application processing.
    // =========================================================================

    // @Pointcut defines WHICH method executions Spring AOP should intercept.
    //
    // execution(* com.example.loanapplication.loan.service.LoanApprovalService.*(..))
    //
    // execution(...) -> Matches method execution.
    // First *        -> Any return type (void, String, LoanApplication, etc.).
    // LoanApprovalService -> Targets this specific class.
    // Second *       -> Any method name inside the class.
    // (..)           -> Any number and type of method arguments.

    @Pointcut(
            "execution(* com.example.loanapplication.loan.service.LoanApprovalService.*(..))"
    )

    // This empty method acts as a reusable name for the pointcut expression.
    //
    // Instead of repeating the complete execution expression in every advice,
    // we can simply refer to loanServiceMethods().

    public void loanServiceMethods() {}


    // =========================================================================
    // POINTCUT 2: Monitoring UserServiceClient, Real-world example: Like monitoring every phone call made by the Loan Service to the User Service to verify applicant details.
    // =========================================================================

    // Targets all methods inside UserServiceClient.
    //
    // This client communicates with the separate User Service through HTTP.
    // Monitoring it helps identify slow requests and communication failures.

    @Pointcut(
            "execution(* com.example.loanapplication.client.UserServiceClient.*(..))"
    )

    // Reusable name for all methods inside UserServiceClient.

    public void userClientMethods() {}


    // =========================================================================
    // COMBINED POINTCUT: Monitoring both selected classes,Real-world example: Like applying the same monitoring rules to both internal loan processing and external User Service communication.
    // =========================================================================

    // || represents logical OR.
    //
    // The advice methods below execute for:
    // 1. Methods matching loanServiceMethods()
    // OR
    // 2. Methods matching userClientMethods().
    //
    // This avoids repeating both pointcut names in every advice annotation.

    @Pointcut("loanServiceMethods() || userClientMethods()")
    public void applicationMethods() {}


    // =========================================================================
    // ADVICE 1: @Before - Executes BEFORE the target method, Real-world example: When a customer applies for a loan, log that the loan approval process has started before checking eligibility.
    // =========================================================================

    // @Before runs immediately before the selected method starts.
    //
    // OBJECTIVE: To record when an important business operation or external service call begins execution.

    @Before("applicationMethods()")
    public void logMethodStart() {

        // Prints an INFO-level log when the intercepted method starts.
        log.info("Method execution started");
    }


    // =========================================================================
    // ADVICE 2: @After - Executes AFTER the target method exits, Real-world example: After processing a loan application, log that the operation has ended, whether it was approved or failed.
    // =========================================================================

    // @After runs after the method exits, whether it:
    // 1. Completes successfully.
    // 2. Throws an exception.
    //
    // It behaves similarly to a finally block.

    @After("applicationMethods()")
    public void logMethodCompletion() {

        // Confirms that the intercepted method has exited.
        log.info("Method execution completed");
    }


    // =========================================================================
    // ADVICE 3: @AfterReturning - Executes ONLY after successful execution, Real-world example: When a loan application is processed successfully, log that the operation completed without an exception.
    // =========================================================================

    // @AfterReturning runs only when the target method completes normally.
    //
    // If the target method throws an exception, this advice is skipped.
    //
    // OBJECTIVE: To identify successful completion of business operations.

    @AfterReturning("applicationMethods()")
    public void logSuccessfulExecution() {

        // Logs successful method execution.
        log.info("Method executed successfully");
    }


    // =========================================================================
    // ADVICE 4: @AfterThrowing - Executes when the target method throws an exception, Real-world example: If the User Service is unavailable while verifying an applicant, log the exception and its details for debugging.
    // =========================================================================

    // @AfterThrowing is triggered when an intercepted method throws an exception.
    //eg: User applies for a loan, our LoanApprovalService tries to verify the user, The user service is unavailable , an exception is thrown.Now @AfterThrowing automatically runs and logs the failure.
    // pointcut  -> Specifies which methods should be monitored.
    // "throwing = "exception" -> Capture the exception and give it the name exception.
    // Throwable exception -> Receives the actual exception.
    // log.error() -> prints the failure details and stack trace.
    //@AfterThrowing = Error occurs → Capture exception → Log failure.
    @AfterThrowing(
            pointcut = "applicationMethods()",
            throwing = "exception"
    )
    public void logException(Throwable exception) {

        // Logs the exception along with its complete stack trace.
        // This helps identify the reason and location of failures.
        log.error("Method execution failed", exception);
    }


    // =========================================================================
    // ADVICE 5: @Around - Wraps the ENTIRE target method execution, Real-world example: Like starting a stopwatch before loan processing and stopping it afterward to calculate the total time taken.
    // =========================================================================

    // @Around is the most flexible type of advice.
    //
    // Wraps the entire method execution. It allows us to perform operations before and after the actual method runs.
    // In this project, we used it to calculate how much time a method takes.

    @Around("applicationMethods()") //applies this advice to all methods selected by applicationMethods().
    public Object measureExecutionTime(
            ProceedingJoinPoint joinPoint) throws Throwable {
        /*object - can return any type of result from the original method.
        * ProceedingJointPoint -> It represents the intercepted method and provides proceed() to execute the actual method.
        * throws Throwable -> Required because proceed() can propagate exceptions.*/

        // Extracts the name of the method currently being executed.
        // Example: applyLoan, getUserById, verifyUser.
        // Real-world example: Identifies which operation is running such as applyLoan() or verifyUser().
        String methodName = joinPoint.getSignature().getName();

        // Records the starting time in nanoseconds.
        // nanoTime() is suitable for measuring elapsed execution time.
        long startTime = System.nanoTime();

        try {
            // proceed() invokes the actual target method.
            //
            // For LoanApprovalService, it executes the loan business logic.
            // For UserServiceClient, it executes the HTTP client operation.
            //  After starting the stopwatch, allow the actual loan approval or user verification operation to execute.
            // The result stores whatever value the original method returns.

            Object result = joinPoint.proceed();

            // Returns the original result to the caller.
            // This ensures AOP does not interfere with the method's functionality.
            return result;

        }
        finally {

            // finally executes whether the method succeeds or throws an exception.
            // why used finally? Because execution time should be logged even if the method fails.
            //Even if loan processing fails, the stopwatch must stop and record how long the operation took.
            // Subtracts start time from current time to calculate elapsed duration.
            // Divides by 1,000,000 to convert nanoseconds into milliseconds.

            long executionTime =
                    (System.nanoTime() - startTime) / 1_000_000;

            // Logs the method name and its total execution time.
            log.info(
                    "Execution time of {}: {} ms",
                    methodName,
                    executionTime
            );
        }
    }
}
