FROM eclipse-temurin:25-jdk-noble AS build

WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -DskipTests dependency:go-offline

COPY src src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -DskipTests package

FROM eclipse-temurin:25-jre-noble AS runtime

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system --gid 10001 matmastart \
    && useradd --system --uid 10001 --gid matmastart --home-dir /app --shell /usr/sbin/nologin matmastart

WORKDIR /app
COPY --from=build /workspace/target/backend-*.jar /app/app.jar
COPY --chmod=755 docker-entrypoint.sh /app/docker-entrypoint.sh
RUN chown -R matmastart:matmastart /app

USER 10001:10001
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=90s --retries=5 \
    CMD curl --fail --silent --show-error http://127.0.0.1:8080/actuator/health >/dev/null || exit 1

ENTRYPOINT ["/app/docker-entrypoint.sh"]
