import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":catalogue"))
    implementation("de.sciss:jump3r:1.0.5")
}

val assets = layout.buildDirectory.dir("assets")

tasks.register<JavaExec>("render") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("org.syncloud.mood.previews.MainKt")
    maxHeapSize = "768m"
    outputs.dir(assets)
    doFirst { delete(assets) }
    argumentProviders.add(CommandLineArgumentProvider { listOf(assets.get().asFile.absolutePath) })
}
