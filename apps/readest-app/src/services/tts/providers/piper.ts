import { Channel, invoke } from '@tauri-apps/api/core';
import { error as logError } from '@tauri-apps/plugin-log';
import type { TTSVoice } from '../types';
import type { SpeechProvider, SpeechSynthesisRequest, SpeechSynthesisResult } from './types';

export const PIPER_TTS_ENGINE = 'piper-tts';

export interface PiperDownloadProgress {
  downloadedBytes: number;
  totalBytes: number;
}

export interface PiperVoiceModel {
  id: string;
  lang: string;
  name: string;
  sizeBytes: number;
  attribution: string;
  license: string;
  licenseUrl: string;
  modelCardUrl: string;
}

export const PIPER_VOICE_MODELS: PiperVoiceModel[] = [
  {
    id: 'en_US-ljspeech-medium',
    lang: 'en-US',
    name: 'LJ Speech (US English)',
    sizeBytes: 63_536_351,
    attribution: 'LJ Speech Dataset, female US English voice',
    license: 'Public domain',
    licenseUrl: 'https://keithito.com/LJ-Speech-Dataset/',
    modelCardUrl:
      'https://huggingface.co/rhasspy/piper-voices/tree/v1.0.0/en/en_US/ljspeech/medium',
  },
  {
    id: 'ar_JO-clartts-medium',
    lang: 'ar-JO',
    name: 'CLARTTS (Jordanian Arabic)',
    sizeBytes: 63_228_048,
    attribution: 'CLARTTS Arabic audiobook dataset',
    license: 'CC BY 4.0',
    licenseUrl: 'https://creativecommons.org/licenses/by/4.0/',
    modelCardUrl:
      'https://huggingface.co/rhasspy/piper-voices/tree/b955d4c0b44d917ff51af8cd5710545f874ccc54/ar/ar_JO/clartts/medium',
  },
  {
    id: 'fr_FR-siwis-medium',
    lang: 'fr-FR',
    name: 'SIWIS (French)',
    sizeBytes: 63_206_169,
    attribution: 'SIWIS French speech dataset',
    license: 'CC BY 4.0',
    licenseUrl: 'https://creativecommons.org/licenses/by/4.0/',
    modelCardUrl: 'https://huggingface.co/rhasspy/piper-voices/tree/v1.0.0/fr/fr_FR/siwis/medium',
  },
];

const voices: Array<TTSVoice & { modelId: string; speakerId: number }> = [
  {
    id: 'piper-en-us-ljspeech',
    name: 'LJ Speech',
    lang: 'en-US',
    modelId: 'en_US-ljspeech-medium',
    speakerId: 0,
    gender: 'female',
    literalName: true,
  },
  {
    id: 'piper-ar-jo-clartts',
    name: 'CLARTTS',
    lang: 'ar-JO',
    modelId: 'ar_JO-clartts-medium',
    speakerId: 0,
    gender: 'male',
    literalName: true,
  },
  {
    id: 'piper-fr-fr-siwis',
    name: 'SIWIS',
    lang: 'fr-FR',
    modelId: 'fr_FR-siwis-medium',
    speakerId: 0,
    literalName: true,
  },
];

const decodeBase64 = (value: string): ArrayBuffer => {
  const binary = atob(value);
  const bytes = new Uint8Array(binary.length);
  for (let index = 0; index < binary.length; index++) {
    bytes[index] = binary.charCodeAt(index);
  }
  return bytes.buffer;
};

const logPiperError = async (message: string, cause: unknown): Promise<void> => {
  const details = cause instanceof Error ? `${cause.name}: ${cause.message}` : String(cause);
  console.error(message, cause);
  try {
    await logError(`[Piper] ${message}: ${details}`);
  } catch (loggingError) {
    console.error('[Piper] Could not write diagnostic to the native log', loggingError);
  }
};

export const isPiperAvailable = async (): Promise<boolean> => {
  try {
    return await invoke<boolean>('piper_is_available');
  } catch (error) {
    await logPiperError('Could not check Piper availability', error);
    return false;
  }
};

export class PiperSpeechProvider implements SpeechProvider {
  readonly id = PIPER_TTS_ENGINE;
  readonly label = 'Piper';
  readonly sameLanguageVoicesOnly = true;
  readonly cacheable = true;
  #available = false;
  #installedModels = new Set<string>();

  async init(): Promise<boolean> {
    this.#available = await isPiperAvailable();
    if (!this.#available) return false;
    try {
      await this.refreshInstalledModels();
      return true;
    } catch (error) {
      await logPiperError('Could not load installed Piper voices', error);
      this.#available = false;
      return false;
    }
  }

  async getAllVoices(): Promise<TTSVoice[]> {
    if (!this.#available && !(await this.init())) return [];
    await this.refreshInstalledModels();
    return voices.map((voice) => ({
      ...voice,
      disabled: !this.#installedModels.has(voice.modelId),
    }));
  }

  async synthesize(
    request: SpeechSynthesisRequest,
    signal: AbortSignal,
  ): Promise<SpeechSynthesisResult> {
    if (signal.aborted) throw new DOMException('Aborted', 'AbortError');
    const audioBase64 = await invoke<string>('piper_synthesize', {
      voiceId: request.voice,
      text: request.text,
    });
    if (signal.aborted) throw new DOMException('Aborted', 'AbortError');
    return { audio: decodeBase64(audioBase64), boundaries: [] };
  }

  async refreshInstalledModels(): Promise<string[]> {
    const installed = await invoke<string[]>('piper_list_installed_voices');
    if (!Array.isArray(installed) || installed.some((id) => typeof id !== 'string')) {
      throw new TypeError('Piper returned an invalid installed-model list');
    }
    const supportedIds = new Set(PIPER_VOICE_MODELS.map((model) => model.id));
    this.#installedModels = new Set(installed.filter((id) => supportedIds.has(id)));
    return [...this.#installedModels];
  }

  async downloadModel(
    modelId: string,
    onProgress: (progress: PiperDownloadProgress) => void,
  ): Promise<void> {
    if (!PIPER_VOICE_MODELS.some((model) => model.id === modelId)) {
      throw new Error('Unsupported Piper model');
    }
    const onProgressChannel = new Channel<PiperDownloadProgress>();
    onProgressChannel.onmessage = onProgress;
    await invoke('piper_download_voice', { modelId, onProgress: onProgressChannel });
    await this.refreshInstalledModels();
  }
}
