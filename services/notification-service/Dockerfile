# syntax=docker/dockerfile:1
# Stage build chạy theo kiến trúc của máy build (arm64 trên Mac) để Maven không phải chạy qua QEMU.
# File JAR không phụ thuộc CPU nên stage runtime bên dưới vẫn build được cho linux/amd64.
FROM --platform=$BUILDPLATFORM maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.m2 ./mvnw -pl services/notification-service -am clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S -g 10001 spring && adduser -S -u 10001 -G spring spring
WORKDIR /app
COPY --from=builder /workspace/services/notification-service/target/*.jar app.jar
# UID số để Kubernetes (runAsNonRoot) kiểm chứng được container không chạy bằng root
USER 10001:10001
EXPOSE 8086
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
