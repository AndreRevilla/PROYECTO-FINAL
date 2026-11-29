FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

COPY build/libs/java-ddd-example-0.0.1.jar /app/app.jar

EXPOSE 8030

ENTRYPOINT ["java", "-jar", "/app/app.jar", "mooc_backend", "server"]
