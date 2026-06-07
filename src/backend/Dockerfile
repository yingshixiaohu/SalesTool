FROM postgres:16-alpine
WORKDIR /app
RUN apk add --no-cache openjdk21-jre-headless wget
COPY target/sales-intel-suite-api-0.1.0.jar /app/app.jar
EXPOSE 8088
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
