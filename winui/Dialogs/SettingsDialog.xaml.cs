using Microsoft.UI;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Sakuei.WinUI.Models;
using Sakuei.WinUI.Services;

namespace Sakuei.WinUI.Dialogs;

public sealed partial class SettingsDialog : ContentDialog
{
    private readonly SakueiApiClient _api;
    private readonly StudioSettingsWrapper _settings;
    private readonly McpConfig _mcpConfig;

    public SettingsDialog(SakueiApiClient api, StudioSettingsWrapper settings, McpConfig mcpConfig)
    {
        InitializeComponent();
        _api = api;
        _settings = settings;
        _mcpConfig = mcpConfig;

        HouseStyleBox.Text = settings.HouseStyle;
        OutDirBox.Text = settings.OutDir;
        OutFormatBox.Text = settings.OutFormat;

        foreach (var item in PolicyCombo.Items)
        {
            if (item is ComboBoxItem cbi && string.Equals(cbi.Tag?.ToString(), mcpConfig.PolicyMode, StringComparison.OrdinalIgnoreCase))
            {
                PolicyCombo.SelectedItem = cbi;
                break;
            }
        }
        if (PolicyCombo.SelectedIndex < 0) PolicyCombo.SelectedIndex = 0;

        AllowCloudToggle.IsOn = mcpConfig.AllowCloudProviders != 0;
        AllowDestructiveToggle.IsOn = mcpConfig.AllowDestructive != 0;
        DefaultTtsProviderBox.Text = mcpConfig.DefaultTtsProvider;
        DefaultTtsVoiceBox.Text = mcpConfig.DefaultTtsVoice;
        DefaultMediaProviderBox.Text = mcpConfig.DefaultMediaProvider;
        DefaultStockProviderBox.Text = mcpConfig.DefaultStockProvider;

        PrimaryButtonClick += OnPrimaryButtonClick;
        Loaded += async (_, _) => await LoadExtrasAsync();
    }

    private async Task LoadExtrasAsync()
    {
        try
        {
            var sig = await _api.GetSignatureAsync();
            SignatureSummaryText.Text = sig.ApprovedCount > 0
                ? $"Learned from {sig.ApprovedCount} approved batch(es): transition={sig.PreferredTransition}, motion={sig.PreferredMotion}, avg={sig.AvgDurationMs}ms, voice={sig.PreferredVoice}."
                : "No approved edits learned yet (default: cut / zoom_in / 3500ms).";
        }
        catch { }

        try
        {
            var models = await _api.GetLocalModelsAsync();
            LocalModelsPanel.Children.Clear();
            foreach (var m in models)
            {
                var row = new Grid { ColumnSpacing = 8 };
                row.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });
                row.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });
                row.Children.Add(new TextBlock
                {
                    Text = $"{m.Name} ({m.Kind}) — {m.Detail}",
                    FontSize = 11.5,
                    Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 203, 213, 225))
                });
                var badge = new TextBlock
                {
                    Text = m.Available ? "READY" : "MISSING",
                    FontSize = 10.5,
                    Foreground = new SolidColorBrush(m.Available
                        ? ColorHelper.FromArgb(255, 52, 211, 153)
                        : ColorHelper.FromArgb(255, 148, 163, 184))
                };
                Grid.SetColumn(badge, 1);
                row.Children.Add(badge);
                LocalModelsPanel.Children.Add(row);
            }
        }
        catch { }
    }

    private async void ResetSignatureButton_Click(object sender, RoutedEventArgs e)
    {
        try
        {
            await _api.ResetSignatureAsync();
            SignatureSummaryText.Text = "Signature reset to defaults.";
        }
        catch (Exception ex)
        {
            StatusText.Text = $"Reset failed: {ex.Message}";
        }
    }

    private async void OnPrimaryButtonClick(ContentDialog sender, ContentDialogButtonClickEventArgs args)
    {
        var deferral = args.GetDeferral();
        try
        {
            _settings.HouseStyle = HouseStyleBox.Text.Trim();
            _settings.OutDir = OutDirBox.Text.Trim();
            _settings.OutFormat = OutFormatBox.Text.Trim();
            await _api.SaveStudioSettingsAsync(_settings);

            _mcpConfig.PolicyMode = (PolicyCombo.SelectedItem as ComboBoxItem)?.Tag?.ToString() ?? "auto";
            _mcpConfig.AllowCloudProviders = AllowCloudToggle.IsOn ? 1 : 0;
            _mcpConfig.AllowDestructive = AllowDestructiveToggle.IsOn ? 1 : 0;
            _mcpConfig.DefaultTtsProvider = DefaultTtsProviderBox.Text.Trim();
            _mcpConfig.DefaultTtsVoice = DefaultTtsVoiceBox.Text.Trim();
            _mcpConfig.DefaultMediaProvider = DefaultMediaProviderBox.Text.Trim();
            _mcpConfig.DefaultStockProvider = DefaultStockProviderBox.Text.Trim();
            await _api.SaveMcpConfigAsync(_mcpConfig);
        }
        catch (Exception ex)
        {
            StatusText.Text = $"Save failed: {ex.Message}";
            args.Cancel = true;
        }
        finally
        {
            deferral.Complete();
        }
    }
}
