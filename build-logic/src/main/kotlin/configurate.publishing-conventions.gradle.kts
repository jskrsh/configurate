plugins {
    id("configurate.base-conventions")
    `maven-publish`
}

val publication = publishing.publications.create<MavenPublication>("maven") {
    artifactId = "configurate-${project.name}"

    // Don't publish version ranges
    versionMapping {
        usage(Usage.JAVA_API) { fromResolutionResult() }
        usage(Usage.JAVA_RUNTIME) { fromResolutionResult() }
    }

    pom {
        name = artifactId
        description = provider { project.description }
        url = "https://github.com/jskrsh/configurate"
        licenses {
            license {
                name = "Apache License, Version 2.0"
                url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
            }
        }
        scm {
            url = "https://github.com/jskrsh/configurate"
            connection = "scm:git:https://github.com/jskrsh/configurate.git"
        }
    }
}

plugins.withId("java-library") {
    publication.from(components["java"])
}

plugins.withId("java-platform") {
    publication.from(components["javaPlatform"])
}

publishing {
    repositories {
        maven("https://repo.jskrsh.com/releases") {
            name = "jskrsh"
            credentials {
                username = providers.environmentVariable("MAVEN_USER").orNull
                password = providers.environmentVariable("MAVEN_SECRET").orNull
            }
        }
    }
}
