use base64::{engine::general_purpose::STANDARD, Engine};
use futures_util::StreamExt;
use piper_rs::Piper;
use serde::Serialize;
use sha2::{Digest, Sha256};
use std::collections::HashMap;
use std::path::{Path, PathBuf};
use std::sync::{Mutex, OnceLock};
use tauri::{ipc::Channel, AppHandle, Manager};
use tokio::io::AsyncWriteExt;

const PIPER_RS_CONFIG_SUFFIX: &str = ".piper-rs.json";
const INSTALL_MARKER: &str = ".readest-piper-model";
const MAX_TEXT_CHARS: usize = 5_000;
const ESPEAK_REQUIRED_DATA_FILES: [&str; 7] = [
    "phondata",
    "phontab",
    "phonindex",
    "intonations",
    "en_dict",
    "ar_dict",
    "fr_dict",
];

#[derive(Clone, Copy)]
struct ModelFile {
    path: &'static str,
    name: &'static str,
    size: u64,
    sha256: &'static str,
}

#[derive(Clone, Copy)]
struct Model {
    id: &'static str,
    revision: &'static str,
    model: ModelFile,
    config: ModelFile,
}

#[derive(Clone, Copy)]
struct Voice {
    id: &'static str,
    model_id: &'static str,
    speaker_id: i64,
}

static MODELS: [Model; 3] = [
    Model {
        id: "en_US-ljspeech-medium",
        revision: "v1.0.0",
        model: ModelFile {
            path: "en/en_US/ljspeech/medium/en_US-ljspeech-medium.onnx",
            name: "en_US-ljspeech-medium.onnx",
            size: 63_531_379,
            sha256: "6f52a751e2349abe7a76735eb09dc1875298c77ea2342ffd2fef79ff81b87f22",
        },
        config: ModelFile {
            path: "en/en_US/ljspeech/medium/en_US-ljspeech-medium.onnx.json",
            name: "en_US-ljspeech-medium.onnx.json",
            size: 4_972,
            sha256: "141d612cc0a95ed7efc1ca936b845c2364967f2e9217c5dbfcf69fc4d6c65860",
        },
    },
    Model {
        id: "ar_JO-clartts-medium",
        revision: "b955d4c0b44d917ff51af8cd5710545f874ccc54",
        model: ModelFile {
            path: "ar/ar_JO/clartts/medium/ar_JO-clartts-medium.onnx",
            name: "ar_JO-clartts-medium.onnx",
            size: 63_221_984,
            sha256: "51b34b7b88800a6c76ec6e7ea9a6f968b7c8a76803ca7cf4410b0fc801bc8a09",
        },
        config: ModelFile {
            path: "ar/ar_JO/clartts/medium/ar_JO-clartts-medium.onnx.json",
            name: "ar_JO-clartts-medium.onnx.json",
            size: 6_064,
            sha256: "45a33261eefcb92547bda8a2dd3b3071dc3be1b55a9bdaed266a0dd2deb189bd",
        },
    },
    Model {
        id: "fr_FR-siwis-medium",
        revision: "v1.0.0",
        model: ModelFile {
            path: "fr/fr_FR/siwis/medium/fr_FR-siwis-medium.onnx",
            name: "fr_FR-siwis-medium.onnx",
            size: 63_201_294,
            sha256: "641d1ab097da2b81128c076810edb052b385decc8be3381814802a64a73baf99",
        },
        config: ModelFile {
            path: "fr/fr_FR/siwis/medium/fr_FR-siwis-medium.onnx.json",
            name: "fr_FR-siwis-medium.onnx.json",
            size: 4_875,
            sha256: "39479916c2db192b5ac9764daddd0c744d83e023ad890c6976c0633ae4df8959",
        },
    },
];

static VOICES: [Voice; 3] = [
    Voice {
        id: "piper-en-us-ljspeech",
        model_id: "en_US-ljspeech-medium",
        speaker_id: 0,
    },
    Voice {
        id: "piper-ar-jo-clartts",
        model_id: "ar_JO-clartts-medium",
        speaker_id: 0,
    },
    Voice {
        id: "piper-fr-fr-siwis",
        model_id: "fr_FR-siwis-medium",
        speaker_id: 0,
    },
];

#[derive(Serialize, Clone)]
#[serde(rename_all = "camelCase")]
pub(crate) struct DownloadProgress {
    downloaded_bytes: u64,
    total_bytes: u64,
}

static ENGINES: OnceLock<Mutex<HashMap<&'static str, Piper>>> = OnceLock::new();
static ESPEAK_DATA_CONFIGURED: OnceLock<Result<(), String>> = OnceLock::new();

fn models_dir<R: tauri::Runtime>(app: &AppHandle<R>) -> Result<PathBuf, String> {
    Ok(app
        .path()
        .app_data_dir()
        .map_err(|error| error.to_string())?
        .join("piper-voices"))
}

pub(crate) fn configure_espeak_data<R: tauri::Runtime>(app: &AppHandle<R>) -> bool {
    match ESPEAK_DATA_CONFIGURED.get_or_init(|| {
        let resource_dir = app
            .path()
            .resource_dir()
            .map_err(|error| format!("Could not resolve app resources: {error}"))?;
        let data_dir = resource_dir.join("espeak-ng-data");
        let missing_files = ESPEAK_REQUIRED_DATA_FILES
            .iter()
            .filter_map(|file| match std::fs::metadata(data_dir.join(file)) {
                Ok(metadata) if metadata.is_file() && metadata.len() > 0 => None,
                Ok(_) => Some(format!("{file} (empty or not a file)")),
                Err(error) => Some(format!("{file} ({error})")),
            })
            .collect::<Vec<_>>();
        if !missing_files.is_empty() {
            return Err(format!(
                "Bundled eSpeak-NG data at {} is incomplete; required files are missing, empty, or unreadable: {}",
                data_dir.display(),
                missing_files.join(", ")
            ));
        }
        std::env::set_var("PIPER_ESPEAKNG_DATA_DIRECTORY", resource_dir);
        log::info!(
            "[Piper] Bundled eSpeak-NG data is configured from {}.",
            data_dir.display()
        );
        Ok(())
    }) {
        Ok(()) => true,
        Err(error) => {
            log::error!("[Piper] {error}");
            false
        }
    }
}

fn model_by_id(model_id: &str) -> Option<&'static Model> {
    MODELS.iter().find(|model| model.id == model_id)
}

fn model_path(directory: &Path, file: ModelFile) -> PathBuf {
    directory.join(file.name)
}

fn install_marker(model: &Model) -> String {
    format!(
        "{}\n{}\n{}\n",
        model.revision, model.model.sha256, model.config.sha256
    )
}

async fn file_size(path: &Path) -> Result<Option<u64>, String> {
    match tokio::fs::metadata(path).await {
        Ok(metadata) => Ok(Some(metadata.len())),
        Err(error) if error.kind() == std::io::ErrorKind::NotFound => Ok(None),
        Err(error) => Err(error.to_string()),
    }
}

async fn publish_download(source: &Path, destination: &Path) -> Result<(), String> {
    match tokio::fs::remove_file(destination).await {
        Ok(()) => {}
        Err(error) if error.kind() == std::io::ErrorKind::NotFound => {}
        Err(error) => return Err(error.to_string()),
    }
    tokio::fs::rename(source, destination)
        .await
        .map_err(|error| error.to_string())
}

async fn is_installed(directory: &Path, model: &Model) -> Result<bool, String> {
    if file_size(&model_path(directory, model.model)).await? != Some(model.model.size)
        || file_size(&model_path(directory, model.config)).await? != Some(model.config.size)
    {
        return Ok(false);
    }

    match tokio::fs::read_to_string(directory.join(INSTALL_MARKER)).await {
        Ok(marker) => Ok(marker == install_marker(model)),
        Err(error) if error.kind() == std::io::ErrorKind::NotFound => Ok(false),
        Err(error) => Err(error.to_string()),
    }
}

#[tauri::command]
pub async fn piper_list_installed_voices<R: tauri::Runtime>(
    app: AppHandle<R>,
) -> Result<Vec<String>, String> {
    log::info!("[Piper] Checking installed voice models.");
    let root = models_dir(&app).map_err(|error| {
        log::error!(
            "[Piper] Could not resolve the voice-model directory: {}",
            error
        );
        error
    })?;
    let mut installed = Vec::new();
    for model in &MODELS {
        match is_installed(&root.join(model.id), model).await {
            Ok(true) => installed.push(model.id.to_string()),
            Ok(false) => {}
            Err(error) => {
                log::error!(
                    "[Piper] Could not inspect installed model {}: {}",
                    model.id,
                    error
                );
                return Err(error);
            }
        }
    }
    log::info!(
        "[Piper] Installed voice scan succeeded: {} of {} models found.",
        installed.len(),
        MODELS.len()
    );
    Ok(installed)
}

async fn download_file(
    file: ModelFile,
    revision: &str,
    destination: &Path,
    downloaded_offset: u64,
    total_bytes: u64,
    on_progress: &Channel<DownloadProgress>,
) -> Result<(), String> {
    let url = format!(
        "https://huggingface.co/rhasspy/piper-voices/resolve/{revision}/{}",
        file.path,
    );
    let response = reqwest::Client::new()
        .get(url)
        .send()
        .await
        .map_err(|error| format!("Piper model download failed: {error}"))?
        .error_for_status()
        .map_err(|error| format!("Piper model download failed: {error}"))?;

    if response
        .content_length()
        .is_some_and(|length| length != file.size)
    {
        return Err(format!("Unexpected size for {}", file.name));
    }

    let mut output = tokio::fs::File::create(destination)
        .await
        .map_err(|error| error.to_string())?;
    let mut stream = response.bytes_stream();
    let mut digest = Sha256::new();
    let mut downloaded = 0u64;
    on_progress
        .send(DownloadProgress {
            downloaded_bytes: downloaded_offset,
            total_bytes,
        })
        .map_err(|error| error.to_string())?;

    while let Some(chunk) = stream.next().await {
        let chunk = chunk.map_err(|error| format!("Piper model download failed: {error}"))?;
        downloaded = downloaded
            .checked_add(chunk.len() as u64)
            .ok_or("Piper model download size overflow")?;
        if downloaded > file.size {
            return Err(format!("Unexpected size for {}", file.name));
        }
        digest.update(&chunk);
        output
            .write_all(&chunk)
            .await
            .map_err(|error| error.to_string())?;
        on_progress
            .send(DownloadProgress {
                downloaded_bytes: downloaded_offset + downloaded,
                total_bytes,
            })
            .map_err(|error| error.to_string())?;
    }

    output.flush().await.map_err(|error| error.to_string())?;
    if downloaded != file.size {
        return Err(format!("Incomplete download for {}", file.name));
    }
    let actual_hash = format!("{:x}", digest.finalize());
    if actual_hash != file.sha256 {
        return Err(format!("Integrity check failed for {}", file.name));
    }
    Ok(())
}

#[tauri::command]
pub async fn piper_download_voice<R: tauri::Runtime>(
    app: AppHandle<R>,
    model_id: String,
    on_progress: Channel<DownloadProgress>,
) -> Result<(), String> {
    let model = model_by_id(&model_id).ok_or("Unknown Piper model")?;
    let directory = models_dir(&app)?.join(model.id);
    tokio::fs::create_dir_all(&directory)
        .await
        .map_err(|error| error.to_string())?;
    if is_installed(&directory, model).await? {
        return Ok(());
    }

    let marker_path = directory.join(INSTALL_MARKER);
    match tokio::fs::remove_file(&marker_path).await {
        Ok(()) => {}
        Err(error) if error.kind() == std::io::ErrorKind::NotFound => {}
        Err(error) => return Err(error.to_string()),
    }

    let suffix = uuid::Uuid::new_v4().simple().to_string();
    let model_temp = directory.join(format!("{}.{}.part", model.model.name, suffix));
    let config_temp = directory.join(format!("{}.{}.part", model.config.name, suffix));
    let total_bytes = model.model.size + model.config.size;

    let result = async {
        download_file(
            model.model,
            model.revision,
            &model_temp,
            0,
            total_bytes,
            &on_progress,
        )
        .await?;
        download_file(
            model.config,
            model.revision,
            &config_temp,
            model.model.size,
            total_bytes,
            &on_progress,
        )
        .await?;
        publish_download(&model_temp, &model_path(&directory, model.model)).await?;
        publish_download(&config_temp, &model_path(&directory, model.config)).await?;
        tokio::fs::write(&marker_path, install_marker(model))
            .await
            .map_err(|error| error.to_string())?;
        Ok::<(), String>(())
    }
    .await;

    match &result {
        Ok(()) => log::info!("[Piper] Voice model {} downloaded and verified.", model.id),
        Err(error) => log::error!(
            "[Piper] Voice model {} download failed: {}",
            model.id,
            error
        ),
    }

    if result.is_err() {
        for path in [&model_temp, &config_temp, &marker_path] {
            if let Err(error) = tokio::fs::remove_file(path).await {
                if error.kind() != std::io::ErrorKind::NotFound {
                    log::warn!("Failed to clean up Piper download file {path:?}: {error}");
                }
            }
        }
    }
    result
}

fn write_wav(samples: &[f32], sample_rate: u32) -> Result<Vec<u8>, String> {
    let data_size = samples
        .len()
        .checked_mul(2)
        .and_then(|size| u32::try_from(size).ok())
        .ok_or("Piper audio is too large")?;
    let riff_size = data_size
        .checked_add(36)
        .ok_or("Piper audio is too large")?;
    let byte_rate = sample_rate
        .checked_mul(2)
        .ok_or("Invalid Piper sample rate")?;
    let mut bytes = Vec::with_capacity(data_size as usize + 44);
    bytes.extend_from_slice(b"RIFF");
    bytes.extend_from_slice(&riff_size.to_le_bytes());
    bytes.extend_from_slice(b"WAVEfmt ");
    bytes.extend_from_slice(&16u32.to_le_bytes());
    bytes.extend_from_slice(&1u16.to_le_bytes());
    bytes.extend_from_slice(&1u16.to_le_bytes());
    bytes.extend_from_slice(&sample_rate.to_le_bytes());
    bytes.extend_from_slice(&byte_rate.to_le_bytes());
    bytes.extend_from_slice(&2u16.to_le_bytes());
    bytes.extend_from_slice(&16u16.to_le_bytes());
    bytes.extend_from_slice(b"data");
    bytes.extend_from_slice(&data_size.to_le_bytes());
    for sample in samples {
        let sample = if sample.is_finite() {
            sample.clamp(-1.0, 1.0)
        } else {
            0.0
        };
        let pcm_sample = (sample * i16::MAX as f32).round() as i16;
        bytes.extend_from_slice(&pcm_sample.to_le_bytes());
    }
    Ok(bytes)
}

fn piper_rs_config(config: &[u8]) -> Result<Vec<u8>, String> {
    let mut value: serde_json::Value = serde_json::from_slice(config)
        .map_err(|error| format!("Piper model config is invalid: {error}"))?;
    let phoneme_ids = value
        .get("phoneme_id_map")
        .and_then(serde_json::Value::as_object)
        .ok_or("Piper model config has no phoneme ID map")?;
    let unused_multigraphs = phoneme_ids
        .keys()
        .filter(|key| key.chars().count() > 1)
        .cloned()
        .collect::<Vec<_>>();

    if unused_multigraphs.is_empty() {
        return Ok(config.to_vec());
    }

    let phoneme_counts = value
        .get("phoneme_counts")
        .and_then(serde_json::Value::as_object)
        .ok_or("Piper model config has no phoneme counts")?;
    for phoneme in &unused_multigraphs {
        let count = match phoneme_counts.get(phoneme) {
            Some(count) => count
                .as_u64()
                .ok_or("Piper model config has an invalid phoneme count")?,
            None => 0,
        };
        if count != 0 {
            return Err(format!(
                "Piper model uses unsupported multi-character phoneme {phoneme:?}"
            ));
        }
    }

    let phoneme_ids = value
        .get_mut("phoneme_id_map")
        .and_then(serde_json::Value::as_object_mut)
        .ok_or("Piper model config has no phoneme ID map")?;
    for phoneme in unused_multigraphs {
        phoneme_ids.remove(&phoneme);
    }
    serde_json::to_vec(&value)
        .map_err(|error| format!("Could not prepare Piper model config: {error}"))
}

#[tauri::command]
pub async fn piper_synthesize<R: tauri::Runtime>(
    app: AppHandle<R>,
    voice_id: String,
    text: String,
) -> Result<String, String> {
    if text.trim().is_empty() || text.chars().count() > MAX_TEXT_CHARS {
        return Err("Piper text must contain between 1 and 5,000 characters".to_string());
    }
    if !configure_espeak_data(&app) {
        return Err("Bundled eSpeak-NG phoneme data is unavailable".to_string());
    }
    let voice = VOICES
        .iter()
        .find(|voice| voice.id == voice_id)
        .copied()
        .ok_or("Unknown Piper voice")?;
    let model = model_by_id(voice.model_id).ok_or("Unknown Piper model")?;
    let directory = models_dir(&app)?.join(model.id);
    if !is_installed(&directory, model).await? {
        return Err("Piper voice model is not installed".to_string());
    }
    log::info!("[Piper] Starting synthesis with voice {voice_id}.");
    let model_file_path = model_path(&directory, model.model);
    let config_path = model_path(&directory, model.config);
    let piper_rs_config_path = directory.join(format!("{}{PIPER_RS_CONFIG_SUFFIX}", model.id));
    let model_id = model.id;
    let text = text.trim().to_string();

    let result = tauri::async_runtime::spawn_blocking(move || {
        let engines = ENGINES.get_or_init(|| Mutex::new(HashMap::new()));
        let mut engines = engines
            .lock()
            .map_err(|error| format!("Piper engine lock failed: {error}"))?;
        if !engines.contains_key(model_id) {
            let config = std::fs::read(&config_path)
                .map_err(|error| format!("Could not read Piper model config: {error}"))?;
            let config = piper_rs_config(&config)?;
            std::fs::write(&piper_rs_config_path, config)
                .map_err(|error| format!("Could not prepare Piper model config: {error}"))?;
            let engine = Piper::new(&model_file_path, &piper_rs_config_path)
                .map_err(|error| format!("Piper model could not be loaded: {error}"))?;
            engines.insert(model_id, engine);
        }
        let engine = engines
            .get_mut(model_id)
            .ok_or("Piper engine was not initialized")?;
        let (samples, sample_rate) = engine
            .create(&text, false, Some(voice.speaker_id), None, None, None)
            .map_err(|error| format!("Piper synthesis failed: {error}"))?;
        let audio = write_wav(&samples, sample_rate)?;
        Ok(STANDARD.encode(audio))
    })
    .await
    .map_err(|error| format!("Piper synthesis task failed: {error}"))?;

    if let Err(error) = &result {
        log::error!("[Piper] Synthesis failed for voice {}: {}", voice_id, error);
    }
    result
}

#[cfg(test)]
mod tests {
    use super::{piper_rs_config, write_wav};

    #[test]
    fn removes_only_unused_multi_character_phonemes() {
        let config = br#"{"phoneme_id_map":{"a":[1],"a\u026a":[2]},"phoneme_counts":{"a":3}}"#;
        let prepared = piper_rs_config(config).expect("prepare config");
        let prepared: serde_json::Value = serde_json::from_slice(&prepared).expect("parse config");
        let phoneme_ids = prepared["phoneme_id_map"]
            .as_object()
            .expect("phoneme ID map");

        assert!(phoneme_ids.contains_key("a"));
        assert!(!phoneme_ids.contains_key("aɪ"));
    }

    #[test]
    fn rejects_used_or_unverified_multi_character_phonemes() {
        for config in [
            br#"{"phoneme_id_map":{"a\u026a":[2]},"phoneme_counts":{"a\u026a":1}}"#.as_slice(),
            br#"{"phoneme_id_map":{"a\u026a":[2]}}"#.as_slice(),
        ] {
            assert!(piper_rs_config(config).is_err());
        }
    }

    #[test]
    fn writes_mono_pcm_wav_with_clamped_samples() {
        let wav = write_wav(&[0.0, 1.0, -1.0], 22_050).expect("write WAV");

        assert_eq!(&wav[..4], b"RIFF");
        assert_eq!(&wav[8..12], b"WAVE");
        assert_eq!(u32::from_le_bytes(wav[24..28].try_into().unwrap()), 22_050);
        assert_eq!(u16::from_le_bytes(wav[34..36].try_into().unwrap()), 16);
        assert_eq!(u32::from_le_bytes(wav[40..44].try_into().unwrap()), 6);
        assert_eq!(i16::from_le_bytes(wav[44..46].try_into().unwrap()), 0);
        assert_eq!(
            i16::from_le_bytes(wav[46..48].try_into().unwrap()),
            i16::MAX
        );
        assert_eq!(
            i16::from_le_bytes(wav[48..50].try_into().unwrap()),
            -i16::MAX
        );
    }
}
