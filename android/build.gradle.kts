plugins {
    id("com.android.application")
    kotlin("android")
}

configurations {
    create("natives")
}

android {
    namespace = "com.xagen.diablo"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.xagen.diablo"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "0.1.1"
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

    add("natives", "com.badlogicgames.gdx:gdx-platform:1.13.1:natives-armeabi-v7a")
    add("natives", "com.badlogicgames.gdx:gdx-platform:1.13.1:natives-arm64-v8a")
}

tasks.register<Copy>("copyAndroidNatives") {
    from(configurations.getByName("natives").map { zipTree(it) })
    into(layout.buildDirectory.dir("generated/jniLibs"))
    include("**/*.so")
}

android.sourceSets.getByName("main").jniLibs.srcDir(layout.buildDirectory.dir("generated/jniLibs"))

tasks.configureEach {
    if (name.startsWith("merge") && name.endsWith("JniLibFolders")) {
        dependsOn("copyAndroidNatives")
    }
}
