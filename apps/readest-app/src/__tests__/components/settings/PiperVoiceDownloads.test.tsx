// @vitest-environment happy-dom
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';

const piper = vi.hoisted(() => ({
  init: vi.fn(),
  refreshInstalledModels: vi.fn(),
  downloadModel: vi.fn(),
}));

vi.mock('@/hooks/useTranslation', () => ({
  useTranslation: () => (value: string) => value,
}));

vi.mock('@/components/tts/VoiceList', () => ({
  getVoiceLanguageName: (lang: string) => lang,
}));

vi.mock('@/components/settings/SubPageHeader', () => ({
  default: ({ currentLabel }: { currentLabel: string }) => <div>{currentLabel}</div>,
}));

vi.mock('@/services/tts/providers/piper', () => ({
  PiperSpeechProvider: class {
    init = piper.init;
    refreshInstalledModels = piper.refreshInstalledModels;
    downloadModel = piper.downloadModel;
  },
  PIPER_VOICE_MODELS: [
    {
      id: 'en_US-ljspeech-medium',
      lang: 'en-US',
      name: 'LJ Speech (US English)',
      sizeBytes: 63_536_351,
      attribution: 'LJ Speech Dataset',
      license: 'Public domain',
      licenseUrl: 'https://example.com/license',
      modelCardUrl: 'https://example.com/model',
    },
  ],
}));

import PiperVoiceDownloads from '@/components/settings/PiperVoiceDownloads';

describe('PiperVoiceDownloads', () => {
  beforeEach(() => {
    piper.init.mockReset();
    piper.refreshInstalledModels.mockReset();
    piper.downloadModel.mockReset();
  });

  it('lets the user retry Piper initialization after it fails', async () => {
    piper.init.mockResolvedValueOnce(false).mockResolvedValueOnce(true);
    piper.refreshInstalledModels.mockResolvedValue([]);

    render(<PiperVoiceDownloads onBack={vi.fn()} onInstalled={vi.fn()} />);

    expect(await screen.findByText('Piper is unavailable in this app build')).toBeTruthy();
    fireEvent.click(screen.getByRole('button', { name: 'Retry' }));

    await waitFor(() => {
      expect(screen.getByRole('button', { name: 'Download LJ Speech (US English)' })).toBeTruthy();
    });
    expect(piper.init).toHaveBeenCalledTimes(2);
  });
});
