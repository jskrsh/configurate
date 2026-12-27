import com.diffplug.gradle.spotless.SpotlessExtension
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

plugins {
    alias(libs.plugins.gitpatcher)
    alias(libs.plugins.spotless) apply false
}

gitPatcher.patchedRepos {
    register("snakeyaml") {
        submodule = "snakeyaml-upstream"
        target.set(file("snakeyaml"))
        patches.set(file("snakeyaml-patches"))
    }
    register("typesafeConfig") {
        submodule = "typesafe-config-upstream"
        target.set(file("typesafe-config"))
        patches.set(file("typesafe-config-patches"))
    }
}

subprojects {
    apply(plugin = "java-library")
    apply(plugin = "com.diffplug.spotless")

    group = "configurate.thirdparty"
    version = "version-from-submodule"

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.isWarnings = false
        options.compilerArgs.addAll(listOf("-Xlint:none", "-nowarn", "-XDsuppressNotes"))
    }

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }
}

val disableAutoPatchApply = providers.gradleProperty("vendor.disableAutoPatchApply")
    .map { it.toBoolean() }.orElse(false).get()
if (disableAutoPatchApply) {
    logger.lifecycle("Compilation tasks will not trigger patch apply; vendor.disableAutoPatchApply=true")
}

fun Element.childElements(): List<Element> {
    val nodes = childNodes
    return (0 until nodes.length).map { nodes.item(it) }.filterIsInstance<Element>()
}

fun Element.childElements(tagName: String): List<Element> = childElements().filter { it.tagName == tagName }

fun Element.childText(tagName: String): String = childElements(tagName).firstOrNull()?.textContent?.trim().orEmpty()

val scalaLibrary = libs.vendor.scala
val junitLibrary = libs.vendor.junit
val liftJsonLibrary = libs.vendor.lift.json

val snakeyamlPom = layout.projectDirectory.file("snakeyaml-upstream/pom.xml").asFile
val mavenPropertyPattern = Regex("\\\$\\{([^}]+)\\}")

project(":snakeyaml") {
    if (snakeyamlPom.exists()) {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(snakeyamlPom).documentElement
        val properties = document.childElements("properties")
            .flatMap { it.childElements() }
            .associate { it.tagName to it.textContent.trim() }

        val scopes = mapOf(
            "test" to "testImplementation",
            "compile" to "implementation",
            "runtime" to "runtimeOnly",
            "provided" to "compileOnly",
        )

        dependencies {
            document.childElements("dependencies")
                .flatMap { it.childElements("dependency") }
                .forEach { dep ->
                    val group = dep.childText("groupId")
                    val artifact = dep.childText("artifactId")
                    val version = mavenPropertyPattern.replace(dep.childText("version")) { properties[it.groupValues[1]] ?: it.value }
                    val configuration = scopes[dep.childText("scope")]
                    if (configuration != null) {
                        add(configuration, "$group:$artifact:$version")
                        if (configuration == "testImplementation") {
                            add("testAnnotationProcessor", "$group:$artifact:$version")
                        }
                    }
                }
        }
    }

    extensions.configure<SpotlessExtension> {
        java {
            targetExclude("src/main/java9/**") // upstream doesn't format this for some reason
            eclipse().configFile("../snakeyaml-upstream/src/etc/eclipse-java-google-style.xml")
        }
    }

    val applyPatches = rootProject.tasks.named("applySnakeyamlPatches")
    tasks.withType<JavaCompile>().configureEach {
        options.release = 21
        if (!disableAutoPatchApply) {
            dependsOn(applyPatches)
        }
    }
    tasks.withType<ProcessResources>().configureEach {
        if (!disableAutoPatchApply) {
            dependsOn(applyPatches)
        }
    }
    tasks.named("spotlessJava") {
        if (!disableAutoPatchApply) {
            dependsOn(applyPatches)
        }
    }

    tasks.named<Test>("test") {
        environment(
            mapOf(
                "EnvironmentKey1" to "EnvironmentValue1",
                "environmentEmpty" to "",
            )
        )
        filter {
            // needs classpath provided via expansions, doesn't seem to be easily doable with the maven-style property names
            excludeTest("org.yaml.snakeyaml.issues.issue318.ContextClassLoaderTest", null)
        }
    }

    // Set up multi-release jar
    val sourceSets = the<SourceSetContainer>()
    val main = sourceSets.named("main")
    val java9 = sourceSets.create("java9") {
        compileClasspath += main.get().compileClasspath
        runtimeClasspath += main.get().runtimeClasspath
        java.setSrcDirs(listOf("src/main/java9"))
    }

    dependencies {
        "java9Implementation"(main.map { it.output })
    }

    tasks.named<Jar>("jar") {
        from(java9.output) {
            into("META-INF/versions/9/")
            exclude("module-info.class") // not used for our purposes
        }
        manifest {
            attributes(mapOf("Multi-Release" to "true"))
        }
    }

    val mainClassesDirs = main.get().output.classesDirs
    tasks.named<JavaCompile>(java9.compileJavaTaskName) {
        options.compilerArgumentProviders.add(
            CommandLineArgumentProvider { listOf("--patch-module=org.yaml.snakeyaml=${mainClassesDirs.asPath}") }
        )
    }
}

project(":typesafe-config") {
    apply(plugin = "scala")

    val sourceSets = the<SourceSetContainer>()
    val extraTestResources = sourceSets.create("extraTestResources") {
        resources.srcDir("../test-lib/src/test/resources")
    }

    dependencies {
        // something breaks if we only add to testImplementation
        "implementation"(scalaLibrary)

        "testImplementation"(junitLibrary)
        "testImplementation"(liftJsonLibrary)
    }

    val applyPatches = rootProject.tasks.named("applyTypesafeConfigPatches")

    tasks.withType<JavaCompile>().configureEach {
        options.release = 21
        if (!disableAutoPatchApply) {
            dependsOn(applyPatches)
        }
    }

    tasks.withType<ScalaCompile>().configureEach {
        if (!disableAutoPatchApply) {
            dependsOn(applyPatches)
        }
        options.encoding = "UTF-8"
        scalaCompileOptions.additionalParameters.addAll(listOf("-target:jvm-1.8", "-nowarn"))
    }

    tasks.withType<ProcessResources>().configureEach {
        if (!disableAutoPatchApply) {
            dependsOn(applyPatches)
        }
    }

    tasks.named<Test>("test") {
        classpath += extraTestResources.output
        // from build.sbt
        environment(
            mapOf(
                "testList.0" to "0",
                "testList.1" to "1",
                "CONFIG_FORCE_b" to "5",
                "CONFIG_FORCE_testList_0" to "10",
                "CONFIG_FORCE_testList_1" to "11",
                "CONFIG_FORCE_42___a" to "1",
                "CONFIG_FORCE_a_b_c" to "2",
                "CONFIG_FORCE_a__c" to "3",
                "CONFIG_FORCE_a___c" to "4",
                "CONFIG_FORCE_akka_version" to "foo",
                "CONFIG_FORCE_akka_event__handler__dispatcher_max__pool__size" to "10",
                "SECRET_A" to "A", // ConfigTest.renderShowEnvVariableValues
                "SECRET_B" to "B", // ConfigTest.renderShowEnvVariableValues
                "SECRET_C" to "C", // ConfigTest.renderShowEnvVariableValues
                "MY_LIST_0" to "a", // ConfigTest.envVariableListExpansion
                "MY_LIST_1" to "b", // ConfigTest.envVariableListExpansion
                "MY_LIST_2" to "c", // ConfigTest.envVariableListExpansion
                "NUM_LIST_0" to "1", // ConfigTest.envVariableListExpansion
                "NUM_LIST_1" to "2", // ConfigTest.envVariableListExpansion
                "NUM_LIST_2" to "3", // ConfigTest.envVariableListExpansion
            )
        )
    }
}
