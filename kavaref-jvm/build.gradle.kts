plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.dokka)
    alias(libs.plugins.maven.publish)
}

group = gropify.project.groupName
version = gropify.project.kavaref.bom.version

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
    implementation(projects.kavarefCore)
}