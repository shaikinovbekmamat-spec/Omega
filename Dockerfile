FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /app
COPY gradlew build.gradle settings.gradle ./
COPY gradle ./gradle
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
COPY src ./src
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar

FROM eclipse-temurin:21-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 --create-home omega
WORKDIR /app
COPY --from=build --chown=omega:omega /app/build/libs/*.jar omega.jar
USER omega

# Vercel/Railway могут переопределить PORT; локальный Docker Compose сохраняет порт 8081
ENV PORT=8081
EXPOSE 8081

# Ключевое изменение: передаем порт из ENV в аргументы Spring Boot
ENTRYPOINT ["sh", "-c", "if [ -n \"$DATABASE_URL\" ]; then case \"$DATABASE_URL\" in jdbc:*) export SPRING_DATASOURCE_URL=\"$DATABASE_URL\" ;; postgresql://*) export SPRING_DATASOURCE_URL=\"jdbc:$DATABASE_URL\" ;; postgres://*) export SPRING_DATASOURCE_URL=\"jdbc:postgresql://${DATABASE_URL#postgres://}\" ;; esac; fi; exec java -Xmx512m -Xms256m -XX:+UseG1GC -jar /app/omega.jar --server.port=${PORT}"]
