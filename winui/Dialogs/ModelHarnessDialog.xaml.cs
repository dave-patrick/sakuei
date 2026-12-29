using System.Text.Json.Nodes;
using Microsoft.UI;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Sakuei.WinUI.Models;
using Sakuei.WinUI.Services;

namespace Sakuei.WinUI.Dialogs;

public sealed partial class ModelHarnessDialog : ContentDialog
{
    private readonly SakueiApiClient _api;
    private readonly DirectorModelChoice _choice;
    private readonly StudioSettingsWrapper _settings;

    public ModelHarnessDialog(SakueiApiClient api, DirectorModelChoice choice, StudioSettingsWrapper settings)
    {
        InitializeComponent();
        _api = api;
        _choice = choice;
        _settings = settings;

        SelectByTag(HarnessCombo, _choice.Harness);
        SelectByTag(ProviderCombo, _choice.ModelId);
        EndpointBox.Text = _choice.Endpoint;
        ModelNameCombo.Text = _choice.ModelName;
        ApiKeyEnvBox.Text = _choice.ApiKeyEnv;
        TempBox.Value = _choice.Temperature;
        TimeoutBox.Value = _choice.TimeoutS;
        AutoVoiceToggle.IsOn = _choice.AutoVoice;
        SelectByTag(VoiceProviderCombo, _choice.VoiceProvider);
        VoiceBox.Text = _choice.Voice;

        PrimaryButtonClick += OnPrimaryButtonClick;
    }

    private static void SelectByTag(ComboBox combo, string tag)
    {
        foreach (var item in combo.Items)
        {
            if (item is ComboBoxItem cbi && string.Equals(cbi.Tag?.ToString(), tag, StringComparison.OrdinalIgnoreCase))
            {
                combo.SelectedItem = cbi;
                return;
            }
        }
        if (combo.Items.Count > 0) combo.SelectedIndex = 0;
    }

    private static string SelectedTag(ComboBox combo, string fallback) =>
        (combo.SelectedItem as ComboBoxItem)?.Tag?.ToString() ?? fallback;

    private DirectorReq BuildProbeRequest() => new()
    {
        Harness = SelectedTag(HarnessCombo, "none"),
        ModelId = SelectedTag(ProviderCombo, "h66"),
        ModelEndpoint = EndpointBox.Text.Trim(),
        ModelName = ModelNameCombo.Text.Trim(),
        ApiKeyEnv = ApiKeyEnvBox.Text.Trim(),
        Temperature = double.IsNaN(TempBox.Value) ? 0.4 : TempBox.Value,
        TimeoutS = double.IsNaN(TimeoutBox.Value) ? 120 : (int)TimeoutBox.Value
    };

    private void ProviderCombo_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        var id = SelectedTag(ProviderCombo, "h66");
        if (string.IsNullOrWhiteSpace(EndpointBox.Text) || e.RemovedItems.Count > 0)
        {
            EndpointBox.Text = id switch
            {
                "h66" => "http://100.112.198.119:8090/v1/chat/completions",
                "ollama" => "http://127.0.0.1:11434/v1/chat/completions",
                "gemini" => "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
                "openrouter" => "https://openrouter.ai/api/v1/chat/completions",
                _ => EndpointBox.Text
            };
        }
        if (e.RemovedItems.Count > 0)
        {
            ModelNameCombo.Text = id switch
            {
                "h66" => "qwen4:35b-a3b",
                "ollama" => "qwen3:8b",
                "gemini" => "gemini-2.5-flash",
                "openrouter" => "google/gemini-2.5-flash",
                _ => ModelNameCombo.Text
            };
        }
    }

    private async void DiscoverButton_Click(object sender, RoutedEventArgs e)
    {
        DiscoverButton.IsEnabled = false;
        TestStatusText.Text = "Querying /api/studio/list-models...";
        TestStatusText.Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 148, 163, 184));
        try
        {
            var resp = await _api.ListModelsAsync(BuildProbeRequest());
            if (resp.Ok && resp.Models.Count > 0)
            {
                ModelNameCombo.Items.Clear();
                foreach (var m in resp.Models)
                    ModelNameCombo.Items.Add(m);
                if (string.IsNullOrWhiteSpace(ModelNameCombo.Text))
                    ModelNameCombo.Text = resp.Models[0];
                TestStatusText.Text = $"Found {resp.Models.Count} model(s).";
                TestStatusText.Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 52, 211, 153));
            }
            else
            {
                TestStatusText.Text = string.IsNullOrWhiteSpace(resp.Message) ? "No models returned." : resp.Message;
                TestStatusText.Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 251, 191, 36));
            }
        }
        catch (Exception ex)
        {
            TestStatusText.Text = ex.Message;
            TestStatusText.Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 248, 113, 113));
        }
        finally
        {
            DiscoverButton.IsEnabled = true;
        }
    }

    private async void TestButton_Click(object sender, RoutedEventArgs e)
    {
        TestButton.IsEnabled = false;
        TestStatusText.Text = "Testing connection...";
        TestStatusText.Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 148, 163, 184));
        try
        {
            var resp = await _api.TestModelAsync(BuildProbeRequest());
            TestStatusText.Text = resp.Message;
            TestStatusText.Foreground = new SolidColorBrush(resp.Ok
                ? ColorHelper.FromArgb(255, 52, 211, 153)
                : ColorHelper.FromArgb(255, 248, 113, 113));
        }
        catch (Exception ex)
        {
            TestStatusText.Text = ex.Message;
            TestStatusText.Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 248, 113, 113));
        }
        finally
        {
            TestButton.IsEnabled = true;
        }
    }

    private async void OnPrimaryButtonClick(ContentDialog sender, ContentDialogButtonClickEventArgs args)
    {
        var deferral = args.GetDeferral();
        try
        {
            _choice.Harness = SelectedTag(HarnessCombo, "none");
            _choice.ModelId = SelectedTag(ProviderCombo, "h66");
            _choice.Endpoint = EndpointBox.Text.Trim();
            _choice.ModelName = ModelNameCombo.Text.Trim();
            _choice.ApiKeyEnv = ApiKeyEnvBox.Text.Trim();
            _choice.Temperature = double.IsNaN(TempBox.Value) ? 0.4 : TempBox.Value;
            _choice.TimeoutS = double.IsNaN(TimeoutBox.Value) ? 120 : (int)TimeoutBox.Value;
            _choice.AutoVoice = AutoVoiceToggle.IsOn;
            _choice.VoiceProvider = SelectedTag(VoiceProviderCombo, "espeak-ng");
            _choice.Voice = string.IsNullOrWhiteSpace(VoiceBox.Text) ? "en-us" : VoiceBox.Text.Trim();

            if (_settings.Raw["catalog"] is JsonObject cat && cat["models"] is JsonArray models)
            {
                foreach (var item in models)
                {
                    if (item is JsonObject obj && string.Equals(obj["id"]?.GetValue<string>(), _choice.ModelId, StringComparison.OrdinalIgnoreCase))
                    {
                        obj["endpoint"] = _choice.Endpoint;
                        obj["model_name"] = _choice.ModelName;
                        obj["api_key_env"] = _choice.ApiKeyEnv;
                        obj["temperature"] = _choice.Temperature;
                        obj["timeout_s"] = _choice.TimeoutS;
                        break;
                    }
                }
            }
            await _api.SaveStudioSettingsAsync(_settings);
        }
        catch (Exception ex)
        {
            TestStatusText.Text = $"Save failed: {ex.Message}";
            TestStatusText.Foreground = new SolidColorBrush(ColorHelper.FromArgb(255, 248, 113, 113));
            args.Cancel = true;
        }
        finally
        {
            deferral.Complete();
        }
    }
}
