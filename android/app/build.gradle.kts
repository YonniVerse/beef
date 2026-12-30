import groovy.json.JsonSlurper
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

val localProperties = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.orNull
        ?.let { load(it.reader()) }
}

/** Réglage donné par -P, sinon par `local.properties`, qui n'est pas versionné. */
fun buildSetting(name: String): String? = providers.gradleProperty(name).orNull ?: localProperties.getProperty(name)

val apiUrl = buildSetting("beef.apiUrl")

/** Valeurs de `google-services.json`, gardé hors du dépôt. Sans `beef.firebaseConfig`, elles sont vides. */
fun readFirebaseConfig(applicationId: String): Map<String, String> {
    val path = buildSetting("beef.firebaseConfig") ?: return emptyMap()
    val json = providers.fileContents(layout.projectDirectory.file(path)).asText.orNull
    val config = JsonSlurper().parseText(checkNotNull(json) { "beef.firebaseConfig ne mène à aucun fichier." })
    val project = (config as Map<*, *>)["project_info"] as Map<*, *>
    val client = (config["client"] as List<*>).map { it as Map<*, *> }.single {
        val info = it["client_info"] as Map<*, *>
        (info["android_client_info"] as Map<*, *>)["package_name"] == applicationId
    }
    return mapOf(
        "APP_ID" to (client["client_info"] as Map<*, *>)["mobilesdk_app_id"].toString(),
        "API_KEY" to ((client["api_key"] as List<*>).first() as Map<*, *>)["current_key"].toString(),
        "PROJECT_ID" to project["project_id"].toString(),
        "SENDER_ID" to project["project_number"].toString()
    )
}

android {
    namespace = "mg.beef.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "mg.beef.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 11
        versionName = "1.6.0"
        // Identifiant public du client Web. Absent, comme en CI, l'app se compile et la connexion le dit.
        buildConfigField("String", "GOOGLE_CLIENT_ID", "\"${buildSetting("beef.googleClientId").orEmpty()}\"")
        val firebase = readFirebaseConfig("mg.beef.app")
        listOf("APP_ID", "API_KEY", "PROJECT_ID", "SENDER_ID").forEach { name ->
            buildConfigField("String", "FIREBASE_$name", "\"${firebase[name].orEmpty()}\"")
        }
    }

    // La clé reste hors du dépôt. Sans elle, l'APK de version se construit, non signé.
    val keystorePath = providers.environmentVariable("BEEF_KEYSTORE_PATH").orNull
    val releaseSigning = keystorePath?.let { path ->
        signingConfigs.create("release") {
            storeFile = file(path)
            storePassword = providers.environmentVariable("BEEF_KEYSTORE_PASSWORD").get()
            keyAlias = "beef"
            keyPassword = providers.environmentVariable("BEEF_KEYSTORE_PASSWORD").get()
        }
    }

    buildTypes {
        debug {
            // Le serveur du poste, vu à travers `adb reverse tcp:18000`.
            buildConfigField("String", "API_URL", "\"${apiUrl ?: "http://127.0.0.1:18000/api/v1/"}\"")
            // Pour mesurer la fluidité avec les faux services : -Pbeef.measure donne un build debug optimisé.
            val isMeasure = providers.gradleProperty("beef.measure").isPresent
            isDebuggable = !isMeasure
            isMinifyEnabled = isMeasure
            if (isMeasure) proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        release {
            signingConfig = releaseSigning
            buildConfigField("String", "API_URL", "\"${apiUrl.orEmpty()}\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Téléphones seulement : les variantes x86 de MapLibre ajouteraient 27 Mo.
            ndk { abiFilters += setOf("arm64-v8a", "armeabi-v7a") }
        }
    }

    // MapLibre lit les tuiles par morceaux : compressées, elles seraient décompressées en entier à chaque lecture.
    androidResources { noCompress += "pmtiles" }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Robolectric lit les ressources et les schémas de la base.
    // Seul le build debug les emporte, pour les tests de migration.
    sourceSets.named("debug") { assets.directories.add("$projectDir/schemas") }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { test ->
            // Les heures attendues sont celles de Diego, quel que soit le réglage de la machine.
            test.systemProperty("user.timezone", "Indian/Antananarivo")
            // Un seul processus sur un poste de 8 Go ; GitHub en demande plus.
            test.maxParallelForks = providers.gradleProperty("beef.testForks").map(String::toInt).getOrElse(1)
            // La CI tourne avec --quiet : sans cela, elle ne dit pas quel test échoue.
            test.testLogging.quiet {
                events("failed")
                exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            }
        }
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        // Les nouvelles versions de bibliothèques ne doivent pas faire échouer la CI.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
        // Beef vise les téléphones, pas les Chromebooks : x86_64 est exclu exprès de la version publiée.
        disable += "ChromeOsAbiSupport"
    }
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Refusé au moment de publier seulement : la CI et le build debug n'ont pas besoin de cette adresse.
val checkReleaseServer by tasks.registering {
    val releaseUrl = apiUrl.orEmpty()
    doLast {
        check(releaseUrl.startsWith("https://") && releaseUrl.endsWith("/")) {
            "beef.apiUrl doit être une adresse https:// terminée par / pour une version publiée."
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(checkReleaseServer) }

room { schemaDirectory("$projectDir/schemas") }

ktlint {
    version.set(libs.versions.ktlint)
    android.set(true)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom("$rootDir/config/detekt/detekt.yml")
}

// detekt 1.23 embarque son propre compilateur Kotlin : on l'empêche de prendre la version du projet.
configurations.matching { it.name == "detekt" }.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion("2.0.21")
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.maplibre.android)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime)
    implementation(libs.okhttp)
    implementation(libs.okhttp.coroutines)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    implementation(libs.androidx.exifinterface)
    implementation(libs.firebase.messaging)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.robolectric)
}
