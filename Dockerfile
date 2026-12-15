# Docker-образ застосунку для Render (комплексна лабораторна робота).
# Render сам збирає образ з цього файлу; JAR заздалегідь збирати не треба.
# Двоетапна збірка: на першому етапі Maven збирає JAR, у другий (легкий) образ потрапляє лише JAR і JRE.

# ====== build stage ======
# Java 21, бо код компілюється з release 21 (pom.xml)
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# спочатку лише pom.xml: залежності завантажуються в окремий шар Docker
# і не завантажуються знову, якщо змінився тільки код
COPY pom.xml .
COPY core/pom.xml core/pom.xml
COPY persistence/pom.xml persistence/pom.xml
COPY web/pom.xml web/pom.xml
RUN mvn -B -q dependency:go-offline

# потім код усіх трьох модулів і збірка веб-модуля разом з core і persistence (-am).
# Тести тут не запускаємо: їх запускає GitHub Actions перед тим, як код потрапить у гілку deploy
COPY core core
COPY persistence persistence
COPY web web
RUN mvn -B -q -pl web -am package -DskipTests

# ====== runtime stage ======
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# запускаємо не від root
RUN addgroup -S app && adduser -S app -G app
USER app

COPY --from=build /app/web/target/*.jar app.jar

# Render передає порт у змінній PORT (Spring Boot: server.port=${PORT:8080})
EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=prod
# безкоштовний тариф Render дає 512 МБ памʼяті: JVM бере не більше 75 % і використовує простий GC
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -XX:TieredStopAtLevel=1"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
