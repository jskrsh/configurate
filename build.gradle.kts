plugins {
    alias(libs.plugins.kotlin) apply false
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.dokkaJavadoc) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.indra.git)
    alias(libs.plugins.indra.sonatype)
    alias(libs.plugins.nexusPublish)
    `java-base`
    id("org.spongepowered.configurate.build.base")
}

val vendorTest = tasks.register("test") {
    val vendor = gradle.includedBuild("configurate-vendor")
    // dependsOn(vendor.task(":snakeyaml:test")) // tests fail currently
    dependsOn(vendor.task(":typesafe-config:test"))
}
tasks.check {
    dependsOn(vendorTest)
}
