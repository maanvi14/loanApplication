package com.example.userservice.aspect;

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
 * UserServiceMonitoringAspect
 *
 * PURPOSE:
 * Centralizes logging and performance monitoring (cross-cutting concerns)
 * for the User Service.
 *
 * It monitors:
 * 1. User creation.
 * 2. Fetching user details.
 * 3. Checking for duplicate email addresses.
 *
 * WHY AOP?
 * Logging and performance tracking are common requirements across methods.
 * Instead of repeating this code inside every business method, Spring AOP
 * intercepts method calls through proxies and executes the advice automatically.
 */

@Aspect
// @Aspect tells Spring that this class contains pointcuts and advice methods.

@Component
// @Component registers this Aspect as a Spring bean so Spring can detect and use it.

public class UserServiceMonitoringAspect {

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
            LoggerFactory.getLogger(UserServiceMonitoringAspect.class);


    // =========================================================================
    // POINTCUT: Monitoring Internal Business Logic (UserService)
    // =========================================================================

    // @Pointcut defines WHICH method executions Spring AOP should intercept.
    //
    // execution(* com.example.userservice.service.UserService.*(..))
    //
    // execution(...) -> Matches method executions.
    // First *        -> Any return type (void, String, User, etc.).
    // UserService    -> Targets this specific class.
    // Second *       -> Any method name inside the class.
    // (..)           -> Any number and type of method arguments.
    //
    // IMPORTANT:
    // The package is com.example.userservice.service
    // because UserService.java is located directly inside the service package.

    @Pointcut(
            "execution(* com.example.userservice.service.UserService.*(..))"
    )

    // This empty method acts as a reusable name for the pointcut expression.
    //
    // Instead of repeating the complete execution expression in every advice,
    // we can simply refer to userServiceMethods().

    public void userServiceMethods() {}


    // =========================================================================
    // ADVICE 1: @Before - Executes BEFORE the target method
    // =========================================================================

    // @Before runs immediately before the selected UserService method starts.
    //
    // OBJECTIVE:
    // To record when a user-related business operation begins execution.
    //
    // Real-world example:
    // When a customer requests account creation, we log that the operation started.

    @Before("userServiceMethods()")
    public void logMethodStart() {

        // Prints an INFO-level log when the intercepted method starts.
        log.info("User Service method execution started");
    }


    // =========================================================================
    // ADVICE 2: @After - Executes AFTER the target method exits
    // =========================================================================

    // @After runs after the method exits, whether it:
    // 1. Completes successfully.
    // 2. Throws an exception.
    //
    // It behaves similarly to a finally block.
    //
    // Real-world example:
    // Whether account creation succeeds or fails, we log that the operation ended.

    @After("userServiceMethods()")
    public void logMethodCompletion() {

        // Confirms that the intercepted method has exited.
        log.info("User Service method execution completed");
    }


    // =========================================================================
    // ADVICE 3: @AfterReturning - Executes ONLY after successful execution
    // =========================================================================

    // @AfterReturning runs only when the target method completes normally.
    //
    // If the target method throws an exception, this advice is skipped.
    //
    // OBJECTIVE:
    // To identify successful completion of user-related operations.
    //
    // Real-world example:
    // When a new user is successfully saved in the database, we log success.

    @AfterReturning("userServiceMethods()")
    public void logSuccessfulExecution() {

        // Logs successful execution of the UserService method.
        log.info("User Service method executed successfully");
    }


    // =========================================================================
    // ADVICE 4: @AfterThrowing - Executes when the target method throws
    // an exception
    // =========================================================================

    // @AfterThrowing is triggered when an intercepted method throws an exception.
    //
    // pointcut  -> Specifies which methods should be monitored.
    // throwing  -> Connects the thrown exception to the parameter named exception.
    // Throwable -> Parent type of Java Exceptions and Errors.
    //
    // Real-world example:
    // If a duplicate email is detected during user creation, the exception
    // is logged to help identify the failure.

    @AfterThrowing(
            pointcut = "userServiceMethods()",
            throwing = "exception"
    )
    public void logException(Throwable exception) {

        // Logs the exception along with its complete stack trace.
        // This helps identify the reason and location of failures.
        log.error("User Service method execution failed", exception);
    }


    // =========================================================================
    // ADVICE 5: @Around - Wraps the ENTIRE target method execution
    // =========================================================================

    // @Around is the most flexible type of advice.
    //
    // It can execute logic both before and after the target method.
    //
    // ProceedingJoinPoint -> Represents the intercepted method execution
    // and provides the proceed() method to invoke the actual target method.
    //
    // Object -> Allows us to return the original method's result.
    //
    // throws Throwable -> Required because proceed() can propagate exceptions.
    //
    // Real-world example:
    // We measure how long fetching a customer's account details takes.

    @Around("userServiceMethods()")
    public Object measureExecutionTime(
            ProceedingJoinPoint joinPoint) throws Throwable {

        // Extracts the name of the method currently being executed.
        // Examples: createUser, getUserById, getAllUsers.
        String methodName = joinPoint.getSignature().getName();

        // Records the starting time in nanoseconds.
        // nanoTime() is suitable for measuring elapsed execution time.
        long startTime = System.nanoTime();

        try {

            // IMPORTANT:
            // proceed() invokes the actual UserService business method.
            //
            // The result stores whatever value the original method returns.
            // For example, a User object or a list of users.

            Object result = joinPoint.proceed();

            // Returns the original result to the caller.
            // This ensures AOP does not interfere with the method's functionality.
            return result;

        } finally {

            // finally executes whether the method succeeds or throws an exception.
            //
            // Subtracts start time from current time to calculate elapsed duration.
            // Divides by 1,000,000 to convert nanoseconds into milliseconds.

            long executionTime =
                    (System.nanoTime() - startTime) / 1_000_000;

            // Logs the method name and its total execution time.
            log.info(
                    "Execution time of UserService.{}: {} ms",
                    methodName,
                    executionTime
            );
        }
    }
}
