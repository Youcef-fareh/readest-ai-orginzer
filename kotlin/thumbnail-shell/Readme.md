# Windows Thumbnail Shell

This directory is the native thumbnail-provider implementation boundary.

Requirements:

- Windows 10/11
- .NET 8 SDK
- Visual Studio Build Tools or MSVC for COM registration validation
- A code-signing certificate for trusted installation

Build:

```powershell
dotnet build .\ReadestThumbnail.csproj -c Release
```

The provider must implement `IThumbnailProvider` and `IInitializeWithStream`.
The installer must register COM CLSID and file-extension associations, and
register the shell thumbcache handler. The implementation must not add Rust.
