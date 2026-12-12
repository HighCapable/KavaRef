plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.dokka)
    alias(libs.plugins.maven.publish)
}

group = gropify.project.groupName
version = gropify.project.kavaref.bom.version

android {
    namespace = gropify.project.kavaref.android.namespace
    compileSdk = gropify.project.android.compileSdk

    defaultConfig {
        minSdk = gropify.project.android.minSdk
        consumerProguardFiles("consumer-rules.pro")
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dokka {
    // Link the core types used in the public API to the KDoc of KavaRef.
    dokkaSourceSets.configureEach {
        val module = gropify.project.kavaref.core.moduleName
        externalDocumentationLinks.register(module) {
            url("${gropify.project.kdoc.url}/$module/")
            packageListUrl = rootProject.layout.projectDirectory
                .file("$module/build/dokka/html/$module/package-list")
                .asFile.toURI()
        }
    }
}

tasks.matching { it.name.startsWith("dokka") }.configureEach {
    dependsOn(":${gropify.project.kavaref.core.moduleName}:dokkaGeneratePublicationHtml")
}

dependencies {
    lintPublish(projects.kavarefAndroidLint)
    implementation(projects.kavarefCore)

    implementation(platform(libs.betterandroid.bom))
    implementation(libs.betterandroid.system.extension) {
        exclude(group = gropify.project.groupName)
    }

    implementation(libs.androidx.annotation)
}