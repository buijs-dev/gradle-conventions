/**
 * Copyright (c) 2021 - 2026 Buijs Software
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated
 * documentation files (the "Software"), to deal in the Software without restriction, including without limitation the
 * rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to
 * permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the
 * Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE
 * WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR
 * OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package dev.buijs.conventions.gradle

import dev.buijs.kotlinstyle.gradle.KotlinStyleExtension
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.assertj.core.api.Assertions.assertThat
import org.gradle.api.Project
import org.gradle.api.artifacts.repositories.MavenArtifactRepository
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.testing.junitplatform.JUnitPlatformOptions
import org.gradle.internal.artifacts.repositories.AuthenticationSupportedInternal
import org.gradle.testfixtures.ProjectBuilder
import org.jetbrains.dokka.gradle.DokkaExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File
import org.gradle.api.tasks.testing.Test as TestTask

/** The convention plugins besides publishing, in process. */
class ConventionPluginsTest {

    @field:TempDir
    private lateinit var dir: File

    @Test
    fun `repositories are the public ones, Maven Local and Repsy, in that order`() {
        // given
        val repositories = project("dev.buijs.conventions.repositories").repositories

        // expect
        assertThat(repositories.map { it.name })
            .containsExactly("Gradle Central Plugin Repository", "MavenRepo", "MavenLocal", "Repsy")

        assertThat((repositories.getByName("Repsy") as MavenArtifactRepository).url.toString())
            .isEqualTo("https://repo.repsy.io/mvn/buijs-dev/maven")
    }

    @Test
    fun `Repsy is read anonymously`() {
        // given
        val repsy =
            project("dev.buijs.conventions.repositories").repositories.getByName("Repsy")
                as AuthenticationSupportedInternal

        // expect
        assertThat(repsy.configuredCredentials.isPresent).isFalse()
    }

    @Test
    fun `kotlin compiles for Java 25 with the shared compiler options`() {
        // given
        val project = project("dev.buijs.conventions.kotlin")
        val java = project.extensions.getByType(JavaPluginExtension::class.java)
        val compile =
            project.tasks
                .withType(KotlinJvmCompile::class.java)
                .getByName("compileKotlin")

        // expect
        assertThat(
            java.toolchain.languageVersion
                .get()
                .asInt(),
        ).isEqualTo(25)
        assertThat(java.sourceCompatibility.majorVersion).isEqualTo("25")
        assertThat(compile.compilerOptions.jvmTarget.get()).isEqualTo(JvmTarget.JVM_25)
        assertThat(compile.compilerOptions.javaParameters.get()).isTrue()
        assertThat(compile.compilerOptions.freeCompilerArgs.get())
            .containsExactly("-Xjsr305=strict")
        assertThat(project.tasks.names).contains("sourcesJar").doesNotContain("javadocJar")
    }

    @Test
    fun `kotlin tests run on the JUnit Platform with the agent and open flags`() {
        // given
        val test = project("dev.buijs.conventions.kotlin").tasks.getByName("test") as TestTask

        // expect
        assertThat(test.options).isInstanceOf(JUnitPlatformOptions::class.java)
        assertThat(test.jvmArgs).contains(
            "-XX:+EnableDynamicAgentLoading",
            "-Xshare:off",
            "--add-opens=java.base/java.lang.invoke=ALL-UNNAMED",
        )
    }

    @Test
    fun `kotlin tests fail on a test that JUnit cannot run`() {
        // given
        val test = project("dev.buijs.conventions.kotlin").tasks.getByName("test") as TestTask

        // expect
        assertThat(test.systemProperties)
            .containsEntry("junit.platform.discovery.issue.severity.critical", "WARNING")
    }

    @Test
    fun `library brings Kotlin, publishing, formatting, coverage and Dokka`() {
        // given
        val project = project("dev.buijs.conventions.library")

        // expect
        listOf(
            "java-library",
            "org.jetbrains.kotlin.jvm",
            "com.vanniktech.maven.publish",
            "dev.buijs.kotlin-style",
            "org.jetbrains.kotlinx.kover",
            "org.jetbrains.dokka",
        ).forEach { assertThat(project.pluginManager.hasPlugin(it)).describedAs(it).isTrue() }
    }

    @Test
    fun `gradle-plugin brings java-gradle-plugin with the same conventions`() {
        // given
        val project = project("dev.buijs.conventions.gradle-plugin")

        // expect
        listOf(
            "java-gradle-plugin",
            "org.jetbrains.kotlin.jvm",
            "com.vanniktech.maven.publish",
            "dev.buijs.kotlin-style",
        ).forEach { assertThat(project.pluginManager.hasPlugin(it)).describedAs(it).isTrue() }
    }

    @Test
    fun `formatting uses the MIT header by default`() {
        // given
        val style =
            project("dev.buijs.conventions.formatting")
                .extensions
                .getByType(KotlinStyleExtension::class.java)

        // expect
        assertThat(style.licenseHeader.get()).isEqualTo(LICENSE_HEADER.trim())
    }

    @Test
    fun `formatting reads the header from conventions licenseHeaderFile`() {
        // given
        File(dir, "HEADER").writeText("\n/** Licensed */\n\n")
        val project =
            conventionsProject(
                dir,
                DEFAULT_PROPERTIES + ("conventions.licenseHeaderFile" to "HEADER"),
                "dev.buijs.conventions.formatting",
            )

        // expect
        assertThat(
            project.extensions
                .getByType(KotlinStyleExtension::class.java)
                .licenseHeader
                .get(),
        ).isEqualTo("/** Licensed */")
    }

    @Test
    fun `coverage writes the XML and HTML reports on check`() {
        // given
        val project = project("dev.buijs.conventions.coverage")

        // expect
        assertThat(project.dependencyNames("check")).contains("koverXmlReport", "koverHtmlReport")
    }

    @ParameterizedTest
    @CsvSource(
        value = [
            "true, test",
            "false, ''",
            "absent, ''",
        ],
        nullValues = ["absent"],
    )
    fun `coverage leaves the test task alone only in a build that IntelliJ starts`(
        ideaActive: String?,
        disabled: String,
    ) {
        // given
        val project = withSystemProperty("idea.active", ideaActive) { project("dev.buijs.conventions.coverage") }
        var disabledTasks = emptySet<String>()

        // when
        project.extensions.getByType(KoverProjectExtension::class.java).currentProject {
            instrumentation { disabledTasks = disabledForTestTasks.get() }
        }

        // then
        assertThat(disabledTasks.joinToString()).isEqualTo(disabled)
    }

    @Test
    fun `dokka names the root after the display name and a module after itself`() {
        // given
        val root = project("dev.buijs.conventions.dokka")
        val module =
            ProjectBuilder
                .builder()
                .withParent(root)
                .withName("core")
                .withProjectDir(File(dir, "core"))
                .build()

        module.pluginManager.apply("dev.buijs.conventions.dokka")

        // expect
        assertThat(
            root.extensions
                .getByType(DokkaExtension::class.java)
                .moduleName
                .get(),
        ).isEqualTo("Sample JVM")
        assertThat(
            module.extensions
                .getByType(DokkaExtension::class.java)
                .moduleName
                .get(),
        ).isEqualTo("core")
    }

    @Test
    fun `dokka links every source set to its source on GitHub`() {
        // given
        val project = project("dev.buijs.conventions.kotlin", "dev.buijs.conventions.dokka")
        val sourceSet =
            project.extensions
                .getByType(DokkaExtension::class.java)
                .dokkaSourceSets
                .getByName("main")
        val link = sourceSet.sourceLinks.single()

        // expect
        assertThat(link.remoteUrl.get().toString())
            .isEqualTo("https://github.com/buijs-dev/sample-jvm/tree/main")
        assertThat(link.remoteLineSuffix.get()).isEqualTo("#L")
        assertThat(link.localDirectory.get().asFile).isEqualTo(project.rootDir)
    }

    private fun project(vararg plugins: String): Project = conventionsProject(dir, plugins = plugins)

    /** Runs [block] with the system property [name] set to [value], or without it when that is null. */
    private fun <T> withSystemProperty(
        name: String,
        value: String?,
        block: () -> T,
    ): T {
        val before = System.getProperty(name)
        setOrClear(name, value)
        try {
            return block()
        } finally {
            setOrClear(name, before)
        }
    }

    private fun setOrClear(
        name: String,
        value: String?,
    ) {
        if (value == null) {
            System.clearProperty(name)
        } else {
            System.setProperty(name, value)
        }
    }

    private fun Project.dependencyNames(task: String) =
        tasks.getByName(task).let { t -> t.taskDependencies.getDependencies(t).map { it.name } }

}
