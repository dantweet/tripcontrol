import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { localProperties.load(it) }
}

val releaseKeystorePath: String? = localProperties.getProperty("KEYSTORE_PATH")
val hasReleaseSigning = !releaseKeystorePath.isNullOrBlank() && file(releaseKeystorePath).exists()

// AJUSTE (auditoria de segurança — assinatura de Release): sem isto, uma build
// "Release" sem KEYSTORE_PATH configurado era assinada silenciosamente com a
// keystore de Debug, sem nenhum erro. A checagem fica em whenReady (não na
// configuração do buildType) para nunca afetar `assembleDebug`/outras tasks
// que não gerem artefato de Release.
gradle.taskGraph.whenReady {
    if (!hasReleaseSigning && allTasks.any { it.name.contains("Release") }) {
        throw GradleException(
            "KEYSTORE_PATH não configurado (ou inválido) em local.properties — " +
                "uma build Release precisa da assinatura real, não cai mais para a keystore de Debug."
        )
    }
}

android {
    namespace = "com.dantweet.loungeflightcontrol"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dantweet.loungeflightcontrol"
        minSdk = 26
        targetSdk = 36
        versionCode = 196
        versionName = "4.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storePassword = localProperties.getProperty("KEYSTORE_PASSWORD") ?: ""
                keyAlias = localProperties.getProperty("KEY_ALIAS") ?: ""
                keyPassword = localProperties.getProperty("KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            // Robolectric needs real resources/assets on the classpath (e.g.
            // lounges_seed.json) to run DatabaseSeeder/BackupManager-level tests.
            isIncludeAndroidResources = true
        }
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // AJUSTE (Rodada 12, auditoria Q09): o idioma é escolhido dentro do app (PT/EN/ES), então o AAB
    // entrega todas as traduções — sem isso a Play Store instalaria só o idioma do aparelho.
    bundle {
        language {
            enableSplit = false
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    testImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-process:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.navigation:navigation-compose:2.8.4")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    implementation("com.google.dagger:hilt-android:2.52")
    ksp("com.google.dagger:hilt-compiler:2.52")

    // WorkManager: periodic background reconciliation of alarms, survives reboot/process death
    // without requiring the user to reopen the app (Hilt integration via hilt-work).
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.hilt:hilt-work:1.2.0")
    ksp("androidx.hilt:hilt-compiler:1.2.0")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("com.airbnb.android:lottie-compose:6.5.2")

    // Cloud backup: Google Sign-In (Credential Manager) + Drive REST (App Data Folder)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    // In-app updates: official Play Core Flexible Update flow
    implementation("com.google.android.play:app-update-ktx:2.1.0")

    // AJUSTE (Telefone do Guia de Viagem): formatação internacional legível
    // (Google libphonenumber — metadados reais por país, sem assumir padrão
    // brasileiro). Jar puro Java, não a variante -android maior.
    implementation("com.googlecode.libphonenumber:libphonenumber:8.13.50")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    // Robolectric: runs Room (and other Android APIs) for real inside JVM unit
    // tests, no emulator needed — used for updatePersonalizacoes/BackupManager
    // restore tests that need an actual SQLite-backed Room database.
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.test:core:1.6.1")
    // Needed to drive viewModelScope (Dispatchers.Main) synchronously in tests —
    // without it, a StateFlow built with viewModelScope.stateIn() never emits
    // under Robolectric and the test hangs forever.
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    // AJUSTE (Backup no Modo Viagem — debounce de 30s): WorkManagerTestInitHelper +
    // SynchronousExecutor, para verificar o agendamento/reagendamento (enqueueUniqueWork
    // com ExistingWorkPolicy.REPLACE) sem esperar 30s reais nem depender do
    // androidx.startup real do app — mesma versão runtime já usada (2.9.1).
    testImplementation("androidx.work:work-testing:2.9.1")
    // AJUSTE (Rodada 08): createComposeRule no Robolectric, para conferir o
    // verso do card do voo (assento | portão) sem emulador. Só nos testes.
    testImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}

// Artefatos centralizados: depois de cada build, uma cópia vai para
// <raiz>/build/{debug,release,aab}/ com a versão no nome
// (ex.: trip-control-v3.3.76-debug.apk). Cada pasta guarda só o build mais
// recente daquele tipo (Sync apaga o anterior). Os originais continuam em
// app/build/outputs/. A pasta build/ da raiz está no .gitignore.
val artifactBaseName = "trip-control-v${android.defaultConfig.versionName}"
val artifactsRoot = rootProject.layout.projectDirectory.dir("build")

fun registerArtifactCopy(name: String, from: String, include: String, into: String, suffix: String) =
    tasks.register<Sync>(name) {
        from(layout.buildDirectory.dir(from)) {
            this.include(include)
            rename { "$artifactBaseName-$suffix" }
        }
        into(artifactsRoot.dir(into))
    }

val copyDebugApk = registerArtifactCopy("copyDebugApkToRoot", "outputs/apk/debug", "*.apk", "debug", "debug.apk")
val copyReleaseApk = registerArtifactCopy("copyReleaseApkToRoot", "outputs/apk/release", "*.apk", "release", "release.apk")
val copyReleaseAab = registerArtifactCopy("copyReleaseAabToRoot", "outputs/bundle/release", "*.aab", "aab", "release.aab")

afterEvaluate {
    tasks.named("assembleDebug") { finalizedBy(copyDebugApk) }
    tasks.named("assembleRelease") { finalizedBy(copyReleaseApk) }
    tasks.named("bundleRelease") { finalizedBy(copyReleaseAab) }
}
