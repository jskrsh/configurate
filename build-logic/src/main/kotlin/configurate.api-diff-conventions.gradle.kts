import me.champeau.gradle.japicmp.JapicmpTask
import org.gradle.api.attributes.java.TargetJvmVersion

plugins {
    id("net.kyori.indra")
    id("net.kyori.indra.git")
    id("me.champeau.gradle.japicmp")
}

dependencies.components.withModule("javax.activation:activation") {
    allVariants {
        withCapabilities {
            removeCapability("org.gradlex", "javax-activation-api")
        }
    }
}

val previousArtifactPrefix = "$group:configurate-$name"
val apiDiffPrevious = configurations.dependencyScope("apiDiffPrevious") {
    defaultDependencies {
        // create based on git's previous tag
        val tags = indraGit.tagNames().get()
        if (tags.isNotEmpty()) {
            add(project.dependencies.create("$previousArtifactPrefix:${tags.last().removePrefix("v")}"))
        }
    }
}

val apiDiffPreviousClasspath = configurations.resolvable("apiDiffPreviousClasspath") {
    extendsFrom(apiDiffPrevious.get())
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named<Usage>(Usage.JAVA_API))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named<Category>(Category.LIBRARY))
        attributeProvider(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, indra.javaVersions().target())
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named<Bundling>(Bundling.EXTERNAL))
    }
}

val apiDiffPreviousArchive = configurations.resolvable("apiDiffPreviousArchive") {
    isTransitive = false
    extendsFrom(apiDiffPrevious.get())
}

val apiDiffReportTitle = "${isolated.rootProject.name} API difference report for $name"
tasks.register<JapicmpTask>("apiDiff") {
    group = JavaBasePlugin.DOCUMENTATION_GROUP
    description = "Generate an API diff between the current source and the last tagged version."
    // Old artifact: output of old japicmp
    oldClasspath.from(apiDiffPreviousClasspath)
    oldArchives.from(apiDiffPreviousArchive)
    // New: Current compile classpath and api output
    newClasspath.from(configurations.compileClasspath)
    newArchives.from(configurations.apiElements.map { it.outgoing.artifacts.files })
    ignoreMissingClasses = true // TODO: Doesn't seem to respect the classpath parameters

    onlyModified = true
    htmlOutputFile = layout.buildDirectory.file("reports/api-diff-long.html")

    richReport {
        title = apiDiffReportTitle
        reportName = "api-diff.html"
    }
}
