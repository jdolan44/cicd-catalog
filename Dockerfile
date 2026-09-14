# Build stage
# FROM maven:3.9.6-eclipse-temurin-17 AS build with security vulnerabilities
FROM maven:3.9.16-eclipse-temurin-17-noble AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests
# Run stage
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /app/target/catalog-1.0-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]