import com.diffplug.gradle.spotless.FormatExtension
import de.thetaphi.forbiddenapis.gradle.CheckForbiddenApis
import me.champeau.gradle.japicmp.JapicmpTask
import net.ltgt.gradle.errorprone.errorprone
import org.gradle.api.attributes.java.TargetJvmVersion
import org.gradle.plugins.ide.eclipse.model.ResourceFilterAppliesTo
import org.gradle.plugins.ide.eclipse.model.ResourceFilterType
import org.spongepowered.configurate.build.CorrectlyClassifyMilestonesRule

plugins {
    id("org.spongepowered.configurate.build.base")
    id("org.spongepowered.configurate.build.publishing")
    id("net.kyori.indra")
    id("net.kyori.indra.checkstyle")
    id("net.kyori.indra.crossdoc")
    id("net.ltgt.errorprone")
    id("me.champeau.gradle.japicmp")
    id("de.thetaphi.forbiddenapis")
    id("com.diffplug.spotless")
    pmd
}

val libs = the<VersionCatalogsExtension>().named("libs")
val rootDirectory = isolated.rootProject.projectDirectory

configurations.configureEach {
    resolutionStrategy {
        failOnDynamicVersions()
    }
}

dependencies {
    components {
        all(CorrectlyClassifyMilestonesRule::class.java)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.errorprone {
        disableWarningsInGeneratedCode = true
        disable("CanIgnoreReturnValueSuggester")
    }
    options.compilerArgs.add("-Xlint:-processing")
}

tasks.withType<Javadoc>().configureEach {
    val docletOptions = options
    if (docletOptions is StandardJavadocDocletOptions) {
        docletOptions.links(
            "https://lightbend.github.io/config/latest/api/",
            "https://fasterxml.github.io/jackson-core/javadoc/2.10/",
        )
        docletOptions.linkSource()
    }
}

indraCrossdoc {
    baseUrl(providers.gradleProperty("javadocPublishRoot"))
    nameBasedDocumentationUrlProvider {
        projectNamePrefix = "configurate-"
    }
}

dependencies {
    // error-prone compiler
    compileOnlyApi(libs.findLibrary("errorprone-annotations").get())
    errorprone(libs.findLibrary("errorprone").get())

    // Testing
    testImplementation(libs.findLibrary("assertj-core").get())
    testImplementation(platform(libs.findLibrary("junit-bom").get()))
    testImplementation(libs.findLibrary("junit-api").get())
    testRuntimeOnly(libs.findLibrary("junit-engine").get())
    testRuntimeOnly(libs.findLibrary("junit-launcher").get())
}

configurations.runtimeClasspath {
    shouldResolveConsistentlyWith(configurations.compileClasspath.get())
}

// Apply a license header
val lineSeparator: String = System.lineSeparator()
val licenseText = rootDirectory.file("LICENSE_HEADER").asFile
    .readLines(Charsets.UTF_8)
    .joinToString(lineSeparator, prefix = "/*$lineSeparator", postfix = "$lineSeparator */") { " * $it".trimEnd() }

fun FormatExtension.applyCommon() {
    toggleOffOn("@formatter:off", "@formatter:on")
    leadingTabsToSpaces()
    endWithNewline()
    trimTrailingWhitespace()
}

spotless {
    java {
        licenseHeader(licenseText)
        targetExclude("generated/**", "src/main/java/generated/**")
        importOrderFile(rootDirectory.file(".spotless/configurate.importorder"))
        applyCommon()
    }
    kotlinGradle {
        applyCommon()
    }
}

plugins.withId("org.jetbrains.kotlin.jvm") {
    spotless {
        kotlin {
            targetExclude("generated/**")
            licenseHeader(licenseText)
            ktfmt(libs.findVersion("ktfmt").get().requiredVersion).kotlinlangStyle()
            applyCommon()
        }
    }

    tasks.named("copyJavadoc") {
        enabled = false
    }
}

// Set up automatic module name
val automaticModuleName = "$group.configurate.${name.replace('-', '.')}"
tasks.jar {
    manifest.attributes["Automatic-Module-Name"] = automaticModuleName
}

// Configure target versions
indra {
    javaVersions {
        target(21)
        minimumToolchain(21)
        testWith(21, 25)
    }
}

val javaTarget = indra.javaVersions().target()
tasks.withType<JavaCompile>().configureEach {
    sourceCompatibility = javaTarget.get().toString()
    targetCompatibility = javaTarget.get().toString()
}

// Don't compile AP-generated sources from within IDE
// IntelliJ puts its output *within* the Gradle source root.....................

sourceSets.configureEach {
    tasks.named<JavaCompile>(compileJavaTaskName) {
        exclude("generated/**")
    }
}
tasks.withType<Checkstyle>().configureEach {
    exclude("generated/**")
}
tasks.withType<Pmd>().configureEach {
    exclude("generated/**")
}

eclipse {
    project {
        resourceFilter {
            appliesTo = ResourceFilterAppliesTo.FOLDERS
            type = ResourceFilterType.EXCLUDE_ALL
            matcher {
                id = "org.eclipse.ui.ide.multiFilter"
                arguments = "1.0-name-matches-true-false-generated"
            }
        }
    }
}

// Forbidden API validation
forbiddenApis {
    bundledSignatures = mutableSetOf("jdk-unsafe", "jdk-deprecated")
    failOnMissingClasses = false
}

val forbiddenApisTarget = indra.javaVersions().target()
tasks.withType<CheckForbiddenApis>().configureEach {
    targetCompatibility = forbiddenApisTarget.get().toString()
}

// Checkstyle (based on Sponge config)
// We have the checkstyle version exposed as a property for use in checkstyle's own CI
// do not modify the checkstyle configuration without an understanding of how they test against Configurate
dependencies {
    checkstyle(libs.findLibrary("stylecheck").get())
}

indra.checkstyle().set(
    providers.gradleProperty("checkstyleVersion").orElse(libs.findVersion("checkstyle").get().requiredVersion)
)

pmd {
    isConsoleOutput = true
    incrementalAnalysis = true
    ruleSetConfig = resources.text.fromFile(rootDirectory.file(".pmd/rules.xml"))
    toolVersion = libs.findVersion("pmd").get().requiredVersion
}

// API diff viewer

val previousArtifactPrefix = "$group:configurate-$name"
val apiDiffPrevious = configurations.dependencyScope("apiDiffPrevious") {
    defaultDependencies {
        // create based on git's previous tag
        val tags = indraGit.tagNames().get()
        if (tags.isNotEmpty()) {
            add(project.dependencies.create("$previousArtifactPrefix:${tags.last()}"))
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
