plugins {
    id("java-base")
    id("configurate.base-conventions")
}

val vendorTest = tasks.register("test") {
    val vendor = gradle.includedBuild("vendor")
    dependsOn(vendor.task(":typesafe-config:test"))
}
tasks.check {
    dependsOn(vendorTest)
}
