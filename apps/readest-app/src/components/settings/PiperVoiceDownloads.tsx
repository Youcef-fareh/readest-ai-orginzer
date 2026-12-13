import React, { useEffect, useMemo, useRef, useState } from 'react';
import { PiSpinner } from 'react-icons/pi';
import { useTranslation } from '@/hooks/useTranslation';
import {
  PiperSpeechProvider,
  PIPER_VOICE_MODELS,
  type PiperDownloadProgress,
} from '@/services/tts/providers/piper';
import { getVoiceLanguageName } from '@/components/tts/VoiceList';
import { BoxedList } from './primitives';
import SubPageHeader from './SubPageHeader';

interface PiperVoiceDownloadsProps {
  onBack: () => void;
  onInstalled: () => void | Promise<void>;
}

const formatSize = (bytes: number) => `${(bytes / 1_000_000).toFixed(1)} MB`;

const PiperVoiceDownloads: React.FC<PiperVoiceDownloadsProps> = ({ onBack, onInstalled }) => {
  const _ = useTranslation();
  const provider = useMemo(() => new PiperSpeechProvider(), []);
  const mounted = useRef(true);
  const [installed, setInstalled] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [loadAttempt, setLoadAttempt] = useState(0);
  const [downloading, setDownloading] = useState<string | null>(null);
  const [progress, setProgress] = useState<Record<string, PiperDownloadProgress>>({});
  const [errors, setErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    mounted.current = true;
    void provider
      .init()
      .then(async (ready) => {
        if (!ready) throw new Error('Piper is unavailable in this app build');
        const models = await provider.refreshInstalledModels();
        if (mounted.current) setInstalled(models);
      })
      .catch((error: unknown) => {
        if (mounted.current) setLoadError(error instanceof Error ? error.message : String(error));
      })
      .finally(() => {
        if (mounted.current) setLoading(false);
      });
    return () => {
      mounted.current = false;
    };
  }, [provider, loadAttempt]);

  const download = async (modelId: string) => {
    setDownloading(modelId);
    setErrors((current) => ({ ...current, [modelId]: '' }));
    try {
      await provider.downloadModel(modelId, (value) => {
        if (mounted.current) {
          setProgress((current) => ({ ...current, [modelId]: value }));
        }
      });
      if (!mounted.current) return;
      setInstalled(await provider.refreshInstalledModels());
      await onInstalled();
    } catch (error) {
      if (mounted.current) {
        setErrors((current) => ({
          ...current,
          [modelId]: error instanceof Error ? error.message : String(error),
        }));
      }
    } finally {
      if (mounted.current) {
        setDownloading(null);
        setProgress((current) => {
          const next = { ...current };
          delete next[modelId];
          return next;
        });
      }
    }
  };

  return (
    <div className='my-4 w-full space-y-6'>
      <SubPageHeader
        parentLabel={_('TTS')}
        currentLabel='Piper'
        description={_(
          'Download Piper voice models for offline text-to-speech. Available in the Windows x64 desktop app.',
        )}
        onBack={onBack}
      />
      {loading ? (
        <div className='flex justify-center py-8' aria-busy='true'>
          <PiSpinner className='text-base-content/60 h-6 w-6 animate-spin' />
        </div>
      ) : loadError ? (
        <div className='flex flex-col items-center gap-3 px-4 py-6'>
          <p className='text-error' role='alert'>
            {loadError}
          </p>
          <button
            type='button'
            className='btn btn-sm btn-outline'
            onClick={() => {
              setLoading(true);
              setLoadError(null);
              setLoadAttempt((attempt) => attempt + 1);
            }}
          >
            {_('Retry')}
          </button>
        </div>
      ) : (
        <div className='flex flex-col gap-4'>
          {PIPER_VOICE_MODELS.map((model) => {
            const isInstalled = installed.includes(model.id);
            const currentProgress = progress[model.id];
            const isDownloading = downloading === model.id;
            return (
              <BoxedList key={model.id} title={getVoiceLanguageName(model.lang)}>
                <div className='flex flex-col gap-3 p-4'>
                  <div className='flex items-center justify-between gap-3'>
                    <div className='min-w-0'>
                      <div className='text-base-content truncate font-medium'>{model.name}</div>
                      <div className='text-base-content/60 text-sm'>
                        {formatSize(model.sizeBytes)}
                      </div>
                    </div>
                    <button
                      type='button'
                      disabled={isInstalled || downloading !== null}
                      onClick={() => void download(model.id)}
                      className='btn btn-sm btn-outline shrink-0'
                      aria-label={`${_('Download')} ${model.name}`}
                    >
                      {isInstalled
                        ? _('Downloaded')
                        : isDownloading
                          ? _('Downloading')
                          : _('Download')}
                    </button>
                  </div>
                  {currentProgress && (
                    <div className='flex items-center gap-3'>
                      <progress
                        className='progress progress-primary w-full'
                        value={currentProgress.downloadedBytes}
                        max={currentProgress.totalBytes}
                        aria-label={_('Downloading')}
                      />
                      <span className='text-base-content/60 shrink-0 text-xs'>
                        {formatSize(currentProgress.downloadedBytes)} /{' '}
                        {formatSize(currentProgress.totalBytes)}
                      </span>
                    </div>
                  )}
                  <div className='text-base-content/60 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs'>
                    <span>{model.attribution}</span>
                    <a
                      href={model.licenseUrl}
                      target='_blank'
                      rel='noreferrer'
                      className='underline'
                    >
                      {model.license}
                    </a>
                    <a
                      href={model.modelCardUrl}
                      target='_blank'
                      rel='noreferrer'
                      className='underline'
                    >
                      MODEL_CARD
                    </a>
                  </div>
                  {errors[model.id] && (
                    <p className='text-error text-sm' role='alert'>
                      {_('Download failed')}: {errors[model.id]}
                    </p>
                  )}
                </div>
              </BoxedList>
            );
          })}
        </div>
      )}
    </div>
  );
};

export default PiperVoiceDownloads;
