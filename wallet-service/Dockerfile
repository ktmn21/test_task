FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests clean package

FROM eclipse-temurin:17-jre
WORKDIR /app
ENV APP_DB_URL=jdbc:postgresql://db:5432/wallets \
    APP_DB_USER=wallet_app \
    APP_DB_PASSWORD=wallet_app \
    JAVA_OPTS=""
COPY --from=build /app/target/wallet-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -jar /app/app.jar"]

