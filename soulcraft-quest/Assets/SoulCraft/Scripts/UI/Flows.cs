using System;
using System.Threading;
using UnityEngine;
using UnityEngine.UI;

namespace SoulCraft
{
    /// <summary>Sign-in dialogs (Microsoft device code, or demo) and what happens after.</summary>
    public static class SignInFlow
    {
        static CancellationTokenSource cts;

        public static void Start()
        {
            if (AuthConfig.IsConfigured) MicrosoftDialog();
            else DemoDialog();
        }

        static async void MicrosoftDialog()
        {
            cts?.Cancel();
            cts = new CancellationTokenSource();
            var token = cts.Token;
            Text code = null, hint = null;
            var h = Dialog.Custom("Sign in with Microsoft", "Getting a sign-in code…", body =>
            {
                var box = UI.Panel(body, ThemeRole.Panel2, 1f, 1f, "Code");
                box.Size(-1, 120);
                code = UI.Label(box.transform, "· · · ·", 64, ThemeRole.Accent, TextAnchor.MiddleCenter, FontStyle.Bold);
                code.rectTransform.Fill();
                hint = UI.Label(body, "", 19, ThemeRole.Muted);
                hint.Size(-1, 60);
            }, ("Cancel", BtnKind.Ghost, () => { cts.Cancel(); }));
            try
            {
                await AccountService.SignInWithDeviceCode(info =>
                {
                    if (h.message) h.message.text = "On your phone or computer, go to:";
                    code.text = info.userCode;
                    hint.text = $"<b>{info.verificationUri}</b>  and enter the code above.\nWaiting for you to finish…";
                }, token);
                h.Close();
            }
            catch (OperationCanceledException) { h.Close(); }
            catch (Exception e)
            {
                h.Close();
                Dialog.Show("Couldn't sign in", e.Message, ("OK", BtnKind.Primary, null));
            }
        }

        static void DemoDialog()
        {
            string name = "SoulWalker";
            Dialog.Handle h = null;
            h = Dialog.Custom("Sign in",
                "Microsoft sign-in isn't set up in this build yet (it needs an Azure app id, see the README). You can try the launcher with a demo account: it unlocks everything except downloading and launching the game.",
                body =>
                {
                    UI.Label(body, "Demo name", 18, ThemeRole.Muted).Size(-1, 24);
                    UI.TextBox(body, "Your name", name, v => name = v, -1);
                },
                ("Cancel", BtnKind.Ghost, null),
                ("Use demo account", BtnKind.Primary, () => { h.Close(); AccountService.SignInDemo(name); }));
        }

        public static void SignOut()
        {
            Party.Service.Leave();
            AccountService.SignOut();
        }

        /// <summary>Wires account events to the backdrop story and UI.</summary>
        public static void Hook()
        {
            bool restoring = true;
            AccountService.SignedInEvent += async p =>
            {
                bool instant = restoring;
                LauncherUI.Instance.RefreshAccount();
                LauncherUI.Instance.RefreshCurrent();
                if (!instant) Toast.Show($"Welcome, {p.name}", ThemeRole.Success);
                var bd = BackdropDirector.Instance;
                if (bd == null) return;
                bd.SetAvatarSkin(null, false);
                bd.PlaySignIn(instant);
                if (!string.IsNullOrEmpty(p.skinUrl))
                {
                    var skin = await SkinService.FromUrl(p.skinUrl, p.slim);
                    if (skin.HasValue) bd.SetAvatarSkin(skin.Value.texture, skin.Value.slim);
                }
            };
            AccountService.SignedOutEvent += () =>
            {
                LauncherUI.Instance.RefreshAccount();
                LauncherUI.Instance.RefreshCurrent();
                Toast.Show("Signed out");
                BackdropDirector.Instance?.ClearParty();
                BackdropDirector.Instance?.PlaySignOut();
            };
            Restore();

            async void Restore()
            {
                await AccountService.TryRestore();
                restoring = false;
            }
        }
    }

    /// <summary>PLAY: sign-in check → download/verify files → mods → hand off to the game runtime.</summary>
    public static class LaunchFlow
    {
        static bool running;

        public static async void Play(GameInstance inst)
        {
            if (running) return;
            if (!AccountService.SignedIn) { SignInFlow.Start(); return; }
            if (AccountService.IsDemo)
            {
                Dialog.Show("Microsoft account needed", "Demo accounts can explore the launcher, but downloading the game requires signing in with the Microsoft account that owns Minecraft: Java Edition.",
                    ("OK", BtnKind.Primary, null));
                return;
            }
            running = true;
            inst.lastPlayedUnix = DateTimeOffset.UtcNow.ToUnixTimeSeconds();
            try
            {
                var spec = await GameInstaller.Install(inst, (status, p) => Pages.SetProgress(status, p));
                Pages.SetProgress("Ready to play", 1f);
                if (!GameRuntime.Current.IsAvailable)
                {
                    Dialog.Show("Game files ready",
                        $"{inst.name} ({inst.version} {inst.loader}) is downloaded and verified. This preview build doesn't include the VR game runtime yet, so the game can't start on the headset.",
                        ("OK", BtnKind.Primary, null));
                }
                else await GameRuntime.Current.Launch(spec);
            }
            catch (Exception e)
            {
                Pages.SetProgress(null, -1f);
                Dialog.Show("Couldn't start the game", e.Message, ("OK", BtnKind.Primary, null));
            }
            finally
            {
                running = false;
                Pages.SetProgress(null, -1f);
                LauncherUI.Instance.RefreshCurrent();
            }
        }
    }
}
