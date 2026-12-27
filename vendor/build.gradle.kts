plugins {
    alias(libs.plugins.gitpatcher)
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

val disableAutoPatchApply = providers.gradleProperty("vendor.disableAutoPatchApply")
    .map { it.toBoolean() }.orElse(false).get()
if (disableAutoPatchApply) {
    logger.lifecycle("Compilation tasks will not trigger patch apply; vendor.disableAutoPatchApply=true")
}

subprojects {
    apply(plugin = "java-library")

    group = "configurate.thirdparty"
    version = "version-from-submodule"

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release = 21
        options.isWarnings = false
        options.compilerArgs.addAll(listOf("-Xlint:none", "-nowarn", "-XDsuppressNotes"))
    }

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }

    if (!disableAutoPatchApply) {
        val repoName = name.split('-').joinToString("") { it.replaceFirstChar(Char::uppercase) }
        val applyPatches = rootProject.tasks.named("apply${repoName}Patches")
        tasks.withType<AbstractCompile>().configureEach { dependsOn(applyPatches) }
        tasks.withType<ProcessResources>().configureEach { dependsOn(applyPatches) }
    }
}

val scalaLibrary = libs.vendor.scala
val junitLibrary = libs.vendor.junit
val liftJsonLibrary = libs.vendor.lift.json

project(":snakeyaml") {
    // Set up multi-release jar
    val sourceSets = the<SourceSetContainer>()
    val main = sourceSets.named("main")
    sourceSets.named("test") {
        java.setSrcDirs(emptyList<File>())
        resources.setSrcDirs(emptyList<File>())
    }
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

    tasks.withType<ScalaCompile>().configureEach {
        options.encoding = "UTF-8"
        scalaCompileOptions.additionalParameters.addAll(listOf("-target:jvm-1.8", "-nowarn"))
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
