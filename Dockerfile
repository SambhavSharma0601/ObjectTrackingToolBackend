# ============================
# 1️⃣ BUILD STAGE
# ============================
FROM maven:3.9.6-eclipse-temurin-17 AS build

# Set working directory
WORKDIR /app

# Copy pom.xml first (for dependency caching)
COPY pom.xml .

# Download dependencies (cached if pom.xml unchanged)
RUN mvn dependency:go-offline -B

# Copy project source
COPY src ./src

# Package the application
RUN mvn clean package -DskipTests


# ============================
# 2️⃣ RUN STAGE
# ============================
FROM eclipse-temurin:17-jre

WORKDIR /app

# Copy the built jar from build stage
COPY --from=build /app/target/*.jar app.jar

# Expose application port
EXPOSE 8080

# Default command to run the Spring Boot app
ENTRYPOINT ["java", "-jar", "app.jar"]