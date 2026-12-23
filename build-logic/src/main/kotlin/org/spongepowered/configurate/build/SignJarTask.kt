package org.spongepowered.configurate.build

import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.CertificateFactory
import java.util.zip.ZipFile
import jdk.security.jarsigner.JarSigner
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.jvm.tasks.Jar

/**
 * A task that uses the JDK jar signing API to sign a jar
 */
@CacheableTask
abstract class SignJarTask : Jar() {

    @get:Input
    abstract val alias: Property<String>

    @get:Input
    abstract val storePassword: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.ABSOLUTE)
    abstract val keyStore: RegularFileProperty

    override fun copy() {
        super.copy()
        if (didWork) {
            val password = storePassword.get().toCharArray()
            val store = KeyStore.getInstance(keyStore.get().asFile, password)
            val key = store.getKey(alias.get(), password) as PrivateKey
            val certificates = CertificateFactory.getInstance("X.509").generateCertPath(store.getCertificateChain(alias.get()).toList())
            val signer = JarSigner.Builder(key, certificates).build()

            val jar = archiveFile.get().asFile.toPath()
            val unsigned = Files.createTempFile(temporaryDir.toPath(), "unsigned", ".jar")
            Files.move(jar, unsigned, StandardCopyOption.REPLACE_EXISTING)
            ZipFile(unsigned.toFile()).use { zip ->
                FileOutputStream(jar.toFile()).use { output -> signer.sign(zip, output) }
            }
            Files.delete(unsigned)
        }
    }
}
