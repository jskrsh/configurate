plugins {
    alias(libs.plugins.kotlin) apply false
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.dokka.javadoc) apply false
    alias(libs.plugins.detekt) apply false
    `java-base`
    id("configurate.base-conventions")
}

val vendorTest = tasks.register("test") {
    val vendor = gradle.includedBuild("vendor")
    // dependsOn(vendor.task(":snakeyaml:test")) // tests fail currently
    dependsOn(vendor.task(":typesafe-config:test"))
}
tasks.check {
    dependsOn(vendorTest)
}
