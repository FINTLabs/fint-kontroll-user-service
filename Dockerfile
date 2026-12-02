FROM gradle:9.9.3-jdk21 as builder
USER root
COPY . .
RUN gradle --no-daemon build
FROM gcr.io/distroless/java25@sha256:2b69a4e2c905ec18cdf267f4b3821ac9feaf737dae588a190f918079b380e434
ENV JAVA_TOOL_OPTIONS -XX:+ExitOnOutOfMemoryError
COPY --from=builder /home/gradle/build/libs/fint-kontroll-user-service-*.jar /data/app.jar
CMD ["/data/app.jar"]
