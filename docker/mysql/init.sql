/*
 * GOAL: Automatically initialize the MySQL databases required by our three Spring Boot microservices when the MySQL Docker container
 * starts for the first time.
 *
 * User Service and Loan Application Service share loan_db, while Notification Service uses its own separate notification_db.
 */

-- Create the database shared by User Service and Loan Application Service.
CREATE DATABASE IF NOT EXISTS loan_db;

-- Create the separate database used by Notification Service.
CREATE DATABASE IF NOT EXISTS notification_db;