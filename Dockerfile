FROM gradle:9.9.3-jdk25 as builder
USER root
COPY . .
RUN gradle --no-daemon build
FROM gcr.io/distroless/java25:nonroot@sha256:1824306a43ade0e23658a606e8b6bd4422778a5e5d437cfc7c4035dce32396ca
ENV JAVA_TOOL_OPTIONS -XX:+ExitOnOutOfMemoryError
COPY --from=builder /home/gradle/build/libs/fint-kontroll-user-service-*.jar /data/app.jar
CMD ["/data/app.jar"]
