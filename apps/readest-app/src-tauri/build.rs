use std::{
    env, fs,
    path::{Path, PathBuf},
    process::Command,
};

fn main() {
    println!("cargo:rerun-if-changed=../extensions/windows-thumbnail/src");
    let target_os = env::var("CARGO_CFG_TARGET_OS").unwrap_or_default();
    if target_os == "windows" {
        build_windows_thumbnail();
        if env::var("CARGO_CFG_TARGET_ARCH").as_deref() == Ok("x86_64") {
            prepare_piper_espeak_data();
        }
    }
    if target_os == "android" {
        // The APK ships the library stripped (see gen/android/app/build.gradle.kts),
        // so Sentry symbolicates Rust panics from the debug files CI uploads. It
        // matches them to the crashing library by build id, and the NDK linker
        // emits none by default.
        println!("cargo:rustc-link-arg=-Wl,--build-id=sha1");
    }

    propagate_sentry_dsn();
    propagate_app_version();

    // Declare the app's own (non-plugin) commands in the ACL app manifest.
    // Since tauri 2.11, IPC from remote origins is always subject to ACL
    // resolution (upstream #15266); without a manifest the app commands have
    // no ACL entries at all and remote pages get "not allowed. Plugin not
    // found". The webdriver test harness serves the vitest tester page from
    // its own port, which is a remote origin, so it needs these permissions
    // granted via capabilities (see capabilities/webdriver-remote.json).
    // With a manifest defined, LOCAL windows also resolve app commands
    // through the ACL, so a local capability must grant them too.
    // Keep this list in sync with the generate_handler! list in lib.rs.
    tauri_build::try_build(tauri_build::Attributes::new().app_manifest(
        tauri_build::AppManifest::new().commands(&[
            "start_server",
            "download_file",
            "upload_file",
            "get_environment_variable",
            "get_executable_dir",
            "reveal_item_in_dir",
            "set_webview_info",
            "get_webview_version",
            "is_updater_disabled",
            "allow_paths_in_scopes",
            "optimize_cover_thumbnails",
            "get_explorer_thumbnails_enabled",
            "set_explorer_thumbnails_enabled",
            "read_dir",
            "write_backup_zip",
            "tts_write_pack",
            "piper_is_available",
            "piper_list_installed_voices",
            "piper_download_voice",
            "piper_synthesize",
            "extract_backup_zip",
            "parse_epub_metadata",
            "extract_epub_cover_full",
            "parse_epub_full",
            "get_comic_page_sizes",
            "parse_mobi_metadata",
            "extract_mobi_cover_full",
            "parse_pdf_metadata",
            "render_pdf_cover",
            "auth_with_safari",
            "start_apple_sign_in",
            "set_traffic_lights",
            "set_window_title",
            "show_lookup_popover",
            "update_book_presence",
            "clear_book_presence",
            "clip_url",
            "open_web_browser",
            "fetch_web_browser_resource",
            "get_media_proxy_base",
            "get_media_file_url",
            "set_web_browser_status",
            "extract_web_browser_archive",
            "spawn_fresh_browser",
            "verify_update_signature",
            "install_nightly_update",
            "localsend_start",
            "localsend_stop",
            "localsend_get_status",
            "localsend_list_devices",
            "localsend_announce",
            "localsend_set_discoverable",
            "localsend_is_alive",
            "localsend_respond",
            "localsend_cancel_receive",
            "localsend_send_files",
            "localsend_cancel_send",
        ]),
    ))
    .expect("failed to run tauri-build");
}

fn prepare_piper_espeak_data() {
    let out_dir = PathBuf::from(env::var("OUT_DIR").expect("OUT_DIR is not set"));
    let profile = env::var("PROFILE").expect("PROFILE is not set");
    let target = env::var("TARGET").expect("TARGET is not set");
    let build_dir = out_dir
        .ancestors()
        .find(|path| {
            path.file_name().and_then(|name| name.to_str()) == Some("build")
                && path
                    .parent()
                    .and_then(Path::file_name)
                    .and_then(|name| name.to_str())
                    == Some(profile.as_str())
        })
        .expect("could not locate the Cargo build directory");

    let profile_dir = build_dir
        .parent()
        .expect("Cargo build directory has no profile directory");
    let target_or_root_dir = profile_dir
        .parent()
        .expect("Cargo profile directory has no target directory");
    let target_root = if target_or_root_dir
        .file_name()
        .and_then(|name| name.to_str())
        == Some(target.as_str())
    {
        target_or_root_dir
            .parent()
            .expect("target directory has no Cargo root")
    } else {
        target_or_root_dir
    };
    let build_dirs = [
        build_dir.to_path_buf(),
        target_root.join(&target).join(&profile).join("build"),
        target_root.join(&profile).join("build"),
    ];
    let mut espeak_build_dirs = Vec::new();
    for root in &build_dirs {
        find_espeak_cmake_build_dirs(root, 0, &mut espeak_build_dirs)
            .expect("could not inspect Cargo build outputs for eSpeak-NG");
    }
    let cmake_profile = env::var("ESPEAK_LIB_PROFILE").unwrap_or_else(|_| "Release".to_string());
    let data_files = [
        "phondata",
        "phontab",
        "phonindex",
        "intonations",
        "en_dict",
        "ar_dict",
        "fr_dict",
    ];
    let data_dir = espeak_build_dirs
        .iter()
        .map(|path| path.join("espeak-ng-data"))
        .find(|path| has_nonempty_files(path, &data_files))
        .or_else(|| {
            let build_dir = espeak_build_dirs.first().unwrap_or_else(|| {
                panic!(
                    "eSpeak-NG CMake output was not found in Cargo build directories: {}",
                    build_dirs
                        .iter()
                        .map(|path| path.display().to_string())
                        .collect::<Vec<_>>()
                        .join(", ")
                )
            });
            let cmake = env::var_os("CMAKE").unwrap_or_else(|| "cmake".into());
            let status = Command::new(cmake)
                .arg("--build")
                .arg(build_dir)
                .arg("--target")
                .arg("data")
                .arg("--config")
                .arg(&cmake_profile)
                .status()
                .expect("could not run CMake to compile eSpeak-NG phoneme data");
            if !status.success() {
                panic!("CMake failed to compile eSpeak-NG phoneme data: {status}");
            }
            let path = build_dir.join("espeak-ng-data");
            has_nonempty_files(&path, &data_files).then_some(path)
        })
        .unwrap_or_else(|| {
            panic!(
                "CMake completed without the required eSpeak-NG phoneme files; enable espeak-rs-sys/compile-espeak-intonations"
            )
        });

    let destination = PathBuf::from(env::var("CARGO_MANIFEST_DIR").expect("CARGO_MANIFEST_DIR"))
        .join("resources")
        .join("espeak-ng-data");
    copy_directory(&data_dir, &destination).expect("could not stage Piper eSpeak-NG data");
    println!("cargo:rerun-if-changed={}", data_dir.display());
}

fn has_nonempty_files(directory: &Path, files: &[&str]) -> bool {
    files.iter().all(|file| {
        fs::metadata(directory.join(file))
            .map(|metadata| metadata.is_file() && metadata.len() > 0)
            .unwrap_or(false)
    })
}

fn find_espeak_cmake_build_dirs(
    directory: &Path,
    depth: usize,
    results: &mut Vec<PathBuf>,
) -> std::io::Result<()> {
    if depth > 5 || !directory.is_dir() {
        return Ok(());
    }

    for entry in fs::read_dir(directory)? {
        let entry = entry?;
        let path = entry.path();
        if entry.file_type()?.is_dir() {
            find_espeak_cmake_build_dirs(&path, depth + 1, results)?;
            continue;
        }
        if entry.file_name() != "CMakeCache.txt" {
            continue;
        }

        let cache = fs::read_to_string(&path)?;
        if cache.lines().any(|line| {
            line.starts_with("CMAKE_HOME_DIRECTORY:INTERNAL=")
                && line.to_ascii_lowercase().contains("espeak-ng")
        }) {
            if let Some(build_dir) = path.parent() {
                if !results.iter().any(|existing| existing == build_dir) {
                    results.push(build_dir.to_path_buf());
                }
            }
        }
    }
    Ok(())
}

fn copy_directory(source: &Path, destination: &Path) -> std::io::Result<()> {
    fs::create_dir_all(destination)?;
    for entry in fs::read_dir(source)? {
        let entry = entry?;
        let source_path = entry.path();
        let destination_path = destination.join(entry.file_name());
        if entry.file_type()?.is_dir() {
            copy_directory(&source_path, &destination_path)?;
        } else {
            fs::copy(source_path, destination_path)?;
        }
    }
    Ok(())
}

/// Bake the app version from `package.json` into the crate as `READEST_APP_VERSION`
/// (read back via `option_env!`). Sentry keys its release/environment off this
/// rather than `CARGO_PKG_VERSION`, because the crate version in `Cargo.toml` is
/// not kept in sync with the app version (and only `package.json` carries the
/// nightly `-YYYYMMDDHH` stamp). Absent/unparseable => unset, so the Rust code
/// falls back to the crate version.
fn propagate_app_version() {
    let package_json = PathBuf::from(env::var("CARGO_MANIFEST_DIR").unwrap())
        .join("..")
        .join("package.json");
    println!("cargo:rerun-if-changed={}", package_json.display());

    if let Some(version) = read_json_string_field(&package_json, "version") {
        println!("cargo:rustc-env=READEST_APP_VERSION={version}");
    }
}

/// Read a top-level `"key": "value"` string from a JSON file without pulling in a
/// JSON parser. Returns the first match; `None` if the file/key is absent or the
/// value is empty. `package.json`'s own `"version"` is the first `"version"` key.
fn read_json_string_field(path: &Path, key: &str) -> Option<String> {
    let contents = fs::read_to_string(path).ok()?;
    let needle = format!("\"{key}\"");
    for line in contents.lines() {
        let Some(rest) = line.trim_start().strip_prefix(&needle) else {
            continue;
        };
        let value = rest
            .trim_start()
            .strip_prefix(':')?
            .trim()
            .trim_end_matches(',')
            .trim()
            .trim_matches('"');
        if !value.is_empty() {
            return Some(value.to_string());
        }
    }
    None
}

/// Bake the Sentry DSN into the crate at build time via `cargo:rustc-env`, so
/// `option_env!("SENTRY_DSN")` (and, on iOS, the `readest_sentry_dsn` FFI) sees
/// it. Precedence: an existing `SENTRY_DSN` in the environment (CI secret / shell
/// export) wins; otherwise fall back to the gitignored `.env.local`, then `.env`,
/// at the app root. Absent everywhere => unset, so reporting stays disabled for
/// local and fork builds. `rerun-if-*` makes cargo recompile when the value or
/// the dotenv files change (avoiding a stale baked-in value).
///
/// Debug builds never bake a DSN, whatever the environment or the dotenv files
/// say. `tauri dev` and `tauri ios dev` serve the app from the dev server, which
/// puts the page on a different origin than Tauri's IPC custom protocol, so every
/// report the injected `@sentry/browser` sends over that bridge fails -- and each
/// failure logs an error that Sentry turns into another report, which spins until
/// the WebView is too busy to render. The DSN is cleared rather than merely left
/// unset because `option_env!` would otherwise still see a `SENTRY_DSN` exported
/// in the developer's shell.
fn propagate_sentry_dsn() {
    println!("cargo:rerun-if-env-changed=SENTRY_DSN");
    let app_dir = PathBuf::from(env::var("CARGO_MANIFEST_DIR").unwrap()).join("..");
    let env_local = app_dir.join(".env.local");
    let env_file = app_dir.join(".env");
    println!("cargo:rerun-if-changed={}", env_local.display());
    println!("cargo:rerun-if-changed={}", env_file.display());

    if env::var("PROFILE").as_deref() != Ok("release") {
        println!("cargo:rustc-env=SENTRY_DSN=");
        return;
    }

    let dsn = env::var("SENTRY_DSN")
        .ok()
        .filter(|v| !v.is_empty())
        .or_else(|| read_env_value(&env_local, "SENTRY_DSN"))
        .or_else(|| read_env_value(&env_file, "SENTRY_DSN"));

    if let Some(dsn) = dsn {
        println!("cargo:rustc-env=SENTRY_DSN={dsn}");
    }
}

/// Read a single `KEY=value` from a dotenv-style file, skipping blank lines and
/// `#` comments and stripping surrounding quotes. `None` if the file/key is
/// absent or the value is empty.
fn read_env_value(path: &Path, key: &str) -> Option<String> {
    let contents = fs::read_to_string(path).ok()?;
    for line in contents.lines() {
        let line = line.trim();
        if line.is_empty() || line.starts_with('#') {
            continue;
        }
        if let Some(value) = line
            .strip_prefix(key)
            .and_then(|rest| rest.trim_start().strip_prefix('='))
        {
            let value = value.trim().trim_matches(|c| c == '"' || c == '\'');
            if !value.is_empty() {
                return Some(value.to_string());
            }
        }
    }
    None
}

fn build_windows_thumbnail() {
    let manifest_dir = PathBuf::from(env::var("CARGO_MANIFEST_DIR").unwrap());
    let dll_crate_dir = manifest_dir
        .join("..")
        .join("extensions")
        .join("windows-thumbnail");
    let dll_crate_manifest = dll_crate_dir.join("Cargo.toml");
    let profile = env::var("PROFILE").unwrap_or_else(|_| "debug".into());

    let mut cmd = Command::new(env::var("CARGO").unwrap_or("cargo".into()));
    cmd.arg("build")
        .arg("--package")
        .arg("windows_thumbnail")
        .arg("--manifest-path")
        .arg(&dll_crate_manifest);

    if profile == "release" {
        cmd.arg("--release");
    }

    let target_triple = env::var("TARGET").unwrap_or_default();
    let host_triple = env::var("HOST").unwrap_or_default();
    if !target_triple.is_empty() && target_triple != host_triple {
        cmd.arg("--target").arg(&target_triple);
    }

    let status = cmd
        .status()
        .expect("Failed to run cargo build for windows_thumbnail");
    if !status.success() {
        panic!("Failed to build windows_thumbnail DLL");
    }

    let dll_name = "windows_thumbnail.dll";
    let candidate_paths = [
        dll_crate_dir.join("target").join(&profile).join(dll_name),
        dll_crate_dir
            .join("target")
            .join(&target_triple)
            .join(&profile)
            .join(dll_name),
    ];

    let dll_src = candidate_paths
        .iter()
        .find(|p| p.exists())
        .expect("Failed to find built windows_thumbnail DLL");

    let dll_dest = &dll_crate_dir.join("target").join(dll_name);

    fs::copy(dll_src, dll_dest).expect("Failed to copy windows_thumbnail DLL");
    println!("cargo:rerun-if-changed={}", dll_dest.display());
}
