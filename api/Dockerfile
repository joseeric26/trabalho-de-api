# Compila a aplicação com Maven e Java 21.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
COPY src ./src

# O teste de integração roda localmente com PostgreSQL e JWT configurados.
RUN mvn -B -DskipTests package

# Executa apenas o JAR em uma imagem com Java 21.
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/target/trabalho-api-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]