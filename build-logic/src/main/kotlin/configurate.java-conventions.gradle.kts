import de.thetaphi.forbiddenapis.gradle.CheckForbiddenApis
import net.ltgt.gradle.errorprone.errorprone
import org.gradle.accessors.dm.LibrariesForLibs
import org.gradle.plugins.ide.eclipse.model.ResourceFilterAppliesTo
import org.gradle.plugins.ide.eclipse.model.ResourceFilterType
import org.spongepowered.configurate.build.CorrectlyClassifyMilestonesRule

plugins {
    id("configurate.base-conventions")
    id("net.kyori.indra")
    id("net.kyori.indra.checkstyle")
    id("net.ltgt.errorprone")
    id("de.thetaphi.forbiddenapis")
    id("configurate.spotless-conventions")
    id("configurate.api-diff-conventions")
    pmd
}

val libs = the<LibrariesForLibs>()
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
    options.compilerArgs.add("-Xlint:-processing,-exports")
}

tasks.withType<Javadoc>().configureEach {
    val docletOptions = options
    if (docletOptions is StandardJavadocDocletOptions) {
        docletOptions.links("https://lightbend.github.io/config/latest/api/")
        docletOptions.linkSource()
    }
}

dependencies {
    // error-prone compiler
    compileOnlyApi(libs.errorprone.annotations)
    errorprone(libs.errorprone)

    // Testing
    testImplementation(libs.assertj.core)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.api)
    testRuntimeOnly(libs.junit.engine)
    testRuntimeOnly(libs.junit.launcher)
}

configurations.runtimeClasspath {
    shouldResolveConsistentlyWith(configurations.compileClasspath.get())
}

base {
    archivesName = "configurate-$name"
}

val moduleName = if (name == "core") "$group" else "$group.${name.replace('-', '.')}"
if (file("src/main/java/module-info.java").exists()) {
    val addReads = "$moduleName=ALL-UNNAMED"
    tasks.compileJava {
        options.compilerArgs.addAll(listOf("--add-reads", addReads))
    }
    tasks.javadoc {
        (options as CoreJavadocOptions).addStringOption("-add-reads", addReads)
    }
} else {
    tasks.jar {
        manifest.attributes["Automatic-Module-Name"] = moduleName
    }
}

// Configure target versions
indra {
    javaVersions {
        target(21)
        minimumToolchain(25)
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
    tasks.named<Pmd>(getTaskName("pmd", null)) {
        val platformClasses = javaLauncher.map { it.metadata.installationPath.file("lib/jrt-fs.jar") }
        classpath = output + compileClasspath + files(platformClasses)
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
    checkstyle(libs.stylecheck)
}

indra.checkstyle().set(
    providers.gradleProperty("checkstyleVersion").orElse(libs.versions.checkstyle.get())
)

pmd {
    isConsoleOutput = true
    incrementalAnalysis = true
    ruleSetConfig = resources.text.fromFile(rootDirectory.file(".pmd/rules.xml"))
    toolVersion = libs.versions.pmd.get()
}
