import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.util.Base64
import java.util.Locale
import org.gradle.jvm.tasks.Jar
import org.gradle.plugins.signing.Sign
import org.gradle.plugins.signing.signatory.pgp.PgpSignatoryProvider
import org.spongepowered.configurate.build.SignJarTask

plugins {
    id("org.spongepowered.configurate.build.base")
    id("net.kyori.indra.git")
    id("net.kyori.indra.publishing")
}

val archiveName = "configurate-${name.lowercase(Locale.ROOT)}"

val gitCommit = providers.exec {
    commandLine("git", "rev-parse", "HEAD")
    isIgnoreExitValue = true
}.standardOutput.asText.map { it.trim() }
val gitBranch = providers.exec {
    commandLine("git", "rev-parse", "--abbrev-ref", "HEAD")
    isIgnoreExitValue = true
}.standardOutput.asText.map { it.trim() }

tasks.withType<Jar>().configureEach {
    val commit = gitCommit
    val branch = gitBranch
    doFirst {
        val attributes = (this as Jar).manifest.attributes
        if (commit.get().isNotEmpty()) {
            attributes["Git-Commit"] = commit.get()
        }
        if (branch.get().isNotEmpty() && branch.get() != "HEAD") {
            attributes["Git-Branch"] = branch.get()
        }
    }
}

val keyStoreProperty = providers.gradleProperty("spongeKeyStore")
if (keyStoreProperty.isPresent) {
    plugins.withId("java-library") {
        // We have to replace the default artifact which is a bit ugly
        // https://github.com/gradle/gradle/pull/13650 should make it easier
        val relevantOutgoings = listOf(
            JavaPlugin.API_ELEMENTS_CONFIGURATION_NAME,
            JavaPlugin.RUNTIME_ELEMENTS_CONFIGURATION_NAME,
        )
        val keyStoreProp = keyStoreProperty.get()
        val fileTemp = File(keyStoreProp)
        val keyStoreFile = if (fileTemp.exists()) {
            fileTemp
        } else {
            // Write keystore to a temporary file
            val dest = layout.projectDirectory.file(".gradle/signing-key").asFile
            dest.parentFile.mkdirs()
            dest.createNewFile()
            try {
                Files.setPosixFilePermissions(dest.toPath(), setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE))
            } catch (ignored: IOException) {
                // oh well
            }

            dest.writeBytes(Base64.getDecoder().decode(keyStoreProp))
            // Delete the temporary file when the runtime exits
            dest.deleteOnExit()
            dest
        }

        val jarTask = tasks.named<Jar>("jar")
        jarTask.configure {
            archiveClassifier = "unsigned"
        }

        val sign = tasks.register<SignJarTask>("signJar") {
            dependsOn(jarTask)
            manifest = jarTask.get().manifest
            archiveClassifier = ""
            keyStore.set(keyStoreFile)
            alias = providers.gradleProperty("spongeKeyStoreAlias")
            storePassword = providers.gradleProperty("spongeKeyStorePassword")
            // allow subprojects to override the signed contents
            if (!pluginManager.hasPlugin("com.gradleup.shadow")) {
                from(zipTree(jarTask.flatMap { it.archiveFile }))
            }
        }

        relevantOutgoings.forEach { configurationName ->
            configurations.named(configurationName) {
                outgoing.artifact(sign)
            }
        }

        tasks.named("assemble") {
            dependsOn(sign)
        }

        afterEvaluate {
            // Remove the unsigned artifact from publications
            relevantOutgoings.forEach { configurationName ->
                configurations.named(configurationName) {
                    outgoing.artifacts.removeIf { it.classifier == "unsigned" }
                }
            }
        }
    }
}

indra {
    github("SpongePowered", "Configurate") {
        publishing(true) // GH Packages
        ci(true) // GH Actions
    }
    apache2License()

    val snapshotRepo = providers.gradleProperty("spongeSnapshotRepo")
    val releaseRepo = providers.gradleProperty("spongeReleaseRepo")
    if (snapshotRepo.isPresent && releaseRepo.isPresent) {
        publishSnapshotsTo("sponge", snapshotRepo.get())
        publishReleasesTo("sponge", releaseRepo.get())
    }

    configurePublications {
        artifactId = archiveName

        pom {
            inceptionYear = "2014"

            developers {
                developer {
                    name = "zml"
                    email = "zml@spongepowered.org"
                }
            }
        }

        // Don't publish version ranges
        versionMapping {
            usage(Usage.JAVA_API) { fromResolutionResult() }
            usage(Usage.JAVA_RUNTIME) { fromResolutionResult() }
        }
    }
}

// Signing, using specified private key file
signing {
    val spongeSigningKey = providers.gradleProperty("spongeSigningKey")
    val spongeSigningPassword = providers.gradleProperty("spongeSigningPassword")
    if (spongeSigningKey.isPresent && spongeSigningPassword.isPresent) {
        val keyFile = file(spongeSigningKey.get())
        if (keyFile.exists()) {
            useInMemoryPgpKeys(keyFile.readText(Charsets.UTF_8), spongeSigningPassword.get())
        } else {
            useInMemoryPgpKeys(spongeSigningKey.get(), spongeSigningPassword.get())
        }
    } else {
        signatories = PgpSignatoryProvider() // don't use gpg agent
    }
}

val skipSigning = providers.gradleProperty("skipSigning")
tasks.withType<Sign>().configureEach {
    onlyIf { !skipSigning.isPresent }
}
