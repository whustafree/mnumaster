# Compila el núcleo Rust para Android y genera los enlaces Kotlin (UniFFI).
# Requisitos: rustup targets aarch64-linux-android y x86_64-linux-android, cargo-ndk, Android NDK.
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$core = Join-Path $root "core"
$jniLibs = Join-Path $root "app\src\main\jniLibs"
$kotlinOut = Join-Path $root "app\src\main\java"

function Invoke-Checked([scriptblock]$cmd) {
    & $cmd
    if ($LASTEXITCODE -ne 0) { throw "Falló: $cmd" }
}

Push-Location $core
try {
    Invoke-Checked { cargo test }
    Invoke-Checked { cargo clippy --all-targets -- -D warnings }

    Invoke-Checked { cargo build --lib }
    $hostLib = Join-Path $core "target\debug\mnumaster_core.dll"
    Invoke-Checked { cargo run --bin uniffi-bindgen -- generate --library $hostLib --language kotlin --out-dir $kotlinOut }

    Invoke-Checked { cargo ndk -t arm64-v8a -t x86_64 -o $jniLibs build --release }
} finally {
    Pop-Location
}
Write-Host "Núcleo listo en $jniLibs y enlaces Kotlin en $kotlinOut"
