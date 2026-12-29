plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(ktorLibs.plugins.ktor)
    alias(libs.plugins.kotlin.serialization)
}

group = "plazma.online.test.project"
version = "1.0.0-SNAPSHOT"

application {
    mainClass = "io.ktor.server.netty.EngineMain"
}

kotlin {
    jvmToolchain(21)
}

val installFrontend by tasks.registering(Exec::class) {
    workingDir("frontend")
    commandLine("npm", "ci")
    inputs.files("frontend/package.json", "frontend/package-lock.json")
    outputs.dir("frontend/node_modules")
}

val buildFrontend by tasks.registering(Exec::class) {
    dependsOn(installFrontend)
    workingDir("frontend")
    commandLine("npm", "run", "build")
    inputs.files(fileTree("frontend") {
        exclude("node_modules/**", "dist/**")
    })
    outputs.dir("frontend/dist")
}

tasks.named("run") {
    dependsOn(buildFrontend)
}

tasks.processResources {
    mustRunAfter(buildFrontend)
    from("frontend/dist") {
        into("web")
    }
}

dependencies {
    implementation(ktorLibs.server.config.yaml)
    implementation(ktorLibs.server.core)
    implementation(ktorLibs.server.netty)
    implementation(libs.logback.classic)
    implementation(libs.hikari)
    runtimeOnly(libs.postgresql)

    testImplementation(kotlin("test"))
    testImplementation(ktorLibs.server.testHost)
}
