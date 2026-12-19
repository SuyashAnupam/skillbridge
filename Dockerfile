# ---- build stage: compile, run the tests, package the jar ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B clean package

# ---- run stage: small Java runtime only ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/skillbridge.jar app.jar
ENV SKILLBRIDGE_DATA=/app/data
EXPOSE 8080
# PORT is provided by the host (Render sets it); defaults to 8080 locally
CMD ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
