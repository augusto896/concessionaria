pluginManagement {
<<<<<<< HEAD
=======
    // Repositórios usados para localizar plugins do Gradle e do Android.
>>>>>>> 2b50568 (anotações)
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
<<<<<<< HEAD
=======
    // Configura fontes centralizadas das dependências dos módulos.
>>>>>>> 2b50568 (anotações)
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "concessionaria"
include(":app")
