; Sakuei Studio — Inno Setup Windows Installer Script (v0.10.0)
; Atomic 22 Industries (MIT License)
; Build with: iscc windows\sakuei.iss

#define MyAppName "Sakuei Studio"
#define MyAppVersion "0.10.0"
#define MyAppPublisher "Atomic 22 Industries"
#define MyAppURL "https://github.com/dave-patrick/sakuei"
#define MyAppExeName "sakuei.exe"

[Setup]
AppId={{8D6B59C2-4F4B-4E91-9A2B-5F9D22A10500}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppPublisher={#MyAppPublisher}
AppPublisherURL={#MyAppURL}
AppSupportURL={#MyAppURL}/issues
AppUpdatesURL={#MyAppURL}/releases
DefaultDirName={localappdata}\Programs\Sakuei
DefaultGroupName={#MyAppName}
DisableProgramGroupPage=yes
LicenseFile=..\LICENSE
SetupIconFile=sakuei.ico
UninstallDisplayIcon={app}\windows\sakuei.ico
OutputDir=..\dist
OutputBaseFilename=sakuei-setup-windows-x64-v{#MyAppVersion}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
PrivilegesRequired=lowest

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"
Name: "installdeps"; Description: "Install FFmpeg, eSpeak NG, and Piper neural voice (recommended)"; GroupDescription: "Media dependencies:"

[Files]
Source: "..\sakuei.exe"; DestDir: "{app}"; Flags: ignoreversion
Source: "launch-sakuei.ps1"; DestDir: "{app}\windows"; Flags: ignoreversion
Source: "setup-windows.ps1"; DestDir: "{app}\windows"; Flags: ignoreversion
Source: "sakuei.ico"; DestDir: "{app}\windows"; Flags: ignoreversion
Source: "README.md"; DestDir: "{app}"; DestName: "README.windows.md"; Flags: ignoreversion
Source: "..\README.md"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\LICENSE"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\{#MyAppName}"; Filename: "powershell.exe"; Parameters: "-ExecutionPolicy Bypass -WindowStyle Hidden -File ""{app}\windows\launch-sakuei.ps1"""; IconFilename: "{app}\windows\sakuei.ico"
Name: "{group}\{#MyAppName} (LAN - Android Companion)"; Filename: "powershell.exe"; Parameters: "-ExecutionPolicy Bypass -WindowStyle Hidden -File ""{app}\windows\launch-sakuei.ps1"" -LanAccess"; IconFilename: "{app}\windows\sakuei.ico"
Name: "{group}\Setup Dependencies (FFmpeg + Piper)"; Filename: "powershell.exe"; Parameters: "-ExecutionPolicy Bypass -File ""{app}\windows\setup-windows.ps1"""; IconFilename: "{app}\windows\sakuei.ico"
Name: "{autodesktop}\{#MyAppName}"; Filename: "powershell.exe"; Parameters: "-ExecutionPolicy Bypass -WindowStyle Hidden -File ""{app}\windows\launch-sakuei.ps1"""; IconFilename: "{app}\windows\sakuei.ico"; Tasks: desktopicon

[Run]
Filename: "powershell.exe"; Parameters: "-NoProfile -ExecutionPolicy Bypass -File ""{app}\windows\setup-windows.ps1"""; StatusMsg: "Installing FFmpeg, eSpeak NG, and Piper neural voice..."; Tasks: installdeps; Flags: waituntilterminated
Filename: "powershell.exe"; Parameters: "-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File ""{app}\windows\launch-sakuei.ps1"""; Description: "Launch {#MyAppName}"; Flags: nowait postinstall skipifsilent
