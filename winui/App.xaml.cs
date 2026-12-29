using Microsoft.UI.Xaml;
using Sakuei.WinUI.Services;

namespace Sakuei.WinUI;

public partial class App : Application
{
    private Window? _window;
    public SakueiProcessManager ProcessManager { get; } = new();
    public SakueiApiClient ApiClient { get; } = new("http://127.0.0.1:7842");

    public App()
    {
        UnhandledException += (_, e) =>
        {
            try
            {
                System.IO.File.WriteAllText(
                    System.IO.Path.Combine(System.IO.Path.GetTempPath(), "sakuei_winui_crash.log"),
                    $"{DateTime.Now:O}\nMessage: {e.Message}\nException: {e.Exception}\n");
            }
            catch { }
        };
        InitializeComponent();
    }

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        _window = new MainWindow(ApiClient, ProcessManager);
        _window.Closed += (_, _) => ProcessManager.StopIfSpawned();
        _window.Activate();
    }
}
