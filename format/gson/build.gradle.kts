plugins {
    id("configurate.java-conventions")
    id("configurate.publishing-conventions")
}

description = "JSON loader for Configurate, implemented using Gson"

dependencies {
    api(projects.core)
    implementation(libs.gson)
    testImplementation(libs.guava)
}
