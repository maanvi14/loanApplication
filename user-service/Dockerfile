# Stage 1: Use Maven and Java 21 to build our Spring Boot application.
# This stage compiles the source code and generates the executable JAR.
FROM maven:3.9-eclipse-temurin-21 AS build

# Set /app as the working directory inside the build container.
WORKDIR /app

# Copy the root POM because all three microservices share this parent Maven project.
COPY pom.xml .

# Copy all module POMs so Maven can understand the complete multi-module project.
COPY user-service/pom.xml user-service/pom.xml
COPY loan-application-service/pom.xml loan-application-service/pom.xml
COPY notification-service/pom.xml notification-service/pom.xml

# Copy the User Service source code into the build container.
COPY user-service/src user-service/src

# Build User Service along with any required Maven modules and generate its JAR.
RUN mvn -pl user-service -am clean package -DskipTests


# Stage 2: Use only Java 21 to run the application.
# Maven is not needed after the application has been compiled.
FROM eclipse-temurin:21-jre

# Set the working directory inside the final runtime container.
WORKDIR /app

# Copy the generated User Service JAR from the build stage into the runtime stage.
COPY --from=build /app/user-service/target/*.jar app.jar

# Document that the User Service listens on port 8081.
EXPOSE 8081

# Start the Spring Boot application when the container launches.
ENTRYPOINT ["java", "-jar", "app.jar"]
