import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType

plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "com.sinar"
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

sourceSets {
    main {
        java.setSrcDirs(listOf("src"))
        resources.setSrcDirs(listOf("resources"))
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

val resolvedLocalIdePath = providers.gradleProperty("localIdePath").orNull
    ?: listOf(
        "${System.getProperty("user.home")}/Applications/IntelliJ IDEA.app",
        "/Applications/IntelliJ IDEA.app"
    ).firstOrNull { file(it).exists() }

dependencies {
    intellijPlatform {
        if (resolvedLocalIdePath != null) {
            local(resolvedLocalIdePath)
        } else {
            create(IntelliJPlatformType.IntellijIdeaCommunity, "2024.2")
        }
    }
}

intellijPlatform {
    pluginConfiguration {
        version = providers.gradleProperty("pluginVersion")
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = provider { null }
        }
    }
    pluginVerification {
        ides {
            if (resolvedLocalIdePath != null) {
                local(resolvedLocalIdePath)
            } else {
                recommended()
            }
        }
    }
}

tasks {
    withType<JavaCompile> {
        options.encoding = "UTF-8"
    }
}
