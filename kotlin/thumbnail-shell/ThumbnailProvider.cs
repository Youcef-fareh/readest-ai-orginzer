using System;
using System.Runtime.InteropServices;
using System.Runtime.InteropServices.ComTypes;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.Text;

namespace Readest.Shell;

[ComVisible(true)]
[Guid("A2B5E5C8-6C64-4A9D-9A19-3A4C6E33B101")]
[ClassInterface(ClassInterfaceType.None)]
public sealed class ThumbnailProvider : IInitializeWithStream, IThumbnailProvider
{
    private byte[] _streamBytes = Array.Empty<byte>();

    public void Initialize(IStream stream, uint grfMode)
    {
        using var copy = new MemoryStream();
        var buffer = new byte[64 * 1024];
        int read;
        do
        {
            read = ReadStream(stream, buffer);
            if (read > 0) copy.Write(buffer, 0, read);
        } while (read > 0);
        _streamBytes = copy.ToArray();
    }

    public int GetThumbnail(uint cx, out IntPtr hBitmap, out uint alphaType)
    {
        hBitmap = IntPtr.Zero;
        alphaType = 2;

        try
        {
            var size = Math.Max(32, (int)Math.Min(cx, 1024));
            using var bitmap = new Bitmap(size, size);
            using var graphics = Graphics.FromImage(bitmap);
            graphics.SmoothingMode = SmoothingMode.AntiAlias;
            graphics.Clear(Color.FromArgb(255, 48, 50, 54));

            var format = DetectFormat();
            using var accent = new SolidBrush(format.Color);
            graphics.FillRectangle(accent, 0, 0, size, size);
            using var page = new SolidBrush(Color.FromArgb(255, 255, 255, 255));
            var pageInset = size / 8;
            graphics.FillRectangle(
                page,
                pageInset,
                pageInset,
                size - pageInset * 2,
                size - pageInset * 2
            );

            using var font = new Font("Segoe UI", Math.Max(10, size / 10), FontStyle.Bold);
            using var textBrush = new SolidBrush(format.Color);
            var textBounds = new RectangleF(pageInset, pageInset, size - pageInset * 2, size - pageInset * 2);
            var formatFlags = StringFormat.GenericDefault;
            formatFlags.Alignment = StringAlignment.Center;
            formatFlags.LineAlignment = StringAlignment.Center;
            graphics.DrawString(format.Name, font, textBrush, textBounds, formatFlags);

            hBitmap = bitmap.GetHbitmap(Color.FromArgb(255, 48, 50, 54));
            return 0;
        }
        catch
        {
            return unchecked((int)0x80004005);
        }
    }

    private (string Name, Color Color) DetectFormat()
    {
        if (_streamBytes.Length >= 5)
        {
            var ascii = Encoding.ASCII.GetString(_streamBytes, 0, Math.Min(_streamBytes.Length, 32));
            if (ascii.StartsWith("%PDF")) return ("PDF", Color.FromArgb(255, 196, 43, 28));
            if (ascii.StartsWith("PK")) return ("EPUB", Color.FromArgb(255, 101, 71, 169));
        }
        if (_streamBytes.Length >= 3 && _streamBytes[0] == 0x50 && _streamBytes[1] == 0x4B)
            return ("CBZ", Color.FromArgb(255, 38, 124, 118));
        return ("BOOK", Color.FromArgb(255, 56, 95, 180));
    }

    private static int ReadStream(IStream stream, byte[] buffer)
    {
        var read = Marshal.AllocHGlobal(sizeof(int));
        try
        {
            Marshal.WriteInt32(read, 0);
            stream.Read(buffer, buffer.Length, read);
            return Marshal.ReadInt32(read);
        }
        finally
        {
            Marshal.FreeHGlobal(read);
        }
    }
}

[ComImport]
[Guid("b7d14566-0509-4cce-a593-a82e5b7e9e4d")]
[InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
public interface IInitializeWithStream
{
    void Initialize(IStream pstm, uint grfMode);
}

[ComImport]
[Guid("e357fccd-a995-4576-b01f-234630154e96")]
[InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
public interface IThumbnailProvider
{
    int GetThumbnail(uint cx, out IntPtr phbmp, out uint pdwAlpha);
}
