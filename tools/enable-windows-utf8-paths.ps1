# Enable UTF-8 active code page for jpackage and bundled Java launchers.
# jpackage's Windows launcher uses ANSI path APIs to locate the bundled runtime.
# Windows 10 1903+ honors activeCodePage=UTF-8 in the executable manifest.
[CmdletBinding()]
param([Parameter(Mandatory = $true)][string]$ImageDirectory)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

Add-Type -TypeDefinition @'
using System;
using System.Collections.Generic;
using System.ComponentModel;
using System.Runtime.InteropServices;

public static class RpgNextUtf8Manifest {
    const uint LoadAsDataFile = 0x2, LoadAsImageResource = 0x20;
    static readonly IntPtr ManifestType = (IntPtr)24, ManifestId = (IntPtr)1;
    delegate bool EnumLanguages(IntPtr module, IntPtr type, IntPtr name, ushort language, IntPtr parameter);

    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    static extern IntPtr LoadLibraryExW(string path, IntPtr file, uint flags);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool FreeLibrary(IntPtr module);
    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    static extern bool EnumResourceLanguagesW(IntPtr module, IntPtr type, IntPtr name, EnumLanguages callback, IntPtr parameter);
    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    static extern IntPtr FindResourceExW(IntPtr module, IntPtr type, IntPtr name, ushort language);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern IntPtr LoadResource(IntPtr module, IntPtr info);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern IntPtr LockResource(IntPtr data);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern uint SizeofResource(IntPtr module, IntPtr info);
    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    static extern IntPtr BeginUpdateResourceW(string path, bool deleteExisting);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool UpdateResourceW(IntPtr update, IntPtr type, IntPtr name, ushort language, byte[] data, uint size);
    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool EndUpdateResourceW(IntPtr update, bool discard);

    public static ushort Language;

    public static byte[] Read(string path) {
        IntPtr module = LoadLibraryExW(path, IntPtr.Zero, LoadAsDataFile | LoadAsImageResource);
        if (module == IntPtr.Zero) throw new Win32Exception(Marshal.GetLastWin32Error());
        try {
            var languages = new List<ushort>();
            EnumLanguages callback = (m, t, n, language, p) => { languages.Add(language); return true; };
            if (!EnumResourceLanguagesW(module, ManifestType, ManifestId, callback, IntPtr.Zero)) {
                throw new Win32Exception(Marshal.GetLastWin32Error(), "Cannot enumerate executable manifest languages");
            }
            if (languages.Count != 1) throw new InvalidOperationException("Expected one executable manifest, found " + languages.Count);
            Language = languages[0];
            IntPtr info = FindResourceExW(module, ManifestType, ManifestId, Language);
            if (info == IntPtr.Zero) throw new Win32Exception(Marshal.GetLastWin32Error());
            uint size = SizeofResource(module, info);
            IntPtr resource = LoadResource(module, info);
            IntPtr pointer = LockResource(resource);
            if (pointer == IntPtr.Zero || size == 0) throw new Win32Exception(Marshal.GetLastWin32Error());
            byte[] bytes = new byte[size];
            Marshal.Copy(pointer, bytes, 0, bytes.Length);
            return bytes;
        } finally {
            FreeLibrary(module);
        }
    }

    public static void Write(string path, byte[] manifest) {
        IntPtr update = BeginUpdateResourceW(path, false);
        if (update == IntPtr.Zero) throw new Win32Exception(Marshal.GetLastWin32Error());
        if (!UpdateResourceW(update, ManifestType, ManifestId, Language, manifest, (uint)manifest.Length)) {
            int error = Marshal.GetLastWin32Error();
            EndUpdateResourceW(update, true);
            throw new Win32Exception(error);
        }
        if (!EndUpdateResourceW(update, false)) throw new Win32Exception(Marshal.GetLastWin32Error());
    }
}
'@

$settingsNamespace = 'http://schemas.microsoft.com/SMI/2019/WindowsSettings'
$asmV3 = 'urn:schemas-microsoft-com:asm.v3'

function Read-Manifest([string]$Path) {
    $document = [System.Xml.XmlDocument]::new()
    $document.PreserveWhitespace = $true
    $document.LoadXml([Text.Encoding]::UTF8.GetString([RpgNextUtf8Manifest]::Read($Path)).TrimStart([char]0xFEFF))
    return $document
}

function Get-ActiveCodePage([System.Xml.XmlDocument]$Document) {
    $namespaces = [System.Xml.XmlNamespaceManager]::new($Document.NameTable)
    $namespaces.AddNamespace('cp', $settingsNamespace)
    return $Document.SelectSingleNode('//cp:activeCodePage', $namespaces)
}

function Enable-Utf8Manifest([string]$Executable) {
    if (!(Test-Path -LiteralPath $Executable -PathType Leaf)) {
        throw "Required Windows launcher not found: $Executable"
    }
    $path = (Resolve-Path -LiteralPath $Executable).Path
    $document = Read-Manifest $path
    $existing = Get-ActiveCodePage $document
    if ($null -ne $existing) {
        if ($existing.InnerText -ne 'UTF-8') {
            throw "Unexpected activeCodePage '$($existing.InnerText)' in $path"
        }
        Write-Host "UTF8_ACTIVE_CODE_PAGE_ALREADY_SET $path"
        return
    }

    $namespaces = [System.Xml.XmlNamespaceManager]::new($document.NameTable)
    $namespaces.AddNamespace('asmv3', $asmV3)
    $settings = $document.SelectSingleNode('/*/asmv3:application/asmv3:windowsSettings', $namespaces)
    if ($null -eq $settings) {
        $application = $document.SelectSingleNode('/*/asmv3:application', $namespaces)
        if ($null -eq $application) {
            $application = $document.CreateElement('asmv3', 'application', $asmV3)
            [void]$document.DocumentElement.AppendChild($application)
        }
        $settings = $document.CreateElement('asmv3', 'windowsSettings', $asmV3)
        [void]$application.AppendChild($settings)
    }
    $codePage = $document.CreateElement('activeCodePage', $settingsNamespace)
    $codePage.InnerText = 'UTF-8'
    [void]$settings.AppendChild($codePage)

    $stream = [System.IO.MemoryStream]::new()
    $writerSettings = [System.Xml.XmlWriterSettings]::new()
    $writerSettings.Encoding = [System.Text.UTF8Encoding]::new($false)
    $writerSettings.OmitXmlDeclaration = $false
    $writer = [System.Xml.XmlWriter]::Create($stream, $writerSettings)
    try {
        $document.Save($writer)
    } finally {
        $writer.Dispose()
    }

    $item = Get-Item -LiteralPath $path
    $readOnly = $item.IsReadOnly
    if ($readOnly) { $item.IsReadOnly = $false }
    try {
        [RpgNextUtf8Manifest]::Write($path, $stream.ToArray())
    } finally {
        if ($readOnly) { (Get-Item -LiteralPath $path).IsReadOnly = $true }
        $stream.Dispose()
    }

    $verified = Get-ActiveCodePage (Read-Manifest $path)
    if ($null -eq $verified -or $verified.InnerText -ne 'UTF-8') {
        throw "UTF-8 active code page manifest update did not persist: $path"
    }
    Write-Host "UTF8_ACTIVE_CODE_PAGE_PASS $path"
}

$root = (Resolve-Path -LiteralPath $ImageDirectory).Path
$launcher = Join-Path $root 'RpgNext.exe'
Enable-Utf8Manifest $launcher
$patched = 1
foreach ($relative in @('runtime/bin/java.exe', 'runtime/bin/javaw.exe')) {
    $executable = Join-Path $root $relative
    if (Test-Path -LiteralPath $executable -PathType Leaf) {
        Enable-Utf8Manifest $executable
        $patched++
    } else {
        Write-Host "UTF8_ACTIVE_CODE_PAGE_SKIP optional launcher not included: $relative"
    }
}
"UTF8_ACTIVE_CODE_PAGE_PASS patched=$patched" | Write-Output
