import org.misarch.gradle.MainMetricsForwarderTask
import org.misarch.gradle.SteadyStateMetricsForwarderTask

plugins {
    kotlin("jvm") version "2.5.0"
    id("io.gatling.gradle") version "3.13.5"
}

group = "org.misarch"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

// Keep Gatling (here and in buildSrc) at 3.13.x: 3.14 dropped the "var stats"/"unpack(...)" report data
// that the experiment-executor parses.
dependencies {
    implementation("io.gatling:gatling-core:3.13.5")
    implementation("io.gatling:gatling-core-java:3.13.5")
    implementation("io.gatling:gatling-http-java:3.13.5")
    implementation("io.gatling:gatling-app:3.13.5")
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(21)
}

fun registerSimulation(taskName: String, simulation: String, reportDir: String) =
    tasks.register<JavaExec>(taskName) {
        group = "gatling"
        dependsOn("compileGatlingKotlin")
        mainClass.set("io.gatling.app.Gatling")
        classpath = sourceSets["gatling"].runtimeClasspath
        args(
            "-s", "org.misarch.$simulation",
            "-rf", "build/reports/gatling/$reportDir",
            "-la", "gradle",
            "-bf", GradleVersion.current().version,
        )
        jvmArgs(
            "-Dfile.encoding=UTF-8",
            "--add-opens", "java.base/java.lang=ALL-UNNAMED",
        )
    }

registerSimulation("warmUp", "WarmUpSimulation", "warmup")
registerSimulation("steadyState", "SteadyStateSimulation", "steadystate")
registerSimulation("mainSimulation", "MainSimulation", "main")

tasks.register<SteadyStateMetricsForwarderTask>("steadyStateForwardMetrics") {
    mustRunAfter("steadyState")
}

tasks.register<MainMetricsForwarderTask>("mainForwardMetrics") {
    mustRunAfter("mainSimulation")
}
