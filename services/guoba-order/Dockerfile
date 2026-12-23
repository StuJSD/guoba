FROM 192.168.1.61:30500/base/eclipse-temurin:25-jre

WORKDIR /app

# 通用 jar 入口：各服务只需保证 target/ 下产出唯一可执行 jar。
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar

EXPOSE 8087

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
