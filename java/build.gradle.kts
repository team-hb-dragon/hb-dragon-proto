plugins {
    kotlin("jvm") version "2.2.0"
    `maven-publish`
}

group = "com.hbdragon"
version = project.findProperty("version")?.toString() ?: "unspecified"

kotlin {
    jvmToolchain(21)
    sourceSets["main"].kotlin.srcDirs("src/main/kotlin", "src/main/java")
}

repositories {
    mavenCentral()
}

dependencies {
    api("com.google.protobuf:protobuf-java:4.28.3")
    api("com.google.protobuf:protobuf-kotlin:4.28.3")
    api("io.grpc:grpc-stub:1.75.0")
    api("io.grpc:grpc-protobuf:1.75.0")
    api("io.grpc:grpc-kotlin-stub:1.4.1")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
    compileOnly("javax.annotation:javax.annotation-api:1.3.2")
}

publishing {
    publications {
        create<MavenPublication>("gpr") {
            artifactId = "hb-dragon-proto"
            from(components["java"])
        }
    }
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/team-hb-dragon/hb-dragon-proto")
            credentials {
                username = System.getenv("GITHUB_ACTOR")
                password = System.getenv("GITHUB_TOKEN")
            }
        }
    }
}
