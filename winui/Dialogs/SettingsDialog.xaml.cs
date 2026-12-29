using Microsoft.UI.Xaml.Controls;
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
