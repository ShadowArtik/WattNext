import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    // expect/actual для класів (DatabaseDriverFactory) у Kotlin поки має статус Beta; прапорець прибирає попередження
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    jvm()
    android {
        namespace = "com.example.wattnext.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)

            // Драйвер SQLite для Android (працює через вбудований у систему SQLite)
            implementation(libs.sqldelight.androidDriver)

            // WorkManager: фонове завдання, яке періодично оновлює графік і перепланує нагадування
            implementation(libs.androidx.work.runtime)
        }
        jvmMain.dependencies {
            // Драйвер SQLite для ПК (JDBC; база зберігається у звичайному файлі)
            implementation(libs.sqldelight.sqliteDriver)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            // Мережа: HTTP-клієнт Ktor (рушій CIO працює і на Android, і на ПК)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.cio)
            // Автоматичне перетворення JSON у Kotlin-класи
            implementation(libs.ktor.client.contentNegotiation)
            implementation(libs.ktor.serialization.kotlinxJson)
            implementation(libs.kotlinx.serializationJson)

            // Дата й час із часовими поясами (потрібен київський час)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            // MockEngine: «несправжній сервер» для тестів — відповідає те, що задамо, без мережі
            implementation(libs.ktor.client.mock)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

// Локальна база даних: SQLDelight згенерує клас WattNextDatabase з файлів .sq
sqldelight {
    databases {
        create("WattNextDatabase") {
            packageName.set("com.example.wattnext.db")
        }
    }
}