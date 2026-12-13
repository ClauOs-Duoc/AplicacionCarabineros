# Guía: generar el APK firmado (modo release)

## 1. Crear la llave (.jks) — una sola vez
Android Studio → **Build → Generate Signed App Bundle or APK… → APK → Next → Create new…**

| Campo | Valor |
|---|---|
| Key store path | `<proyecto>/apk/carabineros-release.jks` |
| Password | clave del almacén |
| Alias | `carabineros` |
| Key password | clave de la llave |
| Validity | 25 años |
| Certificate | nombre, unidad (Escuela de Carabineros), país `CL` |

## 2. Configuración (`keystore.properties`, en la raíz del proyecto)
```
storeFile=apk/carabineros-release.jks
storePassword=****
keyAlias=carabineros
keyPassword=****
```
`app/build.gradle.kts` lee ese archivo:
```kotlin
val keystorePropertiesFile = rootProject.file("keystore.properties")
signingConfigs { create("release") { storeFile = rootProject.file(keystoreProperties["storeFile"] as String) ... } }
buildTypes { release { signingConfig = signingConfigs.getByName("release") } }
```

## 3. Generar
```
.\gradlew assembleRelease
```
Resultado: `app/build/outputs/apk/release/app-release.apk` → copiar a `apk/app-release.apk`.

## 4. Verificar la firma
```
apksigner verify --verbose --print-certs apk/app-release.apk
```
Debe decir `Verified using v2 scheme (APK Signature Scheme v2): true` y mostrar el certificado.
(`apksigner` está en `Android/Sdk/build-tools/<versión>/`.)

## 5. Por qué importa
Android solo instala apps firmadas. La firma identifica al autor y garantiza que el APK no fue modificado;
las actualizaciones deben firmarse con la misma llave.
