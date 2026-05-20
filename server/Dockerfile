FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

COPY src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

RUN addgroup -S datenocold \
    && adduser -S datenocold -G datenocold \
    && chown -R datenocold:datenocold /app

ENV SERVER_PORT=8080
ENV SPRING_DATASOURCE_URL="jdbc:postgresql://datenocold-postgres:5432/datenocold"
ENV SPRING_DATASOURCE_DRIVER=org.postgresql.Driver
ENV SPRING_DATASOURCE_USERNAME=datenocold
ENV SPRING_DATASOURCE_PASSWORD=""
ENV SPRING_H2_CONSOLE_ENABLED=false
ENV SPRING_SQL_INIT_MODE=always
ENV JAVA_OPTS=""

COPY --from=build /workspace/target/*.jar /app/datenocold-server.jar

USER datenocold
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD wget -qO- http://127.0.0.1:${SERVER_PORT}/api/v1/health >/dev/null || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/datenocold-server.jar"]
