#!/bin/bash

docker run --rm \
  --network uniondegamers_default \
  -v "$PWD":/usr/src \
  -w /usr/src \
  -e SONAR_TOKEN \
  maven:3.9-eclipse-temurin-25 \
  bash ./mvnw -B -DskipTests clean verify \
  org.sonarsource.scanner.maven:sonar-maven-plugin:5.8.0.7211:sonar \
  -Dsonar.projectKey=uniondegamers \
  -Dsonar.host.url=http://sonarqube:9000

