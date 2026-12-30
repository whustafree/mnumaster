# Quickstart: mnumaster

Cómo preparar el entorno, compilar y probar.

## Requisitos

- Windows 10/11 con PowerShell 7+
- Rust (via `rustup`) con los targets `aarch64-linux-android` y `x86_64-linux-android`
- `cargo-ndk` y Android NDK (r27 o superior)
- Android Studio con SDK de API 34 y API 37 y un emulador de cada uno
- JDK 17

## Instalación de herramientas

```powershell
rustup target add aarch64-linux-android x86_64-linux-android
cargo install cargo-ndk
```

## Probar el núcleo (sin emulador)

```powershell
cd core
cargo test
cargo clippy -- -D warnings
```

## Compilar el núcleo para Android

```powershell
.\scripts\build-core.ps1
```

Genera las bibliotecas `.so` en `app/src/main/jniLibs/` y los enlaces Kotlin de UniFFI.

## Ejecutar la app

```powershell
.\gradlew.bat :app:installDebug
```

Luego, en el emulador, configurar mnumaster como launcher predeterminado desde Ajustes > Apps > Apps predeterminadas > Aplicación de inicio.

## Pruebas de interfaz

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Ejecutar en el emulador de API 34 y en el de API 37.

## Verificación antes de integrar

- `cargo test` y `clippy` sin errores.
- Compose UI Test verde en API 34 y API 37.
- Revisar que no hay tráfico de red en la prueba de carpetas y temas (la constitución lo exige).
