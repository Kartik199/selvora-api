FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

COPY target/selvora-backend-*.jar app.jar

EXPOSE 8080

ENV JAVA_OPTS="-Xmx512m -Xms256m"

ENTRYPOINT ["java", "-jar", "app.jar"]