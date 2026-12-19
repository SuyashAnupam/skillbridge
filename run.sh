#!/bin/sh
# Build (skipping tests for speed) and start SkillBridge on http://localhost:8080
mvn -q clean package -DskipTests && java -jar target/skillbridge.jar "$@"
