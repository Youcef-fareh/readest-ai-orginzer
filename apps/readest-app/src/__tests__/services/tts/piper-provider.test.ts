import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('@tauri-apps/api/core', () => ({
  Channel: class {},
  invoke: vi.fn(),
}));

vi.mock('@tauri-apps/plugin-log', () => ({
  error: vi.fn().mockResolvedValue(undefined),
}));

import { invoke } from '@tauri-apps/api/core';
import { error as logError } from '@tauri-apps/plugin-log';
import { PiperSpeechProvider } from '@/services/tts/providers/piper';

describe('PiperSpeechProvider', () => {
  beforeEach(() => {
    vi.mocked(invoke).mockReset();
    vi.mocked(logError).mockReset();
    vi.mocked(logError).mockResolvedValue(undefined);
  });

  it('only enables voices whose model is installed', async () => {
    vi.mocked(invoke).mockImplementation(async (command: string) => {
      if (command === 'piper_is_available') return true as unknown;
      if (command === 'piper_list_installed_voices') {
        return ['fr_FR-siwis-medium'] as unknown;
      }
      throw new Error(`Unexpected command: ${command}`);
    });

    const voices = await new PiperSpeechProvider().getAllVoices();

    expect(voices.filter((voice) => !voice.disabled).map((voice) => voice.id)).toEqual([
      'piper-fr-fr-siwis',
    ]);
    expect(voices.find((voice) => voice.id === 'piper-en-us-ljspeech')?.disabled).toBe(true);
  });

  it('decodes synthesized WAV data and omits unavailable word boundaries', async () => {
    const wav = new Uint8Array([0x52, 0x49, 0x46, 0x46]);
    vi.mocked(invoke).mockResolvedValue(btoa(String.fromCharCode(...wav)));

    const result = await new PiperSpeechProvider().synthesize(
      { voice: 'piper-en-us-ljspeech', lang: 'en-US', text: 'Hello', pitch: 1 },
      new AbortController().signal,
    );

    expect([...new Uint8Array(result.audio)]).toEqual([...wav]);
    expect(result.boundaries).toEqual([]);
  });

  it('writes availability-command failures to the native log', async () => {
    vi.mocked(invoke).mockRejectedValue(new Error('command not found'));

    await expect(new PiperSpeechProvider().init()).resolves.toBe(false);

    expect(logError).toHaveBeenCalledWith(
      expect.stringContaining(
        '[Piper] Could not check Piper availability: Error: command not found',
      ),
    );
  });

  it('writes installed-model listing failures to the native log', async () => {
    vi.mocked(invoke).mockImplementation(async (command: string) => {
      if (command === 'piper_is_available') return true as unknown;
      throw new Error('access denied');
    });

    await expect(new PiperSpeechProvider().init()).resolves.toBe(false);

    expect(logError).toHaveBeenCalledWith(
      expect.stringContaining(
        '[Piper] Could not load installed Piper voices: Error: access denied',
      ),
    );
  });
});
