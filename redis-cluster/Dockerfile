# ====== مرحله Build ======
FROM maven:3.9.9-eclipse-temurin-21 AS builder

# کپی سورس کد
WORKDIR /app
COPY pom.xml .
COPY src ./src

# ساخت JAR
RUN mvn clean package -DskipTests

# ====== مرحله Runtime ======
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

# کپی خروجی از مرحله Build
COPY --from=builder /app/target/*.jar app.jar

# پروفایل پیش‌فرض
ENV SPRING_PROFILES_ACTIVE=redis-plain

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
