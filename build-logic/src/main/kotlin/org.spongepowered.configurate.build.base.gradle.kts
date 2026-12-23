import org.spongepowered.configurate.build.ConfigurateExtension

plugins {
    eclipse
    id("com.diffplug.spotless")
}

val projectName = "configurate"
val gradleProjectName = name

extensions.create<ConfigurateExtension>(projectName, dependencies, the<VersionCatalogsExtension>().named("libs"))

spotless {
    format("configs") {
        target("**/*.yaml", "**/*.yml", "**/*.xml", "**/*.json")

        val excludedTargets = mutableListOf(".idea/**", "vendor/**", "build-logic/**", "build/**", ".gradle/**")
        subprojects.forEach { excludedTargets.add(it.projectDir.relativeTo(projectDir).invariantSeparatorsPath + "/**") }
        targetExclude(*excludedTargets.toTypedArray())

        endWithNewline()
        trimTrailingWhitespace()
    }
}

eclipse {
    project {
        if (!gradleProjectName.startsWith(projectName)) {
            name = "$projectName-$gradleProjectName"
        }
    }
}
