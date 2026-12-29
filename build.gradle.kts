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

fun Exec.configureFrontendBuild() {
    dependsOn(installFrontend)
    workingDir("frontend")
    inputs.files(fileTree("frontend") {
        exclude("node_modules/**", "dist/**")
    })
}

val buildFrontend by tasks.registering(Exec::class) {
    configureFrontendBuild()
    commandLine("npm", "run", "build")
    outputs.dir("frontend/dist")
}

// Локальный эскиз доступен только в run. В дистрибутив попадает обычная сборка из frontend/dist.
val localFrontend = layout.buildDirectory.dir("local-frontend")
val buildLocalFrontend by tasks.registering(Exec::class) {
    configureFrontendBuild()
    val webDir = localFrontend.get().dir("web").asFile
    commandLine("npm", "run", "build", "--", "--mode", "sketch", "--outDir", webDir, "--emptyOutDir")
    inputs.files("dev_docs/order-sketch.html")
    outputs.dir(localFrontend)
}

tasks.named<JavaExec>("run") {
    dependsOn(buildLocalFrontend)
    classpath = files(localFrontend) + classpath
}

tasks.processResources {
    mustRunAfter(buildFrontend)
    from("frontend/dist") {
        into("web")
    }
}

// Тесты сервера не должны применять миграции по рабочим реквизитам.
tasks.test {
    setEnvironment(environment - setOf("DB_URL", "DB_USER", "DB_PASSWORD"))
}

dependencies {
    implementation(ktorLibs.server.config.yaml)
    implementation(ktorLibs.server.contentNegotiation)
    implementation(ktorLibs.serialization.kotlinx.json)
    implementation(ktorLibs.server.core)
    implementation(ktorLibs.server.netty)
    implementation(libs.logback.classic)
    implementation(libs.hikari)
    implementation(libs.flyway.core)
    runtimeOnly(libs.flyway.postgresql)
    runtimeOnly(libs.postgresql)

    testImplementation(kotlin("test"))
    testImplementation(ktorLibs.server.testHost)
}
