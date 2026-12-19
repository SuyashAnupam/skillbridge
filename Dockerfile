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
# Vercel routes traffic to port 80 by default; Render overrides PORT with its own value
ENV PORT=80
# /tmp is writable on every host; data there is temporary (demo data is re-created on start-up)
ENV SKILLBRIDGE_DATA=/tmp/skillbridge-data
EXPOSE 80
CMD ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
