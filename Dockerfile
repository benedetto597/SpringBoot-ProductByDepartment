FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
# The tests need PostgreSQL: CI runs them before this image is built.
RUN mvn -B -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

RUN groupadd -r app && useradd -r -g app -s /usr/sbin/nologin app

COPY --from=build /app/target/app.jar /tmp/app.jar

# Startup on a 0.1 CPU instance is the slow part of a cold visit: unpack the jar and record a
# class data sharing archive with a training run that stops once the context is ready (no database).
# TieredStopAtLevel=1 (C1 compiler only) trades peak throughput, which this demo does not need,
# for much faster startup.
RUN java -Djarmode=tools -jar /tmp/app.jar extract --destination /app \
    && rm /tmp/app.jar \
    && java -XX:+UseSerialGC -XX:ArchiveClassesAtExit=/app/app.jsa \
        -Dspring.context.exit=onRefresh \
        -Dspring.flyway.enabled=false \
        -Dspring.jpa.hibernate.ddl-auto=none \
        -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
        -Dspring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
        -Dspring.datasource.url=jdbc:postgresql://unused:5432/unused \
        -jar /app/app.jar \
    && chown -R app:app /app

USER app

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC -XX:SharedArchiveFile=/app/app.jsa -XX:TieredStopAtLevel=1"
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
