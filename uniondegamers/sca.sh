#!/bin/bash

docker run --rm \
  --network uniondegamers_default \
  -v "$PWD":/usr/src \
  -v dependency-check-data:/usr/share/dependency-check/data \
  -w /usr/src \
  -e NVD_API_KEY \
  maven:3.9-eclipse-temurin-25 \
  bash ./mvnw -B \
  org.owasp:dependency-check-maven:13.0.0:check \
  -DdataDirectory=/usr/share/dependency-check/data \
  -Dformats=HTML \
  -DnvdApiKeyEnvironmentVariable=NVD_API_KEY
