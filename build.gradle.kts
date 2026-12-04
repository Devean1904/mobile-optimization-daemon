import io.gitlab.arturbosch.detekt.extensions.DetektExtension

// Plugin versions are declared here and applied per module (ADR-005 platform baseline).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

// Static analysis runs in every module; CI invokes ktlintCheck + detekt (docs/07 Phase 1).
// IDs are captured here because catalog accessors are not resolvable inside subprojects {}.
val ktlintPluginId = libs.plugins.ktlint.get().pluginId
val detektPluginId = libs.plugins.detekt.get().pluginId
subprojects {
    apply(plugin = ktlintPluginId)
    apply(plugin = detektPluginId)
    extensions.configure<DetektExtension> {
        config.setFrom(files("$rootDir/config/detekt.yml"))
        buildUponDefaultConfig = true
    }
}
