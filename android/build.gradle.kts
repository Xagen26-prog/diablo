plugins { id("com.android.application"); kotlin("android") }
configurations { create("nativesArm32"); create("nativesArm64") }
android {
    namespace = "com.xagen.ashenrealms"; compileSdk = 35
    defaultConfig { applicationId = "com.xagen.ashenrealms"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "0.2.0" }
    sourceSets.getByName("main").jniLibs.srcDir("src/main/jniLibs")
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx-backend-android:1.13.1")
    add("nativesArm32", "com.badlogicgames.gdx:gdx-platform:1.13.1:natives-armeabi-v7a")
    add("nativesArm64", "com.badlogicgames.gdx:gdx-platform:1.13.1:natives-arm64-v8a")
}
tasks.register("copyAndroidNatives") {
    val out = layout.buildDirectory.dir("generated/jniLibs")
    doLast {
        listOf("armeabi-v7a" to "nativesArm32", "arm64-v8a" to "nativesArm64").forEach { (abi, cfg) ->
            val dir = out.get().dir(abi).asFile; dir.mkdirs()
            configurations.getByName(cfg).files.forEach { archive ->
                copy { from(zipTree(archive)); into(dir); include("**/*.so"); eachFile { path = name }; includeEmptyDirs = false }
            }
        }
    }
}
android.sourceSets.getByName("main").jniLibs.srcDir(layout.buildDirectory.dir("generated/jniLibs"))
tasks.configureEach {
    if (name.startsWith("merge") && name.endsWith("JniLibFolders")) dependsOn("copyAndroidNatives")
    if (name.contains("Assets", ignoreCase = true)) dependsOn(rootProject.tasks.named("generateRussianBitmapFont"))
}
