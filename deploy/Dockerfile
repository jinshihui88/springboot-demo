# 在项目根目录执行：docker build -f deploy/Dockerfile -t springboot-demo:1.0.0 .
FROM eclipse-temurin:17-jre

RUN useradd --system --uid 10001 appuser
WORKDIR /app

COPY --chown=appuser:appuser target/springboot-demo-1.0.0.jar app.jar

USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
