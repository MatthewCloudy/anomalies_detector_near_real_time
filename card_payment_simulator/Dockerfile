FROM maven:3.9-amazoncorretto-25-alpine AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src ./src
RUN mvn package -DskipTests

FROM amazoncorretto:25-alpine
WORKDIR /app
COPY --from=build /app/target/card_payment_simulator*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]