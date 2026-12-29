using System.Collections.ObjectModel;
using Microsoft.UI;
using Microsoft.UI.Composition.SystemBackdrops;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Media.Imaging;
using Microsoft.UI.Xaml.Shapes;
using Sakuei.WinUI.Dialogs;
using Sakuei.WinUI.Models;
using Sakuei.WinUI.Services;
using Windows.ApplicationModel.DataTransfer;
using Windows.Storage.Pickers;
using WinRT.Interop;

namespace Sakuei.WinUI;

public sealed partial class MainWindow : Window
{
    private readonly SakueiApiClient _api;
    private readonly SakueiProcessManager _processManager;
    private readonly ObservableCollection<ProjectSummary> _projects = [];
    private readonly List<LocalFileEntry> _files = [];
    private readonly List<MediaLibraryItem> _libraryItems = [];
    private readonly List<string> _attachments = [];
    private readonly List<string> _selectedSkills = [];
    private readonly List<SkillInfo> _availableSkills = [];
    private readonly List<CheckBox> _proposalChecks = [];
    private readonly DirectorModelChoice _modelChoice = new();

    private StudioSettingsWrapper _studioSettings = new();
    private McpConfig _mcpConfig = new();
    private ProjectBundle? _currentBundle;
    private int _selectedShotIndex = -1;
    private string _directorMode = "direction";
    private string _filesTab = "project";
    private bool _proMode;
    private long _lastBatchId;
    private System.Diagnostics.Process? _recProcess;
    private string? _recTempPath;
    private string _recKind = "";
    private bool _filesExpanded = true;
    private bool _isPlaying;
    private bool _isDraggingSplitter;
    private double _splitterStartY;
    private double _splitterStartHeight;
    private double _timelineZoom = 1.0;
    private long _playheadMs;
    private bool _updatingScrubber;
    private bool _isRendering;
    private readonly DispatcherTimer _playbackTimer = new();
    private readonly DispatcherTimer _renderPollTimer = new();

    public MainWindow(SakueiApiClient api, SakueiProcessManager processManager)
    {
        InitializeComponent();
        _api = api;
        _processManager = processManager;

        PreviewScrubber.ValueChanged += PreviewScrubber_ValueChanged;
        TimelineZoomSlider.ValueChanged += TimelineZoomSlider_ValueChanged;

        TrySetMicaBackdrop();
        ExtendsContentIntoTitleBar = true;
        SetTitleBar(TitleBarGrid);

        var iconPath = System.IO.Path.Combine(AppContext.BaseDirectory, "Assets", "sakuei-icon.ico");
        if (System.IO.File.Exists(iconPath))
        {
            AppWindow.SetIcon(iconPath);
        }

        ProjectCombo.ItemsSource = _projects;
        ModelSummaryText.Text = _modelChoice.SummaryLine;

        _playbackTimer.Interval = TimeSpan.FromMilliseconds(50);
        _playbackTimer.Tick += PlaybackTimer_Tick;

        _renderPollTimer.Interval = TimeSpan.FromMilliseconds(1200);
        _renderPollTimer.Tick += RenderPollTimer_Tick;

        RootGrid.Loaded += async (_, _) => await InitializeAsync();
    }

    private void TrySetMicaBackdrop()
    {
        if (MicaController.IsSupported())
        {
            SystemBackdrop = new MicaBackdrop { Kind = MicaKind.BaseAlt };
        }
        else
        {
            RootGrid.Background = new SolidColorBrush(ColorHelper.FromArgb(255, 16, 20, 27));
        }
    }

    private async Task InitializeAsync()
    {
        BackendStatusText.Text = "Connecting to 127.0.0.1:7842...";
        var (ready, status) = await _processManager.EnsureRunningAsync(_api);
        BackendStatusText.Text = status;
        if (!ready)
        {
            VersionBadgeText.Text = "offline";
            return;
        }

        try
        {
            var health = await _api.GetHealthAsync();
            VersionBadgeText.Text = $"v{health.Version}";
            BackendStatusText.Text = health.FfmpegAvailable ? "FFmpeg ready" : "FFmpeg missing";
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Health error: {ex.Message}";
        }

        try { _studioSettings = await _api.GetStudioSettingsAsync(); } catch { }
        try { _mcpConfig = await _api.GetMcpConfigAsync(); } catch { }
        try
        {
            var skills = await _api.ListSkillsAsync();
            _availableSkills.Clear();
            _availableSkills.AddRange(skills);
        }
        catch { }

        await ReloadProjectsAsync();
        await RefreshJobsAsync();
    }

    private async Task ReloadProjectsAsync(long? selectId = null)
    {
        try
        {
            var list = await _api.ListProjectsAsync();
            _projects.Clear();
            foreach (var p in list) _projects.Add(p);

            if (_projects.Count > 0)
            {
                var target = selectId.HasValue
                    ? _projects.FirstOrDefault(p => p.Id == selectId.Value) ?? _projects[0]
                    : _projects[0];
                ProjectCombo.SelectedItem = target;
            }
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Projects load failed: {ex.Message}";
        }
    }

    private async void ProjectCombo_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        if (ProjectCombo.SelectedItem is ProjectSummary proj)
        {
            await LoadProjectBundleAsync(proj.Id);
        }
    }

    private async Task LoadProjectBundleAsync(long projectId)
    {
        try
        {
            _currentBundle = await _api.GetProjectAsync(projectId);
            _playheadMs = 0;
            _selectedShotIndex = _currentBundle.Shots.Count > 0 ? 0 : -1;
            RenderUiFromBundle();
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Load failed: {ex.Message}";
        }
    }

    private void RenderUiFromBundle()
    {
        if (_currentBundle is null) return;
        var p = _currentBundle.Project;
        MetaResolutionText.Text = $"{p.Width}×{p.Height}";
        MetaFpsText.Text = $"{p.Fps} FPS";

        var totalMs = Math.Max(_currentBundle.TotalDurationMs, _currentBundle.Shots.Sum(s => s.DurationMs));
        _updatingScrubber = true;
        PreviewScrubber.Maximum = Math.Max(1000, totalMs);
        PreviewScrubber.Value = Math.Min(_playheadMs, PreviewScrubber.Maximum);
        _updatingScrubber = false;

        UpdatePreviewShot();
        UpdateTimecodeText(totalMs);
        BuildTimeline();
        BuildStoryboardList();
    }

    private void UpdatePreviewShot()
    {
        if (_currentBundle is null || _selectedShotIndex < 0 || _selectedShotIndex >= _currentBundle.Shots.Count)
        {
            PreviewImage.Source = null;
            PreviewPlaceholder.Visibility = Visibility.Visible;
            CaptionOverlay.Visibility = Visibility.Collapsed;
            PreviewShotBadge.Text = "SHOT 0 / 0";
            return;
        }

        var shot = _currentBundle.Shots[_selectedShotIndex];
        PreviewShotBadge.Text = $"SHOT {_selectedShotIndex + 1} / {_currentBundle.Shots.Count} · {shot.Title}";
        MetaVoiceText.Text = string.IsNullOrWhiteSpace(shot.VoiceoverVoice)
            ? $"Voiceover: {_modelChoice.Voice}"
            : $"Voiceover: {shot.VoiceoverVoice}";
        MetaProviderText.Text = shot.ProviderUsed;

        var mediaUrl = _api.GetShotMediaUrl(_currentBundle.Project.Id, shot.Id);
        PreviewImage.Source = new BitmapImage(new Uri(mediaUrl));
        PreviewPlaceholder.Visibility = Visibility.Collapsed;

        var caption = string.IsNullOrWhiteSpace(shot.CaptionText) ? shot.Narration : shot.CaptionText;
        if (!string.IsNullOrWhiteSpace(caption))
        {
            CaptionOverlayText.Text = caption;
            CaptionOverlay.Visibility = Visibility.Visible;
        }
        else
        {
            CaptionOverlay.Visibility = Visibility.Collapsed;
        }
    }

    private void UpdateTimecodeText(long totalMs)
    {
        PreviewTimecodeText.Text = $"{FormatTimecode(_playheadMs)} / {FormatTimecode(totalMs)}";
        TimelineTimecodeText.Text = FormatTimecode(_playheadMs);
    }

    private static string FormatTimecode(long ms)
    {
        var ts = TimeSpan.FromMilliseconds(Math.Max(0, ms));
        return $"{(int)ts.TotalMinutes:D2}:{ts.Seconds:D2}.{ts.Milliseconds / 10:D2}";
    }

    private void BuildTimeline()
    {
        RulerCanvas.Children.Clear();
        VidTrackCanvas.Children.Clear();
        VoTrackCanvas.Children.Clear();
        BgmTrackCanvas.Children.Clear();

        if (_currentBundle is null) return;
        var shots = _currentBundle.Shots;
        var totalMs = Math.Max(1000, shots.Sum(s => Math.Max(500, s.DurationMs)));
        var pxPerSec = 36.0 * _timelineZoom;
        var totalWidth = Math.Max(640.0, totalMs / 1000.0 * pxPerSec + 40);
        TimelineCanvasHost.Width = totalWidth;

        // Time ruler
        var stepSec = _timelineZoom < 0.8 ? 10 : 5;
        for (var sec = 0; sec <= (int)Math.Ceiling(totalMs / 1000.0); sec += stepSec)
        {
            var x = sec * pxPerSec;
            var label = new TextBlock
            {
                Text = $"{sec}s",
                FontSize = 10,
                Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 100, 116, 139))
            };
            Canvas.SetLeft(label, x);
            Canvas.SetTop(label, 2);
            RulerCanvas.Children.Add(label);
        }

        double cursorX = 0;
        for (var i = 0; i < shots.Count; i++)
        {
            var idx = i;
            var shot = shots[i];
            var w = Math.Max(54, shot.DurationMs / 1000.0 * pxPerSec - 4);
            var isSelected = idx == _selectedShotIndex;

            var vidClip = new Border
            {
                Width = w,
                Height = 36,
                CornerRadius = new CornerRadius(6),
                Background = new SolidColorBrush(isSelected
                    ? ColorHelper.FromArgb(255, 37, 99, 235)
                    : ColorHelper.FromArgb(255, 29, 78, 137)),
                BorderBrush = new SolidColorBrush(isSelected
                    ? ColorHelper.FromArgb(255, 125, 211, 252)
                    : ColorHelper.FromArgb(255, 56, 189, 248)),
                BorderThickness = new Thickness(isSelected ? 2 : 1),
                Padding = new Thickness(8, 0, 8, 0),
                Child = new TextBlock
                {
                    Text = $"{i + 1}. {shot.Title}",
                    FontSize = 11,
                    Foreground = new SolidColorBrush(Colors.White),
                    VerticalAlignment = VerticalAlignment.Center,
                    TextTrimming = TextTrimming.CharacterEllipsis
                }
            };
            vidClip.Tapped += (_, _) => SelectShot(idx);
            Canvas.SetLeft(vidClip, cursorX);
            Canvas.SetTop(vidClip, 3);
            VidTrackCanvas.Children.Add(vidClip);

            if (!string.IsNullOrWhiteSpace(shot.VoiceoverPath) || !string.IsNullOrWhiteSpace(shot.VoiceoverUrl))
            {
                var voPanel = new Grid();
                voPanel.Children.Add(new TextBlock
                {
                    Text = $"VO · {(string.IsNullOrWhiteSpace(shot.VoiceoverVoice) ? "voice" : shot.VoiceoverVoice)}",
                    FontSize = 10,
                    Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 209, 250, 229)),
                    VerticalAlignment = VerticalAlignment.Top,
                    Margin = new Thickness(6, 3, 6, 0),
                    TextTrimming = TextTrimming.CharacterEllipsis
                });
                var wave = new Rectangle
                {
                    Height = 6,
                    RadiusX = 2,
                    RadiusY = 2,
                    Margin = new Thickness(6, 0, 6, 5),
                    VerticalAlignment = VerticalAlignment.Bottom,
                    Fill = new SolidColorBrush(ColorHelper.FromArgb(180, 110, 231, 183))
                };
                voPanel.Children.Add(wave);
                var voClip = new Border
                {
                    Width = w,
                    Height = 32,
                    CornerRadius = new CornerRadius(6),
                    Background = new SolidColorBrush(ColorHelper.FromArgb(255, 21, 128, 61)),
                    BorderBrush = new SolidColorBrush(ColorHelper.FromArgb(255, 52, 211, 153)),
                    BorderThickness = new Thickness(1),
                    Child = voPanel
                };
                voClip.Tapped += (_, _) => SelectShot(idx);
                Canvas.SetLeft(voClip, cursorX);
                Canvas.SetTop(voClip, 3);
                VoTrackCanvas.Children.Add(voClip);
            }

            cursorX += w + 4;
        }

        var bgmLabel = string.IsNullOrWhiteSpace(_currentBundle.Project.BgMusicPath)
            ? "BGM · (none assigned)"
            : $"BGM · {System.IO.Path.GetFileName(_currentBundle.Project.BgMusicPath)}";
        var bgmClip = new Border
        {
            Width = Math.Max(180, cursorX - 4),
            Height = 26,
            CornerRadius = new CornerRadius(6),
            Background = new SolidColorBrush(ColorHelper.FromArgb(255, 91, 33, 182)),
            BorderBrush = new SolidColorBrush(ColorHelper.FromArgb(255, 167, 139, 250)),
            BorderThickness = new Thickness(1),
            Padding = new Thickness(8, 0, 8, 0),
            Child = new TextBlock
            {
                Text = bgmLabel,
                FontSize = 10,
                Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 237, 233, 254)),
                VerticalAlignment = VerticalAlignment.Center
            }
        };
        Canvas.SetLeft(bgmClip, 0);
        Canvas.SetTop(bgmClip, 3);
        BgmTrackCanvas.Children.Add(bgmClip);

        UpdatePlayheadPosition(pxPerSec);
    }

    private void UpdatePlayheadPosition(double pxPerSec)
    {
        var x = _playheadMs / 1000.0 * pxPerSec;
        Canvas.SetLeft(PlayheadCap, x - 4);
        Canvas.SetLeft(PlayheadLine, x);
    }

    private void SelectShot(int idx)
    {
        if (_currentBundle is null || idx < 0 || idx >= _currentBundle.Shots.Count) return;
        _selectedShotIndex = idx;
        long startMs = 0;
        for (var i = 0; i < idx; i++) startMs += _currentBundle.Shots[i].DurationMs;
        _playheadMs = startMs;

        _updatingScrubber = true;
        PreviewScrubber.Value = _playheadMs;
        _updatingScrubber = false;

        UpdatePreviewShot();
        UpdateTimecodeText(_currentBundle.Shots.Sum(s => s.DurationMs));
        BuildTimeline();
        BuildStoryboardList();
    }

    private void BuildStoryboardList()
    {
        StoryboardListPanel.Children.Clear();
        if (_currentBundle is null)
        {
            StoryboardCountText.Text = "0 shots";
            return;
        }
        var shots = _currentBundle.Shots;
        StoryboardCountText.Text = $"{shots.Count} shot(s)";

        for (var i = 0; i < shots.Count; i++)
        {
            var idx = i;
            var shot = shots[i];
            var isSelected = idx == _selectedShotIndex;

            var card = new Border
            {
                Background = new SolidColorBrush(isSelected
                    ? ColorHelper.FromArgb(255, 29, 39, 56)
                    : ColorHelper.FromArgb(255, 24, 29, 38)),
                BorderBrush = new SolidColorBrush(isSelected
                    ? ColorHelper.FromArgb(255, 56, 189, 248)
                    : ColorHelper.FromArgb(255, 45, 53, 70)),
                BorderThickness = new Thickness(isSelected ? 1.5 : 1),
                CornerRadius = new CornerRadius(10),
                Padding = new Thickness(10)
            };
            card.Tapped += (_, _) => SelectShot(idx);

            var outer = new StackPanel { Spacing = 8 };
            var top = new Grid { ColumnSpacing = 8 };
            top.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(64) });
            top.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });

            var thumb = new Border
            {
                Width = 64,
                Height = 38,
                CornerRadius = new CornerRadius(6),
                Background = new SolidColorBrush(ColorHelper.FromArgb(255, 11, 14, 20)),
                Child = new Image
                {
                    Source = new BitmapImage(new Uri(_api.GetShotMediaUrl(_currentBundle.Project.Id, shot.Id))),
                    Stretch = Stretch.UniformToFill
                }
            };
            Grid.SetColumn(thumb, 0);
            top.Children.Add(thumb);

            var info = new StackPanel { Spacing = 2 };
            info.Children.Add(new TextBlock
            {
                Text = $"{i + 1}. {shot.Title}",
                FontSize = 12.5,
                FontWeight = Microsoft.UI.Text.FontWeights.SemiBold,
                Foreground = new SolidColorBrush(Colors.White),
                TextTrimming = TextTrimming.CharacterEllipsis
            });
            info.Children.Add(new TextBlock
            {
                Text = $"{shot.DurationMs / 1000.0:0.0}s · {shot.Transition} · {shot.Motion}",
                FontSize = 11,
                Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 148, 163, 184))
            });
            Grid.SetColumn(info, 1);
            top.Children.Add(info);
            outer.Children.Add(top);

            var actions = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4 };
            actions.Children.Add(MakeLockButton("VID", shot.LockVisual != 0, async () => await ToggleShotLockAsync(shot, visual: true)));
            actions.Children.Add(MakeLockButton("AUD", shot.LockAudio != 0, async () => await ToggleShotLockAsync(shot, visual: false)));

            var ttsBtn = MakeSmallAction("TTS", async () => await GenerateTtsAsync(shot));
            var takesBtn = MakeSmallAction("Takes", async () => await ShowTakesDialogAsync(shot));
            var upBtn = MakeSmallAction("↑", async () => await MoveShotAsync(idx, -1));
            var downBtn = MakeSmallAction("↓", async () => await MoveShotAsync(idx, 1));
            var delBtn = MakeSmallAction("Del", async () => await DeleteShotAsync(shot));

            actions.Children.Add(ttsBtn);
            actions.Children.Add(takesBtn);
            actions.Children.Add(upBtn);
            actions.Children.Add(downBtn);
            actions.Children.Add(delBtn);
            outer.Children.Add(actions);

            card.Child = outer;
            StoryboardListPanel.Children.Add(card);
        }
    }

    private static Button MakeLockButton(string label, bool locked, Func<Task> onClick)
    {
        var btn = new Button
        {
            Content = locked ? $"🔒 {label}" : label,
            FontSize = 10,
            Padding = new Thickness(7, 3, 7, 3),
            Background = new SolidColorBrush(locked
                ? ColorHelper.FromArgb(255, 29, 78, 216)
                : ColorHelper.FromArgb(255, 30, 38, 52)),
            Foreground = new SolidColorBrush(Colors.White),
            CornerRadius = new CornerRadius(5)
        };
        btn.Click += async (_, _) => await onClick();
        return btn;
    }

    private static Button MakeSmallAction(string label, Func<Task> onClick)
    {
        var btn = new Button
        {
            Content = label,
            FontSize = 10,
            Padding = new Thickness(6, 3, 6, 3),
            CornerRadius = new CornerRadius(5)
        };
        btn.Click += async (_, _) => await onClick();
        return btn;
    }

    private async Task ToggleShotLockAsync(ShotItem shot, bool visual)
    {
        if (_currentBundle is null) return;
        try
        {
            var req = UpdateShotReq.FromShot(shot);
            if (visual) req.LockVisual = shot.LockVisual == 0 ? 1 : 0;
            else req.LockAudio = shot.LockAudio == 0 ? 1 : 0;
            await _api.UpdateShotAsync(_currentBundle.Project.Id, shot.Id, req);
            await LoadProjectBundleAsync(_currentBundle.Project.Id);
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Lock update failed: {ex.Message}";
        }
    }

    private async Task MoveShotAsync(int idx, int delta)
    {
        if (_currentBundle is null) return;
        var target = idx + delta;
        if (target < 0 || target >= _currentBundle.Shots.Count) return;
        var ids = _currentBundle.Shots.Select(s => s.Id).ToList();
        (ids[idx], ids[target]) = (ids[target], ids[idx]);
        try
        {
            await _api.ReorderShotsAsync(_currentBundle.Project.Id, ids);
            await LoadProjectBundleAsync(_currentBundle.Project.Id);
            SelectShot(target);
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Reorder failed: {ex.Message}";
        }
    }

    private async Task GenerateTtsAsync(ShotItem shot)
    {
        if (_currentBundle is null) return;
        BackendStatusText.Text = $"Generating TTS for {shot.Title}...";
        try
        {
            await _api.GenerateShotTtsAsync(_currentBundle.Project.Id, shot.Id, new GenerateTtsReq
            {
                Provider = _modelChoice.VoiceProvider,
                Voice = _modelChoice.Voice,
                AutoFitDuration = true
            });
            await LoadProjectBundleAsync(_currentBundle.Project.Id);
            BackendStatusText.Text = $"TTS ready for {shot.Title}";
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"TTS failed: {ex.Message}";
        }
    }

    private async Task DeleteShotAsync(ShotItem shot)
    {
        if (_currentBundle is null) return;
        try
        {
            await _api.DeleteShotAsync(_currentBundle.Project.Id, shot.Id);
            await LoadProjectBundleAsync(_currentBundle.Project.Id);
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Delete shot failed: {ex.Message}";
        }
    }

    private async Task ShowTakesDialogAsync(ShotItem shot)
    {
        if (_currentBundle is null) return;
        List<ShotTake> takes;
        try
        {
            takes = await _api.GetShotTakesAsync(_currentBundle.Project.Id, shot.Id);
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Takes fetch failed: {ex.Message}";
            return;
        }

        var panel = new StackPanel { Spacing = 8, Width = 420 };
        if (takes.Count == 0)
        {
            panel.Children.Add(new TextBlock { Text = "No saved takes for this shot yet.", Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 148, 163, 184)) });
        }
        var dialog = new ContentDialog
        {
            Title = $"Takes · {shot.Title}",
            Content = new ScrollViewer { MaxHeight = 360, Content = panel },
            CloseButtonText = "Close",
            XamlRoot = RootGrid.XamlRoot
        };

        foreach (var take in takes)
        {
            var t = take;
            var row = new Border
            {
                Background = new SolidColorBrush(ColorHelper.FromArgb(255, 24, 29, 38)),
                BorderBrush = new SolidColorBrush(ColorHelper.FromArgb(255, 45, 53, 70)),
                BorderThickness = new Thickness(1),
                CornerRadius = new CornerRadius(8),
                Padding = new Thickness(10)
            };
            var grid = new Grid { ColumnSpacing = 8 };
            grid.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });
            grid.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
            grid.Children.Add(new StackPanel
            {
                Spacing = 2,
                Children =
                {
                    new TextBlock { Text = $"v{t.Version} · {t.Title}", FontWeight = Microsoft.UI.Text.FontWeights.SemiBold },
                    new TextBlock { Text = $"{t.DurationMs / 1000.0:0.0}s · {t.ProviderUsed}", FontSize = 11, Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 148, 163, 184)) },
                    new TextBlock { Text = t.Narration, FontSize = 11, TextWrapping = TextWrapping.Wrap, MaxLines = 2 }
                }
            });
            var restoreBtn = new Button { Content = "Restore", VerticalAlignment = VerticalAlignment.Center };
            restoreBtn.Click += async (_, _) =>
            {
                await _api.RestoreShotTakeAsync(_currentBundle.Project.Id, shot.Id, t.Id);
                dialog.Hide();
                await LoadProjectBundleAsync(_currentBundle.Project.Id);
            };
            Grid.SetColumn(restoreBtn, 1);
            grid.Children.Add(restoreBtn);
            row.Child = grid;
            panel.Children.Add(row);
        }

        await dialog.ShowAsync();
    }

    private async void AddShotButton_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is null) return;
        try
        {
            await _api.CreateShotAsync(_currentBundle.Project.Id, new CreateShotReq
            {
                Title = $"Shot {_currentBundle.Shots.Count + 1}",
                Narration = "New narration line.",
                DurationMs = 3500
            });
            await LoadProjectBundleAsync(_currentBundle.Project.Id);
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Add shot failed: {ex.Message}";
        }
    }

    private async void NewProjectButton_Click(object sender, RoutedEventArgs e)
    {
        var titleBox = new TextBox { Header = "Project Title", PlaceholderText = "Product Launch Reel" };
        var briefBox = new TextBox { Header = "Brief", AcceptsReturn = true, TextWrapping = TextWrapping.Wrap, Height = 80, PlaceholderText = "Describe your video..." };
        var dialog = new ContentDialog
        {
            Title = "New Sakuei Project",
            Content = new StackPanel { Spacing = 10, Width = 380, Children = { titleBox, briefBox } },
            PrimaryButtonText = "Create",
            CloseButtonText = "Cancel",
            DefaultButton = ContentDialogButton.Primary,
            XamlRoot = RootGrid.XamlRoot
        };

        if (await dialog.ShowAsync() == ContentDialogResult.Primary && !string.IsNullOrWhiteSpace(titleBox.Text))
        {
            try
            {
                var created = await _api.CreateProjectAsync(new CreateProjectReq
                {
                    Title = titleBox.Text.Trim(),
                    Brief = briefBox.Text.Trim(),
                    PipelineId = "explainer"
                });
                await ReloadProjectsAsync(created.Project.Id);
            }
            catch (Exception ex)
            {
                BackendStatusText.Text = $"Create failed: {ex.Message}";
            }
        }
    }

    private async void ExportFcpxmlButton_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is null) return;
        try
        {
            var xml = await _api.ExportFcpxmlAsync(_currentBundle.Project.Id);
            var picker = new FileSavePicker();
            InitializeWithWindow.Initialize(picker, WindowNative.GetWindowHandle(this));
            picker.SuggestedFileName = $"{_currentBundle.Project.Title.Replace(' ', '_')}.fcpxml";
            picker.FileTypeChoices.Add("Final Cut Pro XML", [".fcpxml"]);
            var file = await picker.PickSaveFileAsync();
            if (file is not null)
            {
                await File.WriteAllTextAsync(file.Path, xml);
                BackendStatusText.Text = $"Exported {file.Name}";
            }
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Export failed: {ex.Message}";
        }
    }

    private async void SettingsButton_Click(object sender, RoutedEventArgs e)
    {
        var dialog = new SettingsDialog(_api, _studioSettings, _mcpConfig)
        {
            XamlRoot = RootGrid.XamlRoot
        };
        await dialog.ShowAsync();
    }

    private async void ModelConfigCardButton_Click(object sender, RoutedEventArgs e)
    {
        var dialog = new ModelHarnessDialog(_api, _modelChoice, _studioSettings)
        {
            XamlRoot = RootGrid.XamlRoot
        };
        await dialog.ShowAsync();
        ModelSummaryText.Text = _modelChoice.SummaryLine;
    }

    private void ModeButton_Click(object sender, RoutedEventArgs e)
    {
        if (sender is not Button btn || btn.Tag is not string mode) return;
        _directorMode = mode;
        foreach (var b in new[] { ModeDirectionButton, ModeScriptButton, ModeStoryboardButton })
        {
            var active = string.Equals(b.Tag?.ToString(), mode, StringComparison.OrdinalIgnoreCase);
            b.Background = new SolidColorBrush(active
                ? ColorHelper.FromArgb(255, 37, 49, 69)
                : Colors.Transparent);
            b.Foreground = new SolidColorBrush(active
                ? ColorHelper.FromArgb(255, 125, 211, 252)
                : ColorHelper.FromArgb(255, 148, 163, 184));
        }
    }

    private async void SendDirectorButton_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is null) return;
        var prompt = DirectorPromptBox.Text.Trim();
        if (string.IsNullOrWhiteSpace(prompt)) prompt = _currentBundle.Project.Brief;
        if (string.IsNullOrWhiteSpace(prompt))
        {
            DirectorSummaryText.Text = "Enter a prompt for the AI Director first.";
            return;
        }

        SendDirectorButton.IsEnabled = false;
        BuildUpdateButton.IsEnabled = false;
        BuildButtonText.Text = "Directing...";
        DirectorModelBadge.Text = $"running {_modelChoice.ModelId}";

        try
        {
            var resp = await _api.DirectProjectAsync(_currentBundle.Project.Id, new DirectorReq
            {
                Mode = _directorMode,
                Prompt = prompt,
                Harness = _modelChoice.Harness,
                ModelId = _modelChoice.ModelId,
                ModelEndpoint = _modelChoice.Endpoint,
                ModelName = _modelChoice.ModelName,
                ApiKeyEnv = _modelChoice.ApiKeyEnv,
                Temperature = _modelChoice.Temperature,
                TimeoutS = _modelChoice.TimeoutS,
                HouseStyle = _studioSettings.HouseStyle,
                Attachments = [.. _attachments],
                Skills = [.. _selectedSkills],
                DryRun = ReviewDiffCheck.IsChecked == true,
                AutoVoice = _modelChoice.AutoVoice,
                VoiceProvider = _modelChoice.VoiceProvider,
                Voice = _modelChoice.Voice
            });

            _lastBatchId = resp.BatchId;
            DirectorModelBadge.Text = $"✓ {resp.UsedModel}";
            if (resp.DryRun && resp.Proposed.Count > 0)
            {
                DirectorSummaryText.Text = $"Review {resp.Proposed.Count} proposed shot(s) — uncheck any to skip:";
                ShowProposalDiff(resp.Proposed);
            }
            else
            {
                HideProposalDiff();
                DirectorSummaryText.Text = $"{resp.Summary}\nUpdated {resp.UpdatedShots} shot(s), skipped {resp.SkippedLocked} locked.";
                UndoBatchButton.Visibility = resp.BatchId > 0 ? Visibility.Visible : Visibility.Collapsed;
                _currentBundle = resp.Bundle;
                if (_selectedShotIndex >= _currentBundle.Shots.Count) _selectedShotIndex = _currentBundle.Shots.Count - 1;
                if (_selectedShotIndex < 0 && _currentBundle.Shots.Count > 0) _selectedShotIndex = 0;
                RenderUiFromBundle();
            }
        }
        catch (Exception ex)
        {
            DirectorModelBadge.Text = "error";
            DirectorSummaryText.Text = $"Direct failed: {ex.Message}";
        }
        finally
        {
            SendDirectorButton.IsEnabled = true;
            BuildUpdateButton.IsEnabled = true;
            BuildButtonText.Text = "Build / Update Video";
        }
    }

    private async void RenderMp4Button_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is null || _isRendering) return;
        _isRendering = true;
        RenderMp4Button.IsEnabled = false;
        RenderButtonText.Text = "Rendering 0%...";
        _renderPollTimer.Start();

        try
        {
            var job = await _api.RenderProjectAsync(_currentBundle.Project.Id, new RenderReq
            {
                ForceDraft = true,
                BurnCaptions = true,
                CaptionStyle = "ass"
            });
            BackendStatusText.Text = $"Rendered: {System.IO.Path.GetFileName(job.OutputPath)}";
            await LoadProjectBundleAsync(_currentBundle.Project.Id);
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Render failed: {ex.Message}";
        }
        finally
        {
            _renderPollTimer.Stop();
            _isRendering = false;
            RenderMp4Button.IsEnabled = true;
            RenderButtonText.Text = "Render MP4";
        }
    }

    private async void RenderPollTimer_Tick(object? sender, object e)
    {
        if (_currentBundle is null || !_isRendering) return;
        try
        {
            var prog = await _api.GetRenderProgressAsync(_currentBundle.Project.Id);
            RenderButtonText.Text = $"Rendering {prog.Percent}%...";
            BackendStatusText.Text = prog.Message;
        }
        catch
        {
            // Ignore transient poll errors during render.
        }
    }

    private async void AddFilesButton_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is null) return;
        var picker = new FileOpenPicker();
        InitializeWithWindow.Initialize(picker, WindowNative.GetWindowHandle(this));
        picker.FileTypeFilter.Add("*");
        var picked = await picker.PickMultipleFilesAsync();
        if (picked is null || picked.Count == 0) return;

        foreach (var file in picked)
        {
            try
            {
                var uploaded = await _api.UploadFileAsync(_currentBundle.Project.Id, file.Path);
                _files.Add(new LocalFileEntry
                {
                    FileName = file.Name,
                    FullPath = file.Path,
                    RemotePath = uploaded.Path,
                    MediaKind = uploaded.MediaKind,
                    SizeBytes = uploaded.SizeBytes
                });
            }
            catch (Exception ex)
            {
                BackendStatusText.Text = $"Upload failed ({file.Name}): {ex.Message}";
            }
        }
        RebuildFilesTray();
    }

    private void RebuildFilesTray()
    {
        FileChipsPanel.Children.Clear();
        FilesTabProjectButton.Content = $"Project Files ({_files.Count})";

        if (_filesTab == "library")
        {
            AddFilesButton.Visibility = Visibility.Collapsed;
            foreach (var lib in _libraryItems)
            {
                var item = lib;
                var chip = new Border
                {
                    CanDrag = true,
                    Background = new SolidColorBrush(ColorHelper.FromArgb(255, 24, 30, 44)),
                    BorderBrush = new SolidColorBrush(ColorHelper.FromArgb(255, 167, 139, 250)),
                    BorderThickness = new Thickness(1),
                    CornerRadius = new CornerRadius(8),
                    Padding = new Thickness(10, 6, 10, 6),
                    Child = new StackPanel
                    {
                        Orientation = Orientation.Horizontal,
                        Spacing = 6,
                        Children =
                        {
                            new FontIcon { Glyph = "\uE8B7", FontSize = 12, Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 196, 181, 253)) },
                            new TextBlock { Text = $"{item.Filename} ({item.ProjectTitle})", FontSize = 12, Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 226, 232, 240)) }
                        }
                    }
                };
                chip.DragStarting += (_, args) =>
                {
                    args.Data.SetText(item.Path);
                    args.Data.RequestedOperation = DataPackageOperation.Copy;
                };
                chip.DoubleTapped += (_, _) => AddAttachment(item.Path);
                FileChipsPanel.Children.Add(chip);
            }
            return;
        }

        AddFilesButton.Visibility = Visibility.Visible;
        foreach (var entry in _files)
        {
            var item = entry;
            var chip = new Border
            {
                CanDrag = true,
                Background = new SolidColorBrush(ColorHelper.FromArgb(255, 28, 34, 46)),
                BorderBrush = new SolidColorBrush(ColorHelper.FromArgb(255, 51, 65, 85)),
                BorderThickness = new Thickness(1),
                CornerRadius = new CornerRadius(8),
                Padding = new Thickness(10, 6, 10, 6),
                Child = new StackPanel
                {
                    Orientation = Orientation.Horizontal,
                    Spacing = 6,
                    Children =
                    {
                        new FontIcon { Glyph = "\uE8A5", FontSize = 12, Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 125, 211, 252)) },
                        new TextBlock { Text = item.FileName, FontSize = 12, Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 226, 232, 240)) }
                    }
                }
            };
            chip.DragStarting += (_, args) =>
            {
                args.Data.SetText(string.IsNullOrWhiteSpace(item.RemotePath) ? item.FileName : item.RemotePath);
                args.Data.RequestedOperation = DataPackageOperation.Copy;
            };
            chip.DoubleTapped += (_, _) => AddAttachment(string.IsNullOrWhiteSpace(item.RemotePath) ? item.FileName : item.RemotePath);
            FileChipsPanel.Children.Add(chip);
        }
    }

    private void PromptDropZone_DragOver(object sender, DragEventArgs e)
    {
        e.AcceptedOperation = DataPackageOperation.Copy;
        e.DragUIOverride.Caption = "Attach to AI Director";
    }

    private async void PromptDropZone_Drop(object sender, DragEventArgs e)
    {
        if (e.DataView.Contains(StandardDataFormats.Text))
        {
            var value = await e.DataView.GetTextAsync();
            AddAttachment(value);
        }
    }

    private void AddAttachment(string pathOrName)
    {
        if (string.IsNullOrWhiteSpace(pathOrName) || _attachments.Contains(pathOrName)) return;
        _attachments.Add(pathOrName);
        RebuildAttachmentsUi();
    }

    private void RebuildAttachmentsUi()
    {
        AttachmentsList.Items.Clear();
        foreach (var sk in _selectedSkills)
        {
            var slug = sk;
            var rm = new Button
            {
                Content = "×",
                FontSize = 10,
                Padding = new Thickness(4, 0, 4, 0),
                Background = new SolidColorBrush(Colors.Transparent),
                BorderThickness = new Thickness(0)
            };
            rm.Click += (_, _) =>
            {
                _selectedSkills.Remove(slug);
                RebuildAttachmentsUi();
            };
            AttachmentsList.Items.Add(new Border
            {
                Background = new SolidColorBrush(ColorHelper.FromArgb(255, 46, 16, 101)),
                BorderBrush = new SolidColorBrush(ColorHelper.FromArgb(255, 167, 139, 250)),
                BorderThickness = new Thickness(1),
                CornerRadius = new CornerRadius(10),
                Padding = new Thickness(8, 2, 4, 2),
                Child = new StackPanel
                {
                    Orientation = Orientation.Horizontal,
                    Spacing = 4,
                    Children =
                    {
                        new TextBlock { Text = $"/{slug}", FontSize = 11, Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 221, 214, 254)), VerticalAlignment = VerticalAlignment.Center },
                        rm
                    }
                }
            });
        }
        foreach (var att in _attachments)
        {
            var value = att;
            var removeBtn = new Button
            {
                Content = "×",
                FontSize = 10,
                Padding = new Thickness(4, 0, 4, 0),
                Background = new SolidColorBrush(Colors.Transparent),
                BorderThickness = new Thickness(0)
            };
            removeBtn.Click += (_, _) =>
            {
                _attachments.Remove(value);
                RebuildAttachmentsUi();
            };
            var pill = new Border
            {
                Background = new SolidColorBrush(ColorHelper.FromArgb(255, 30, 41, 59)),
                BorderBrush = new SolidColorBrush(ColorHelper.FromArgb(255, 56, 189, 248)),
                BorderThickness = new Thickness(1),
                CornerRadius = new CornerRadius(10),
                Padding = new Thickness(8, 2, 4, 2),
                Child = new StackPanel
                {
                    Orientation = Orientation.Horizontal,
                    Spacing = 4,
                    Children =
                    {
                        new TextBlock { Text = System.IO.Path.GetFileName(value), FontSize = 11, VerticalAlignment = VerticalAlignment.Center },
                        removeBtn
                    }
                }
            };
            AttachmentsList.Items.Add(pill);
        }
    }

    private void FilesCollapseButton_Click(object sender, RoutedEventArgs e)
    {
        _filesExpanded = !_filesExpanded;
        FilesTrayContent.Visibility = _filesExpanded ? Visibility.Visible : Visibility.Collapsed;
        FilesChevronIcon.Glyph = _filesExpanded ? "\uE70E" : "\uE70D";
    }

    private void TabDirectorButton_Click(object sender, RoutedEventArgs e)
    {
        DirectorPanel.Visibility = Visibility.Visible;
        StoryboardPanel.Visibility = Visibility.Collapsed;
        TabDirectorButton.Background = new SolidColorBrush(ColorHelper.FromArgb(255, 37, 49, 69));
        TabDirectorButton.Foreground = new SolidColorBrush(Colors.White);
        TabStoryboardButton.Background = new SolidColorBrush(Colors.Transparent);
        TabStoryboardButton.Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 148, 163, 184));
    }

    private void TabStoryboardButton_Click(object sender, RoutedEventArgs e)
    {
        DirectorPanel.Visibility = Visibility.Collapsed;
        StoryboardPanel.Visibility = Visibility.Visible;
        TabStoryboardButton.Background = new SolidColorBrush(ColorHelper.FromArgb(255, 37, 49, 69));
        TabStoryboardButton.Foreground = new SolidColorBrush(Colors.White);
        TabDirectorButton.Background = new SolidColorBrush(Colors.Transparent);
        TabDirectorButton.Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 148, 163, 184));
    }

    private void PlayPauseButton_Click(object sender, RoutedEventArgs e)
    {
        _isPlaying = !_isPlaying;
        PlayPauseIcon.Glyph = _isPlaying ? "\uE769" : "\uE768";
        if (_isPlaying) _playbackTimer.Start();
        else _playbackTimer.Stop();
    }

    private void PlaybackTimer_Tick(object? sender, object e)
    {
        if (_currentBundle is null || _currentBundle.Shots.Count == 0) return;
        var total = _currentBundle.Shots.Sum(s => s.DurationMs);
        _playheadMs += 50;
        if (_playheadMs >= total)
        {
            _playheadMs = 0;
            _isPlaying = false;
            _playbackTimer.Stop();
            PlayPauseIcon.Glyph = "\uE768";
        }
        SyncShotToPlayhead(total);
    }

    private void PreviewScrubber_ValueChanged(object sender, RangeBaseValueChangedEventArgs e)
    {
        if (_updatingScrubber || _currentBundle is null) return;
        _playheadMs = (long)e.NewValue;
        SyncShotToPlayhead(_currentBundle.Shots.Sum(s => s.DurationMs));
    }

    private void SyncShotToPlayhead(long totalMs)
    {
        if (_currentBundle is null) return;
        _updatingScrubber = true;
        PreviewScrubber.Value = Math.Min(_playheadMs, PreviewScrubber.Maximum);
        _updatingScrubber = false;

        long acc = 0;
        var targetIdx = _selectedShotIndex;
        for (var i = 0; i < _currentBundle.Shots.Count; i++)
        {
            acc += _currentBundle.Shots[i].DurationMs;
            if (_playheadMs < acc || i == _currentBundle.Shots.Count - 1)
            {
                targetIdx = i;
                break;
            }
        }
        if (targetIdx != _selectedShotIndex)
        {
            _selectedShotIndex = targetIdx;
            UpdatePreviewShot();
            BuildStoryboardList();
        }
        UpdateTimecodeText(totalMs);
        UpdatePlayheadPosition(36.0 * _timelineZoom);
    }

    private void SkipStartButton_Click(object sender, RoutedEventArgs e) => SelectShot(0);

    private void PrevShotButton_Click(object sender, RoutedEventArgs e) =>
        SelectShot(Math.Max(0, _selectedShotIndex - 1));

    private void NextShotButton_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is not null)
            SelectShot(Math.Min(_currentBundle.Shots.Count - 1, _selectedShotIndex + 1));
    }

    private void SkipEndButton_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is not null && _currentBundle.Shots.Count > 0)
            SelectShot(_currentBundle.Shots.Count - 1);
    }

    private void FullscreenButton_Click(object sender, RoutedEventArgs e)
    {
        PreviewRow.Height = PreviewRow.Height.Value > 2.0
            ? new GridLength(1.35, GridUnitType.Star)
            : new GridLength(2.6, GridUnitType.Star);
    }

    private void TimelineZoomSlider_ValueChanged(object sender, RangeBaseValueChangedEventArgs e)
    {
        if (RulerCanvas is null) return;
        _timelineZoom = e.NewValue;
        BuildTimeline();
    }

    private void PreviewSplitter_PointerPressed(object sender, PointerRoutedEventArgs e)
    {
        _isDraggingSplitter = true;
        _splitterStartY = e.GetCurrentPoint(RootGrid).Position.Y;
        _splitterStartHeight = PreviewRow.ActualHeight;
        PreviewSplitter.CapturePointer(e.Pointer);
    }

    private void PreviewSplitter_PointerMoved(object sender, PointerRoutedEventArgs e)
    {
        if (!_isDraggingSplitter) return;
        var dy = e.GetCurrentPoint(RootGrid).Position.Y - _splitterStartY;
        var next = Math.Clamp(_splitterStartHeight + dy, 180, 580);
        PreviewRow.Height = new GridLength(next, GridUnitType.Pixel);
    }

    private void PreviewSplitter_PointerReleased(object sender, PointerRoutedEventArgs e)
    {
        _isDraggingSplitter = false;
        PreviewSplitter.ReleasePointerCapture(e.Pointer);
    }

    private void WorkspaceModeButton_Click(object sender, RoutedEventArgs e)
    {
        if (sender is not Button btn || btn.Tag is not string mode) return;
        _proMode = mode == "pro";
        ProControlsBar.Visibility = _proMode ? Visibility.Visible : Visibility.Collapsed;
        SimpleModeButton.Background = new SolidColorBrush(_proMode ? Colors.Transparent : ColorHelper.FromArgb(255, 37, 49, 69));
        SimpleModeButton.Foreground = new SolidColorBrush(_proMode ? ColorHelper.FromArgb(255, 148, 163, 184) : Colors.White);
        ProModeButton.Background = new SolidColorBrush(_proMode ? ColorHelper.FromArgb(255, 37, 49, 69) : Colors.Transparent);
        ProModeButton.Foreground = new SolidColorBrush(_proMode ? Colors.White : ColorHelper.FromArgb(255, 148, 163, 184));
        if (_currentBundle is not null)
        {
            ProLufsText.Text = $"{_currentBundle.Project.LoudnormLufs} LUFS";
            BgmVolumeSlider.Value = _currentBundle.Project.BgMusicVolume;
        }
    }

    private async Task RefreshJobsAsync()
    {
        try
        {
            var jobs = await _api.GetJobsAsync();
            var active = jobs.Where(j => j.Percent < 100).ToList();
            if (active.Count > 0)
            {
                JobsPillText.Text = $"{active.Count} job(s)";
                JobsPillButton.Visibility = Visibility.Visible;
            }
            else
            {
                JobsPillButton.Visibility = Visibility.Collapsed;
            }
        }
        catch { }
    }

    private async void JobsPillButton_Click(object sender, RoutedEventArgs e)
    {
        try
        {
            var jobs = await _api.GetJobsAsync();
            var text = jobs.Count == 0
                ? "No active background jobs."
                : string.Join("\n", jobs.Select(j => $"{j.ProjectTitle}: {j.Percent}% ({j.Stage}) — {j.Message}"));
            var dlg = new ContentDialog
            {
                Title = "Background Jobs",
                Content = new TextBlock { Text = text, TextWrapping = TextWrapping.Wrap },
                CloseButtonText = "Close",
                XamlRoot = RootGrid.XamlRoot
            };
            await dlg.ShowAsync();
        }
        catch { }
    }

    private void SkillPickerButton_Click(object sender, RoutedEventArgs e) => ShowSkillFlyout();

    private void DirectorPromptBox_TextChanged(object sender, TextChangedEventArgs e)
    {
        if (DirectorPromptBox.Text == "/")
        {
            ShowSkillFlyout();
        }
    }

    private void ShowSkillFlyout()
    {
        var flyout = new MenuFlyout();
        if (_availableSkills.Count == 0)
        {
            flyout.Items.Add(new MenuFlyoutItem { Text = "No skills loaded", IsEnabled = false });
        }
        else
        {
            foreach (var sk in _availableSkills)
            {
                var slug = sk.Slug;
                var item = new MenuFlyoutItem { Text = $"/{slug} — {sk.Name}" };
                item.Click += (_, _) =>
                {
                    if (!_selectedSkills.Contains(slug))
                    {
                        _selectedSkills.Add(slug);
                        RebuildAttachmentsUi();
                    }
                    if (DirectorPromptBox.Text == "/") DirectorPromptBox.Text = "";
                };
                flyout.Items.Add(item);
            }
        }
        flyout.ShowAt(SkillPickerButton);
    }

    private void ShowProposalDiff(List<ScriptSceneSpec> proposed)
    {
        ProposalDiffPanel.Children.Clear();
        _proposalChecks.Clear();
        for (var i = 0; i < proposed.Count; i++)
        {
            var sc = proposed[i];
            var cb = new CheckBox
            {
                IsChecked = true,
                Tag = i,
                Content = new StackPanel
                {
                    Spacing = 1,
                    Children =
                    {
                        new TextBlock { Text = $"{i + 1}. {sc.Title} ({sc.DurationMs / 1000.0:0.0}s · {sc.Transition})", FontSize = 12, FontWeight = Microsoft.UI.Text.FontWeights.SemiBold, TextWrapping = TextWrapping.Wrap },
                        new TextBlock { Text = sc.Voiceover, FontSize = 11, Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 148, 163, 184)), TextWrapping = TextWrapping.Wrap, MaxLines = 2 }
                    }
                }
            };
            _proposalChecks.Add(cb);
            ProposalDiffPanel.Children.Add(cb);
        }
        ProposalDiffPanel.Visibility = Visibility.Visible;
        ProposalActionsPanel.Visibility = Visibility.Visible;
        UndoBatchButton.Visibility = Visibility.Collapsed;
    }

    private void HideProposalDiff()
    {
        ProposalDiffPanel.Children.Clear();
        _proposalChecks.Clear();
        ProposalDiffPanel.Visibility = Visibility.Collapsed;
        ProposalActionsPanel.Visibility = Visibility.Collapsed;
    }

    private async void ApplySelectedButton_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is null || _lastBatchId <= 0) return;
        var selected = _proposalChecks.Where(c => c.IsChecked == true).Select(c => (int)c.Tag).ToList();
        if (selected.Count == 0) return;
        ApplySelectedButton.IsEnabled = false;
        try
        {
            var resp = await _api.ApplyDirectorBatchAsync(_currentBundle.Project.Id, new ApplyDirectorBatchReq
            {
                BatchId = _lastBatchId,
                SelectedIndices = selected,
                AutoVoice = _modelChoice.AutoVoice,
                VoiceProvider = _modelChoice.VoiceProvider,
                Voice = _modelChoice.Voice
            });
            HideProposalDiff();
            DirectorSummaryText.Text = resp.Summary;
            UndoBatchButton.Visibility = Visibility.Visible;
            _currentBundle = resp.Bundle;
            RenderUiFromBundle();
        }
        catch (Exception ex)
        {
            DirectorSummaryText.Text = $"Apply failed: {ex.Message}";
        }
        finally
        {
            ApplySelectedButton.IsEnabled = true;
        }
    }

    private async void UndoBatchButton_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is null) return;
        try
        {
            _currentBundle = await _api.UndoDirectorBatchAsync(_currentBundle.Project.Id, _lastBatchId);
            UndoBatchButton.Visibility = Visibility.Collapsed;
            DirectorSummaryText.Text = "Reverted last batch.";
            RenderUiFromBundle();
        }
        catch (Exception ex)
        {
            DirectorSummaryText.Text = $"Undo failed: {ex.Message}";
        }
    }

    private async void FilesTabButton_Click(object sender, RoutedEventArgs e)
    {
        if (sender is not Button btn || btn.Tag is not string tab) return;
        _filesTab = tab;
        var isLib = tab == "library";
        LibrarySearchBox.Visibility = isLib ? Visibility.Visible : Visibility.Collapsed;
        FilesTabProjectButton.Background = new SolidColorBrush(isLib ? Colors.Transparent : ColorHelper.FromArgb(255, 37, 49, 69));
        FilesTabProjectButton.Foreground = new SolidColorBrush(isLib ? ColorHelper.FromArgb(255, 148, 163, 184) : Colors.White);
        FilesTabLibraryButton.Background = new SolidColorBrush(isLib ? ColorHelper.FromArgb(255, 37, 49, 69) : Colors.Transparent);
        FilesTabLibraryButton.Foreground = new SolidColorBrush(isLib ? Colors.White : ColorHelper.FromArgb(255, 148, 163, 184));
        if (isLib) await RefreshMediaLibraryAsync(LibrarySearchBox.Text.Trim());
        RebuildFilesTray();
    }

    private async void LibrarySearchBox_KeyDown(object sender, KeyRoutedEventArgs e)
    {
        if (e.Key == Windows.System.VirtualKey.Enter)
        {
            await RefreshMediaLibraryAsync(LibrarySearchBox.Text.Trim());
            RebuildFilesTray();
        }
    }

    private async Task RefreshMediaLibraryAsync(string q)
    {
        try
        {
            var items = await _api.SearchMediaLibraryAsync(q);
            _libraryItems.Clear();
            _libraryItems.AddRange(items);
        }
        catch { }
    }

    private async void TranscriptButton_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is null) return;
        List<TranscriptSegment> segs;
        try
        {
            segs = await _api.GetTranscriptAsync(_currentBundle.Project.Id);
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Transcript error: {ex.Message}";
            return;
        }

        var panel = new StackPanel { Spacing = 8, Width = 440 };
        var checks = new List<CheckBox>();
        foreach (var seg in segs)
        {
            var cb = new CheckBox
            {
                Tag = seg.ShotId,
                Content = new TextBlock
                {
                    Text = $"[{FormatTimecode(seg.StartMs)}] {seg.Title}: {seg.Text}",
                    TextWrapping = TextWrapping.Wrap,
                    FontSize = 12
                }
            };
            checks.Add(cb);
            panel.Children.Add(cb);
        }
        var stripFillers = new CheckBox { Content = "Strip filler words (um, uh, er, ah, you know)", IsChecked = true };
        panel.Children.Add(stripFillers);

        var dlg = new ContentDialog
        {
            Title = "Transcript Editor (check lines to remove)",
            Content = new ScrollViewer { MaxHeight = 380, Content = panel },
            PrimaryButtonText = "Apply Cut",
            CloseButtonText = "Cancel",
            XamlRoot = RootGrid.XamlRoot
        };
        if (await dlg.ShowAsync() == ContentDialogResult.Primary)
        {
            var removeIds = checks.Where(c => c.IsChecked == true).Select(c => (long)c.Tag).ToList();
            _currentBundle = await _api.EditTranscriptAsync(_currentBundle.Project.Id, new TranscriptEditReq
            {
                RemoveShotIds = removeIds,
                StripFillers = stripFillers.IsChecked == true
            });
            RenderUiFromBundle();
            BackendStatusText.Text = "Transcript cut applied";
        }
    }

    private async void TrimSilenceButton_Click(object sender, RoutedEventArgs e)
    {
        if (_currentBundle is null || _selectedShotIndex < 0 || _selectedShotIndex >= _currentBundle.Shots.Count) return;
        var shot = _currentBundle.Shots[_selectedShotIndex];
        try
        {
            await _api.TrimShotSilenceAsync(_currentBundle.Project.Id, shot.Id);
            await LoadProjectBundleAsync(_currentBundle.Project.Id);
            BackendStatusText.Text = $"Trimmed silence: {shot.Title}";
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Trim failed: {ex.Message}";
        }
    }

    private async void RecScreenButton_Click(object sender, RoutedEventArgs e) => await ToggleRecordingAsync("screen");
    private async void RecMicButton_Click(object sender, RoutedEventArgs e) => await ToggleRecordingAsync("mic");

    private async Task ToggleRecordingAsync(string kind)
    {
        if (_currentBundle is null) return;
        if (_recProcess is not null)
        {
            try
            {
                if (!_recProcess.HasExited)
                {
                    await _recProcess.StandardInput.WriteLineAsync("q");
                    _recProcess.WaitForExit(4000);
                }
            }
            catch { try { _recProcess.Kill(); } catch { } }
            _recProcess.Dispose();
            _recProcess = null;
            RecScreenButton.Content = "● Rec Screen";
            RecMicButton.Content = "● Mic";
            if (!string.IsNullOrWhiteSpace(_recTempPath) && File.Exists(_recTempPath))
            {
                try
                {
                    var uploaded = await _api.UploadFileAsync(_currentBundle.Project.Id, _recTempPath);
                    _files.Add(new LocalFileEntry
                    {
                        FileName = System.IO.Path.GetFileName(_recTempPath),
                        FullPath = _recTempPath,
                        RemotePath = uploaded.Path,
                        MediaKind = uploaded.MediaKind,
                        SizeBytes = uploaded.SizeBytes
                    });
                    RebuildFilesTray();
                    BackendStatusText.Text = $"Captured {_recKind} uploaded";
                }
                catch (Exception ex)
                {
                    BackendStatusText.Text = $"Capture upload failed: {ex.Message}";
                }
            }
            _recTempPath = null;
            return;
        }

        _recKind = kind;
        var ext = kind == "screen" ? "mp4" : "wav";
        _recTempPath = System.IO.Path.Combine(System.IO.Path.GetTempPath(), $"sakuei_{kind}_{DateTimeOffset.UtcNow.ToUnixTimeMilliseconds()}.{ext}");
        var args = kind == "screen"
            ? $"-y -f gdigrab -framerate 30 -i desktop -c:v libx264 -preset ultrafast -pix_fmt yuv420p \"{_recTempPath}\""
            : $"-y -f dshow -i audio=\"Microphone\" \"{_recTempPath}\"";
        try
        {
            _recProcess = System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo
            {
                FileName = "ffmpeg",
                Arguments = args,
                RedirectStandardInput = true,
                CreateNoWindow = true,
                UseShellExecute = false
            });
            if (kind == "screen") RecScreenButton.Content = "■ Stop";
            else RecMicButton.Content = "■ Stop";
            BackendStatusText.Text = $"Recording {kind}...";
        }
        catch (Exception ex)
        {
            BackendStatusText.Text = $"Record start failed: {ex.Message}";
            _recTempPath = null;
        }
    }
}
