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

# docker run: Crea y ejecuta un contenedor
#--rm: Elimina el contenedor al terminar
#--network uniondegamers_default: Conecta el contenedor a la red de Docker Compose donde está SonarQube
#-v "$PWD":/usr/src: Comparte la carpeta actual del proyecto con el contenedor
#-w /usr/src: Establece el directorio de trabajo
#-e SONAR_TOKEN: Transfiere la variable de entorno con el token al contenedor
#maven:3.9-eclipse-temurin-25: Imagen que proporciona Maven y Java 25
#bash ./mvnw: Ejecuta el Maven Wrapper del proyecto

