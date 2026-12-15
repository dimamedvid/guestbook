# Простий образ лише з готового JAR (варіант з умови завдання, для локальної перевірки).
# Спочатку зібрати JAR у корені проєкту:   mvn clean package -pl web -am
# Потім у папці web:                     docker build -t mpf-labs-web .
#                                       docker run -p 8080:8080 -e SPRING_DATASOURCE_URL=jdbc:postgresql://... mpf-labs-web
# На Render використовується Dockerfile з кореня репозиторію (він сам збирає JAR).

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY target/web-*.jar app.jar
EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=prod
ENTRYPOINT ["java", "-jar", "app.jar"]
