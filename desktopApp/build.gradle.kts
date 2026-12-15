import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)

    // «Тихий» журнал для SLF4J: Ktor-клієнт пише через нього, а без провайдера друкує попередження
    implementation(libs.slf4j.nop)
}

// Java 24+ попереджає, коли бібліотека завантажує нативний код (Skiko — графічний рушій Compose — так завантажує свою .dll).
// Явно дозволяємо це для всіх запусків застосунку через Gradle (run, hot reload)
tasks.withType<JavaExec>().configureEach {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

compose.desktop {
    application {
        mainClass = "com.example.wattnext.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.example.wattnext"
            packageVersion = "1.0.0"
        }
    }
}