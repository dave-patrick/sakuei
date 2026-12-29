using System.Diagnostics;

namespace Sakuei.WinUI.Services;

public sealed class SakueiProcessManager
{
    private Process? _spawnedProcess;
    public bool WasSpawned => _spawnedProcess is { HasExited: false };

    public async Task<(bool Ready, string Status)> EnsureRunningAsync(SakueiApiClient api)
    {
        if (await IsHealthyAsync(api))
            return (true, "Connected to existing backend");

        var exePath = LocateExecutable();
        if (exePath is null)
            return (false, "sakuei.exe not found; start backend on 127.0.0.1:7842");

        var baseDir = Path.GetDirectoryName(exePath) ?? AppContext.BaseDirectory;
        var dataDir = Path.Combine(baseDir, "sakuei-data");
        Directory.CreateDirectory(dataDir);

        try
        {
            var psi = new ProcessStartInfo
            {
                FileName = exePath,
                Arguments = $"serve --port 7842 --data \"{dataDir}\"",
                WorkingDirectory = baseDir,
                CreateNoWindow = true,
                UseShellExecute = false,
                RedirectStandardOutput = false,
                RedirectStandardError = false
            };
            _spawnedProcess = Process.Start(psi);
        }
        catch (Exception ex)
        {
            return (false, $"Failed to spawn sakuei.exe: {ex.Message}");
        }

        for (var i = 0; i < 20; i++)
        {
            await Task.Delay(500);
            if (await IsHealthyAsync(api))
                return (true, $"Spawned {Path.GetFileName(exePath)}");
        }

        return (false, "Timed out waiting for sakuei.exe on 127.0.0.1:7842");
    }

    public void StopIfSpawned()
    {
        try
        {
            if (_spawnedProcess is { HasExited: false })
            {
                _spawnedProcess.Kill(entireProcessTree: true);
                _spawnedProcess.Dispose();
            }
        }
        catch
        {
            // Ignore shutdown races.
        }
        finally
        {
            _spawnedProcess = null;
        }
    }

    private static async Task<bool> IsHealthyAsync(SakueiApiClient api)
    {
        try
        {
            using var cts = new CancellationTokenSource(TimeSpan.FromMilliseconds(1500));
            var h = await api.GetHealthAsync(cts.Token);
            return h.Ok;
        }
        catch
        {
            return false;
        }
    }

    private static string? LocateExecutable()
    {
        var candidates = new[]
        {
            Path.Combine(AppContext.BaseDirectory, "sakuei.exe"),
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Programs", "Sakuei", "sakuei.exe"),
            Path.GetFullPath(Path.Combine(AppContext.BaseDirectory, "..", "..", "..", "..", "..", "sakuei.exe")),
            Path.Combine(Directory.GetCurrentDirectory(), "sakuei.exe")
        };
        return candidates.FirstOrDefault(File.Exists);
    }
}
