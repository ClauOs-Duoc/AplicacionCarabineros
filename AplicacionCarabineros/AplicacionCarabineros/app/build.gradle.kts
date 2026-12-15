import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp) // genera el código de Room al compilar
}

// ---- FIRMA DEL APK (modo release) ----
// Las contraseñas de la llave NO se escriben aquí: se leen de keystore.properties
// (archivo en la raíz del proyecto que NO se sube a GitHub, igual que el .jks).
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

// ---- URL DE LA API (Spring Boot) ----
// Se define en gradle.properties (API_URL). Así se cambia sin tocar el código Kotlin.
val apiUrl: String = providers.gradleProperty("API_URL").getOrElse("http://10.0.2.2:8080/")

android {
    namespace = "com.example.aplicacioncarabineros"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.aplicacioncarabineros"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Genera BuildConfig.API_URL, que usa ApiClient
        buildConfigField("String", "API_URL", "\"$apiUrl\"")
    }

    signingConfigs {
        // Solo se configura si existe keystore.properties (así el proyecto compila igual sin la llave)
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        // Cobertura de pruebas unitarias (JaCoCo, incluido en Android Gradle Plugin).
        // Reporte: .\gradlew createDebugUnitTestCoverageReport
        //   -> app/build/reports/coverage/test/debug/index.html
        debug {
            enableUnitTestCoverage = true
        }
        release {
            // APK firmado con nuestra llave (.jks)
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = false
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true // necesario para BuildConfig.API_URL
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // Íconos adicionales de Material (Groups, Quiz, Description, UploadFile, etc.)
    implementation(libs.androidx.compose.material.icons.extended)

    // Room: base de datos SQLite local (reemplaza a BaseDatosSimulada)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)   // corrutinas y Flow
    ksp(libs.androidx.room.compiler)         // genera el código de los DAO
    // Retrofit: conexión con la API de Spring Boot (misma versión del ejemplo del profesor)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}