pluginManagement {
    // Resolve the exact implementation each official marker already delegates to.
    // Avoid a separate plugin-marker lookup during clean CI bootstraps.
    resolutionStrategy {
        eachPlugin {
            val module = when (requested.id.id) {
                "org.jetbrains.kotlin.plugin.compose" -> "compose-compiler-gradle-plugin"
                "org.jetbrains.kotlin.plugin.serialization" -> "kotlin-serialization"
                else -> null
            }
            if (module != null) {
                useModule("org.jetbrains.kotlin:$module:${requireNotNull(requested.version)}")
            }
        }
    }
    repositories {
        google {
            content {
                // Kotlin publishes its plugin markers to Maven Central and the Gradle Plugin Portal, not Google Maven.
                excludeGroupByRegex("org[.]jetbrains[.]kotlin([.].*)?")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        google()
    }
}

rootProject.name = "IraniyaraghMobile"

include(":app")
include(":benchmark")
include(":core:common")
include(":core:model")
include(":core:network")
include(":core:database")
include(":core:datastore")
include(":core:security")
include(":core:designsystem")
include(":core:ui")
include(":core:testing")
include(":feature:home")
include(":feature:shop")
include(":feature:catalog")
include(":feature:search")
include(":feature:product")
include(":feature:auth")
include(":feature:profile")
include(":feature:wishlist")
include(":feature:cart")
include(":feature:checkout")
include(":feature:orders")
include(":feature:account")
include(":feature:content")
include(":feature:doors")
