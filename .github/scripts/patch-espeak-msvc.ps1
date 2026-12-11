$registryRoot = Join-Path $env:USERPROFILE '.cargo\registry\src'
$crate = Get-ChildItem -Path $registryRoot -Directory -Recurse -Filter 'espeak-rs-sys-0.2.0' |
  Select-Object -First 1

if (-not $crate) {
  throw 'Cargo did not fetch espeak-rs-sys 0.2.0.'
}

$encoding = New-Object System.Text.UTF8Encoding $false
# MSVC lacks this Clang/GCC include probe; zero makes eSpeak use its Windows fallback.
$headers = @(
  @{
    Path = Join-Path $crate.FullName 'espeak-ng\src\include\compat\endian.h'
    Guard = '#define ENDIAN_H_COMPAT_SHIM'
  },
  @{
    Path = Join-Path $crate.FullName 'espeak-ng\src\include\compat\unistd.h'
    Guard = '#define UNISTD_H_COMPAT_SHIM'
  }
)

foreach ($header in $headers) {
  $content = [System.IO.File]::ReadAllText($header.Path)
  $macro = '#define __has_include_next(header) 0'
  if ($content.Contains($macro)) {
    continue
  }

  if (-not $content.Contains($header.Guard)) {
    throw "Unexpected eSpeak compatibility header: $($header.Path)"
  }

  $newline = if ($content.Contains("`r`n")) { "`r`n" } else { "`n" }
  $replacement = @(
    $header.Guard
    '#if defined(_MSC_VER) && !defined(__has_include_next)'
    $macro
    '#endif'
  ) -join $newline
  $content = $content.Replace($header.Guard, $replacement)
  [System.IO.File]::WriteAllText($header.Path, $content, $encoding)
}
