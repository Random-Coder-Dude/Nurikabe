plugins {
    kotlin("jvm") version "2.1.0"
    application
}

repositories {
    mavenCentral()
    maven("https://frcmaven.wpi.edu/artifactory/release/")
}

val wpilibVersion = "2026.2.1"
val nativeLibs by configurations.creating

dependencies {
    // Skiko rendering
    implementation("org.jetbrains.skiko:skiko-awt-runtime-linux-x64:0.156.1")

    // WPILib NT4 Java APIs
    implementation("edu.wpi.first.ntcore:ntcore-java:$wpilibVersion")
    implementation("edu.wpi.first.wpinet:wpinet-java:$wpilibVersion")
    implementation("edu.wpi.first.wpiutil:wpiutil-java:$wpilibVersion")

    // WPILib native binaries (published as .zip archives on FRCMaven)
    nativeLibs("edu.wpi.first.ntcore:ntcore-cpp:$wpilibVersion:linuxx86-64@zip")
    nativeLibs("edu.wpi.first.wpinet:wpinet-cpp:$wpilibVersion:linuxx86-64@zip")
    nativeLibs("edu.wpi.first.wpiutil:wpiutil-cpp:$wpilibVersion:linuxx86-64@zip")
}

val extractNatives by tasks.registering(Sync::class) {
    from(nativeLibs.map { zipTree(it) }) {
        include("**/*.so")
        eachFile { path = name }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("natives"))
}

tasks.named<JavaExec>("run") {
    dependsOn(extractNatives)
    val nativesDir = layout.buildDirectory.dir("natives").get().asFile.absolutePath
    jvmArgs("-Djava.library.path=$nativesDir")
}

application {
    mainClass.set("MainKt")
}
