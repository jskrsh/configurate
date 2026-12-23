package org.spongepowered.configurate.build

import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.dsl.DependencyHandler
import org.gradle.api.plugins.JavaPlugin

abstract class ConfigurateExtension(
    private val dependencies: DependencyHandler,
    private val libs: VersionCatalog,
) {

    fun useAutoValue() {
        dependencies.add(JavaPlugin.COMPILE_ONLY_CONFIGURATION_NAME, libs.findLibrary("autoValue-annotations").get())
        dependencies.add(JavaPlugin.ANNOTATION_PROCESSOR_CONFIGURATION_NAME, libs.findLibrary("autoValue").get())
    }
}
