package org.spongepowered.configurate.build

import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.ComponentMetadataContext
import org.gradle.api.artifacts.ComponentMetadataRule

/**
 * Fix metadata on Maven artifacts to properly handle rc/beta/alpha versions.
 *
 * These should not be detected as releases -- but are, sadly.
 */
@CacheableRule
abstract class CorrectlyClassifyMilestonesRule : ComponentMetadataRule {

    override fun execute(context: ComponentMetadataContext) {
        val details = context.details
        if (details.status == "release" && NOT_ACTUALLY_RELEASE_STATUS.containsMatchIn(details.id.version)) {
            details.status = "milestone"
        }
    }

    private companion object {
        val NOT_ACTUALLY_RELEASE_STATUS = Regex("rc|beta|alpha|(-M\\d+$)")
    }
}
