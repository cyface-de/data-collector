/*
 * Copyright 2020-2025 Cyface GmbH
 *
 * This file is part of the Cyface Data Collector.
 *
 *  The Cyface Data Collector is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  The Cyface Data Collector is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with the Cyface Data Collector.  If not, see <http://www.gnu.org/licenses/>.
 */
import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.DetektCreateBaselineTask
import java.net.URI

/**
 * The build gradle file for the Cyface Data Collector.
 *
 * @author Klemens Muthmann
 * @author Armin Schnabel
 */
plugins {
  id("idea")
  // Plugin to create executable jars
  //noinspection SpellCheckingInspection
  alias(libs.plugins.shadow)
  // Plugin to display the Gradle task graph
  //noinspection SpellCheckingInspection
  alias(libs.plugins.taskinfo)

  id("application")
  id("maven-publish")
  alias(libs.plugins.kotlin.jvm)

  // For static code checks
  alias(libs.plugins.detekt)
  // For Generation of Documentation
  alias(libs.plugins.dokka)
}
// Vert.x Gradle redeploy on file changes, see https://github.com/vert-x3/vertx-examples/tree/master/gradle-redeploy
application {
  mainClass.set("de.cyface.collector.Application")
}

group = "de.cyface"
version = "0.0.0" // Automatically overwritten by CI

val mainVerticleName = "de.cyface.collector.verticle.MainVerticle"
val watchForChange = "src/**/*"
val doOnChange = "./gradlew classes"
val conf = "conf.json"

tasks.run.get().args(
  listOf(
    "run",
    mainVerticleName,
    "--conf=$conf",
    "--redeploy=$watchForChange",
    "--launcher-class=${application.mainClass.get()}",
    "--on-redeploy=$doOnChange"
  )
)

kotlin {
  jvmToolchain(25)
}

// The Gradle version is in gradle/wrapper/gradle-wrapper.properties.
tasks.wrapper {
  distributionType = Wrapper.DistributionType.ALL
}

dependencies {
  // Vertx Framework
  implementation(libs.vertx.web)
  implementation(libs.vertx.mongo.client)
  implementation(libs.vertx.reactive.streams)

  // Kotlin Support
  implementation(libs.vertx.core)
  // Kotlin 2.4 needs the annotations (for example `@Nullable`), which Vert.x declares as optional
  compileOnly(libs.vertx.codegen)
  testCompileOnly(libs.vertx.codegen)
  implementation(libs.vertx.lang.kotlin)
  implementation(libs.vertx.lang.kotlin.coroutines)
  implementation(kotlin("stdlib-jdk8"))

  // Authentication
  implementation(libs.vertx.auth.common)
  implementation(libs.vertx.auth.mongo)
  implementation(libs.vertx.auth.oauth2)
  implementation(libs.vertx.auth.jwt)

  // Monitoring + Metrics
  implementation(libs.vertx.micrometer.metrics)
  implementation(libs.micrometer.registry.prometheus)

  // Logging
  implementation(libs.logback.classic)
  implementation(libs.logback.core)

  // Google Cloud Storage
  implementation(platform(libs.google.cloud.libraries.bom))
  implementation(libs.google.cloud.storage)

  // Utility
  implementation(libs.commons.lang3) // Using Validate

  // Testing Dependencies
  testImplementation(platform(libs.junit.bom))
  // Required for parameterized tests
  testImplementation(libs.junit.jupiter.params)
  testRuntimeOnly(libs.junit.jupiter.engine)
  // Explicit declaration required, so that the launcher version matches the JUnit version
  testRuntimeOnly(libs.junit.platform.launcher)
  testImplementation(libs.junit.jupiter)
  testImplementation(libs.hamcrest)
  testImplementation(libs.hamkrest)
  testImplementation(kotlin("reflect")) // Required by hamkrest
  testImplementation(kotlin("test"))
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.mockito.core)
  testImplementation(libs.mockito.junit.jupiter)
  testImplementation(libs.mockito.kotlin)

  testImplementation(libs.vertx.junit5)
  testImplementation(libs.vertx.web.client)
  testImplementation(libs.cyface.uploader)
  testImplementation(libs.testcontainers)

  // Required to create inline documentation
  dokkaPlugin(libs.dokka.kotlinAsJava)

  // Required for Linting
  detektPlugins(libs.detekt.formatting)
  detektPlugins(libs.detekt.rules.libraries)
}

tasks.withType<ShadowJar> {
  archiveClassifier.set("all")
  manifest {
    attributes(mapOf(
      "Main-Verticle" to mainVerticleName,
      "Main-Command" to "run",
    ))
  }
  // Shadow excludes duplicates before its transformers run. Let the service
  // files and the Kotlin module files of all dependencies reach the
  // transformers and keep only the first copy of any other file.
  duplicatesStrategy = DuplicatesStrategy.INCLUDE
  mergeServiceFiles()
  val transformed = listOf("META-INF/services/**", "META-INF/*.kotlin_module")
  filesNotMatching(transformed) {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
  }
}

// Mockito runs as a Java agent in the tests, as Mockito recommends. Newer JDKs
// do not allow loading agents at runtime anymore.
val mockitoAgent = configurations.create("mockitoAgent")
dependencies {
  mockitoAgent(libs.mockito.core) {
    isTransitive = false
  }
}

tasks.test {
  useJUnitPlatform()
  jvmArgs(
    "-javaagent:${mockitoAgent.asPath}",
    // Mockito appends its classes to the boot class path, which class data
    // sharing does not support. Turn sharing off instead of a JVM warning.
    "-Xshare:off",
    // Testcontainers loads native code through JNA.
    "--enable-native-access=ALL-UNNAMED",
    // Netty 4.1 (Vert.x 4) still uses sun.misc.Unsafe.
    "--sun-misc-unsafe-memory-access=allow",
  )
  testLogging {
    events("passed", "skipped", "failed")

    // Also show assert message (e.g. on the CI) when tests fail to identify cause
    showExceptions = true
    exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    showCauses = true
    showStackTraces = true
    showStandardStreams = false
  }
}

// Definitions for the maven-publish Plugin
publishing {
  // The following repositories are used to publish artifacts to.
  repositories {
    maven {
      name = "github"
      url = uri("https://maven.pkg.github.com/cyface-de/data-collector")
      credentials {
        username = (project.findProperty("gpr.user") ?: System.getenv("USERNAME")) as String
        password = (project.findProperty("gpr.key") ?: System.getenv("PASSWORD")) as String
      }
    }
    maven {
      name = "local"
      url = uri(rootProject.layout.buildDirectory.dir("repo"))
    }
  }
}

// The following repositories are used to load artifacts from.
repositories {
  mavenCentral()
  maven {
    name = "local"
    url = uri(rootProject.layout.buildDirectory.dir("repo"))
  }
  maven {
    name = "github"
    url = uri("https://maven.pkg.github.com/cyface-de/uploader")
    credentials {
      username = (project.findProperty("gpr.user") ?: System.getenv("USERNAME")) as String
      password = (project.findProperty("gpr.key") ?: System.getenv("PASSWORD")) as String
    }
  }
}

tasks.register<Copy>("copyCollectorToJwtCollector") {
  dependsOn(tasks.shadowJar)
  from(tasks.shadowJar.get().outputs)
  into("./build/docker/container-jwt/")
  rename("collector-(.*)-all.jar","collector-all.jar")
}

tasks.register<Copy>("copyCollectorToOAuthCollector") {
  dependsOn(tasks.shadowJar)
  from(tasks.shadowJar.get().outputs)
  into("./build/docker/container-oauth/")
  rename("collector-(.*)-all.jar","collector-all.jar")
}

/**
 * This is only used in dev environment.
 * <p>
 * This avoids copying a JAR into `src`.
 */
tasks.register<Copy>("copyToDockerBuildFolder") {
  dependsOn("copyCollectorToJwtCollector", "copyCollectorToOAuthCollector")
  into("./build/docker/")
  from("./src/main/docker/")
}

publishing {
  publications {
    //noinspection GroovyAssignabilityCheck
    create<MavenPublication>("publishExecutable") {
      //noinspection GroovyAssignabilityCheck
      from(components["java"])
    }
  }
}

// Begin detekt configuration
detekt {
  buildUponDefaultConfig = true // preconfigure defaults
  allRules = false // activate all available (even unstable) rules.
  config.from(files("$projectDir/config/detekt.yml")) // point to custom config, overwriting default behavior
}

// Detekt 1.23 knows JVM targets up to 22 only. The value just sets up the
// analysis of Detekt and does not change the byte code of the build.
val detektJvmTarget = "22"

tasks.withType<Detekt>().configureEach {
  jvmTarget = detektJvmTarget
  reports {
    html.required.set(true) // observe findings in your browser with structure and code snippets
    // xml.required.set(true) // checkstyle like format mainly for integrations like Jenkins
    // txt.required.set(true) // similar to the console output, contains issue signature to manually edit baseline files
    // sarif.required.set(true) // SARIF format (https://sarifweb.azurewebsites.net/) integrate with Github Code Scan
    // md.required.set(true) // simple Markdown format
  }
}

tasks.withType<DetektCreateBaselineTask>().configureEach {
  jvmTarget = detektJvmTarget
}

// End detekt configuration

// API documentation in build/dokka/html (`./gradlew dokkaGenerate`). The
// workflow gradle_publish.yml publishes it to GitHub Pages.
dokka {
  dokkaPublications.html {
    moduleName.set("collector")
  }
  dokkaSourceSets.main {
    includes.from("README.md")
    sourceLink {
      localDirectory.set(file("src/main/kotlin"))
      remoteUrl(
        "https://github.com/cyface-de/data-collector/tree/main/src/main/kotlin"
      )
      remoteLineSuffix.set("#L")
    }
  }
  pluginsConfiguration.html {
    customAssets.from("doc/storage-service.png")
  }
}

tasks.withType<JavaCompile>().configureEach {
  options.compilerArgs.add("-Xlint:deprecation")
}
