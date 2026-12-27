plugins {
    id("configurate.java-conventions")
}

description = "A simple configuration library for Java applications"

dependencies {
    api(libs.geantyref)
    api(libs.option)
    compileOnly(libs.auto.value.annotations)
    annotationProcessor(libs.auto.value)
    testImplementation(libs.jspecify)
    compileOnlyApi(libs.jspecify)
    testImplementation(libs.guava)
}
