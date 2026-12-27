plugins {
    id("com.diffplug.spotless")
}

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
