pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "FinanzasPersonales"

// Aplicación (ensambla todo: navegación, WorkManager, notificaciones)
include(":app")

// Núcleo compartido
include(":core:domain")   // Modelos, casos de uso y contrato del repositorio (Kotlin puro)
include(":core:data")     // Room, repositorio, backup e inyección de dependencias de datos
include(":core:ui")       // Tema y componentes Compose compartidos

// Features (una por pantalla/sección)
include(":feature:home")
include(":feature:cards")
include(":feature:accounts")
include(":feature:transactions")
include(":feature:reports")
include(":feature:settings")
