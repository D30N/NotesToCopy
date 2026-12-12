pluginManagement {
    repositories {
        // Optional vendored repo used on the build VM; ignored elsewhere.
        val localRepo = file("/home/hatch/workspace/android-toolchain/local-repo")
        if (localRepo.exists()) maven { url = uri(localRepo) }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        val localRepo = file("/home/hatch/workspace/android-toolchain/local-repo")
        if (localRepo.exists()) maven { url = uri(localRepo) }
        google()
        mavenCentral()
    }
}
rootProject.name = "NotesToCopy"
include(":app")
