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
ENTRYPOINT ["sh", "-c", "if [ -n \"$DATABASE_URL\" ]; then raw=\"$DATABASE_URL\"; raw=\"${raw#jdbc:}\"; raw=\"${raw#postgresql://}\"; raw=\"${raw#postgres://}\"; authority=\"${raw%%/*}\"; path=\"${raw#*/}\"; if [ \"$authority\" != \"${authority#*@}\" ]; then userinfo=\"${authority%@*}\"; authority=\"${authority#*@}\"; export DB_USERNAME=\"${userinfo%%:*}\"; export DB_PASSWORD=\"${userinfo#*:}\"; fi; case \"$path\" in *\\?*) path=\"${path}&sslmode=require\";; *) path=\"${path}?sslmode=require\";; esac; export SPRING_DATASOURCE_URL=\"jdbc:postgresql://${authority}/${path}\"; fi; exec java -Xmx512m -Xms256m -XX:+UseG1GC -jar /app/omega.jar --server.port=${PORT}"]
