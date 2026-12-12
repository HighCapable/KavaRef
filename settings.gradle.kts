enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

plugins {
    id("com.highcapable.gropify") version "1.0.2"
}

gropify {
    global {
        sourceCode {
            includeKeys("^project\\..*$".toRegex())
            isRestrictedAccessEnabled = true
        }
    }

    rootProject {
        common {
            isEnabled = false
        }
        buildscript {
            isEnabled = true
        }
    }

    projects(":samples") {
        common {
            isEnabled = false
        }
    }
    projects(
        ":samples:demo-android",
        ":samples:demo-jvm"
    ) {
        sourceCode {
            isEnabled = false
        }
    }

    projects(":kavaref-bom") {
        jvm {
            isEnabled = false
        }
    }

    projects(":kavaref-android") {
        sourceCode {
            className = "Android"
        }
    }
    projects(":kavaref-jvm") {
        sourceCode {
            className = "JVM"
        }
    }
    projects(":kavaref-runtime-stub") {
        sourceCode {
            className = "Stub"
        }
    }

    projects(
        ":kavaref-core",
        ":kavaref-android-lint",
    ) {
        sourceCode {
            className = rootProject.name
        }
    }
}

rootProject.name = "KavaRef"

include(":samples:demo-android", ":samples:demo-jvm")
include(":kavaref-bom")
include(":kavaref-core", ":kavaref-extension", ":kavaref-runtime-stub", ":kavaref-android", ":kavaref-jvm")
include(":kavaref-android-lint")