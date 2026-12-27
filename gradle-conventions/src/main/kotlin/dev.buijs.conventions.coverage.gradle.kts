// Code coverage with Kover on the JaCoCo engine: `check` writes build/reports/kover/report.xml
// (JaCoCo XML) and build/reports/kover/html. Applied to a multi-module root together with
// `dependencies { kover(project(":module")) }` for one report over all modules.
import dev.buijs.conventions.gradle.Conventions

plugins {
    base
    id("dev.buijs.conventions.repositories")
    id("org.jetbrains.kotlinx.kover")
}

// IntelliJ sets this property on every Gradle build that it starts. A terminal and CI do not have it.
val startedByIntelliJ =
    providers
        .systemProperty("idea.active")
        .map(String::toBoolean)
        .getOrElse(false)

kover {
    useJacoco(Conventions.JACOCO_VERSION)

    // "Run with Coverage" in IntelliJ adds a coverage agent of its own, and a JVM with two JaCoCo agents crashes.
    // As a result, `koverVerify` has no measurements in a build that IntelliJ starts. Run `check` in a terminal instead.
    if (startedByIntelliJ) {
        currentProject { instrumentation { disabledForTestTasks.add("test") } }
    }

    reports {
        filters { excludes { annotatedBy("*Generated*") } }

        total {
            xml { onCheck = true }

            html { onCheck = true }
        }
    }
}
