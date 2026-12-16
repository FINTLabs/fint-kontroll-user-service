plugins {
    kotlin("jvm") version "2.4.20"
    kotlin("plugin.spring") version "2.4.10"
    kotlin("plugin.jpa") version "2.4.20"
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0"
}

group = "no.novari"
version = "1.0-SNAPSHOT"
description = " "

repositories {
    mavenCentral()
    maven {
        url = uri("https://repo.fintlabs.no/releases")
    }
    mavenLocal()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-restclient")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.retry:spring-retry:2.0.13")
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("io.micrometer:micrometer-registry-prometheus")
    implementation("io.micrometer:micrometer-tracing")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-xml")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
//    implementation("io.github.oshai:kotlin-logging-jvm:7.0.13")
//    implementation("net.logstash.logback:logstash-logback-encoder:7.4")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.1.1")
    implementation("no.novari:kafka-starter:1.0.0")
    implementation("no.novari:flyt-cache:2.0.1")
    implementation(files("/Users/erling/repos/fint/fint-kontroll-authorization/build/libs/fint-kontroll-auth-0-SNAPSHOT-plain.jar"))
    implementation(files("/Users/erling/repos/fint/fint-kontroll-error-handling/build/libs/fint-kontroll-error-handling-0-SNAPSHOT-plain.jar"))
//    implementation("no.fintlabs:fint-kontroll-error-handling:1.1.0")
//    implementation("no.fintlabs:fint-kontroll-auth:1.3.11")
    implementation("no.fintlabs:fint-resource-server-security:1.1.0")
    implementation("no.novari:fint-administrasjon-resource-model-java:4.1.0")
    implementation("no.novari:fint-utdanning-resource-model-java:4.1.0")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")

    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testImplementation("io.mockk:mockk:1.14.11")
    testImplementation("com.h2database:h2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// kotlin {
//    compilerOptions {
//        freeCompilerArgs.addAll("-Xjsr305=strict")
//    }
// }

tasks.withType<Test> {
    useJUnitPlatform()
}

ktlint {
    version.set("1.8.0")
}

// Ktlint 1.8.0 embeds Kotlin compiler 2.2.21. Spring's dependency-management
// plugin otherwise upgrades that isolated tool classpath to the application's
// Kotlin version (2.4.20), which makes ktlint fail during compiler startup.
configurations.named("ktlint") {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion("2.2.21")
            because("ktlint 1.8.0 requires a consistent Kotlin compiler classpath")
        }
    }
}

tasks.named("check") {
    dependsOn("ktlintCheck")
}
