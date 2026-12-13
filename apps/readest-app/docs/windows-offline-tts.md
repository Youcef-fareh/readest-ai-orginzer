# Windows offline text-to-speech

The Windows x64 desktop build offers Piper and locally installed Windows voices
that WebView2 reports as `localService`. The Windows System TTS option reuses the
Web Speech engine; it does not call an online speech service.

Windows OneCore voices are not guaranteed to appear in WebView2's voice list.
Readest does not change Windows registry settings to expose them. Accessing voices
that WebView2 does not report requires a separate Windows.Media.SpeechSynthesis
(WinRT) integration.

Piper model files are downloaded into the app's data directory. The Windows x64
build also compiles and bundles the eSpeak-NG phoneme data Piper needs to
synthesize; it is separate from the downloaded voice models.
