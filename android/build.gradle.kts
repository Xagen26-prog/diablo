plugins {
    id("com.android.application")
    kotlin("android")
}

configurations {
    create("nativesArm32")
    create("nativesArm64")
}

android {
    namespace = "com.xagen.diablo"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.xagen.diablo"
        minSdk = 23
        targetSdk = 35
        versionCode = 3
        versionName = "0.1.2"
    }

    sourceSets {
        getByName("main") {
            jniLibs.srcDir("src/main/jniLibs")
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx-backend-android:1.13.1")

    add("nativesArm32", "com.badlogicgames.gdx:gdx-platform:1.13.1:natives-armeabi-v7a")
    add("nativesArm64", "com.badlogicgames.gdx:gdx-platform:1.13.1:natives-arm64-v8a")
}

tasks.register("copyAndroidNatives") {
    val outputDir = layout.buildDirectory.dir("generated/jniLibs")

    doLast {
        val arm32Dir = outputDir.get().dir("armeabi-v7a").asFile
        val arm64Dir = outputDir.get().dir("arm64-v8a").asFile
        arm32Dir.mkdirs()
        arm64Dir.mkdirs()

        configurations.getByName("nativesArm32").files.forEach { archive ->
            copy {
                from(zipTree(archive))
                into(arm32Dir)
                include("**/*.so")
                eachFile { path = name }
                includeEmptyDirs = false
            }
        }

        configurations.getByName("nativesArm64").files.forEach { archive ->
            copy {
                from(zipTree(archive))
                into(arm64Dir)
                include("**/*.so")
                eachFile { path = name }
                includeEmptyDirs = false
            }
        }
    }
}

android.sourceSets.getByName("main").jniLibs.srcDir(layout.buildDirectory.dir("generated/jniLibs"))

tasks.configureEach {
    if (name.startsWith("merge") && name.endsWith("JniLibFolders")) {
        dependsOn("copyAndroidNatives")
    }
}
