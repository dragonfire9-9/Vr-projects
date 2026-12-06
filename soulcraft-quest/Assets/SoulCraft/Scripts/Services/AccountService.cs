using System;
using System.Collections.Generic;
using System.Threading;
using System.Threading.Tasks;
using UnityEngine;

namespace SoulCraft
{
    /// <summary>
    /// Microsoft → Xbox Live → Minecraft sign-in using the OAuth *device code* flow,
    /// which suits VR: the headset shows a short code, the player types it on their
    /// phone at microsoft.com/link. No password is ever typed into Soul Craft.
    ///
    /// SETUP: register an app in Azure (Entra ID) as a public client with
    /// "personal Microsoft accounts" and put its client id below. New apps must also be
    /// approved by Mojang for the Minecraft services API (see README).
    /// </summary>
    public static class AuthConfig
    {
        public const string ClientId = "YOUR_AZURE_CLIENT_ID";
        public static bool IsConfigured => !ClientId.StartsWith("YOUR_");
        public const string Scope = "XboxLive.signin offline_access";
    }

    public class DeviceCodeInfo
    {
        public string userCode;
        public string verificationUri;
        public int expiresIn;
    }

    public class MinecraftProfile
    {
        public string name;
        public string uuid;
        public string skinUrl;
        public bool slim;
        public string accessToken; // kept in memory only
    }

    public static class AccountService
    {
        const string RefreshKey = "sc_ms_refresh";
        const string MsBase = "https://login.microsoftonline.com/consumers/oauth2/v2.0/";

        public static MinecraftProfile Profile { get; private set; }
        public static bool SignedIn => Profile != null;
        public static bool IsDemo => SignedIn && Save.Data.demoAccount;

        public static event Action<MinecraftProfile> SignedInEvent;
        public static event Action SignedOutEvent;

        // ---------------- Device-code sign in ----------------
        public static async Task<MinecraftProfile> SignInWithDeviceCode(Action<DeviceCodeInfo> showCode, CancellationToken ct)
        {
            if (!AuthConfig.IsConfigured) throw new InvalidOperationException("Microsoft sign-in isn't configured in this build (missing Azure client id).");

            var dc = await Net.PostForm(MsBase + "devicecode", new Dictionary<string, string>
            {
                { "client_id", AuthConfig.ClientId }, { "scope", AuthConfig.Scope }
            });
            string deviceCode = Json.Str(dc, "device_code");
            int interval = Mathf.Max(2, (int)Json.Num(dc, "interval"));
            showCode?.Invoke(new DeviceCodeInfo
            {
                userCode = Json.Str(dc, "user_code"),
                verificationUri = Json.Str(dc, "verification_uri"),
                expiresIn = (int)Json.Num(dc, "expires_in")
            });

            object token = null;
            while (token == null)
            {
                await Task.Delay(interval * 1000, ct);
                try
                {
                    token = await Net.PostForm(MsBase + "token", new Dictionary<string, string>
                    {
                        { "grant_type", "urn:ietf:params:oauth:grant-type:device_code" },
                        { "client_id", AuthConfig.ClientId },
                        { "device_code", deviceCode }
                    });
                }
                catch (HttpException e)
                {
                    string err = Json.Str(Safe(e.Body), "error");
                    if (err == "authorization_pending") continue;
                    if (err == "slow_down") { interval += 5; continue; }
                    if (err == "expired_token") throw new TimeoutException("The sign-in code expired. Please try again.");
                    if (err == "authorization_declined") throw new OperationCanceledException("Sign-in was declined.");
                    throw;
                }
            }
            return await CompleteSignIn(token);
        }

        /// <summary>Silent sign-in at startup with the stored refresh token.</summary>
        public static async Task<bool> TryRestore()
        {
            if (Save.Data.demoAccount && !string.IsNullOrEmpty(Save.Data.accountName))
            {
                SetProfile(new MinecraftProfile { name = Save.Data.accountName, uuid = Save.Data.accountUuid }, demo: true);
                return true;
            }
            string refresh = PlayerPrefs.GetString(RefreshKey, "");
            if (string.IsNullOrEmpty(refresh) || !AuthConfig.IsConfigured) return false;
            try
            {
                var token = await Net.PostForm(MsBase + "token", new Dictionary<string, string>
                {
                    { "grant_type", "refresh_token" }, { "client_id", AuthConfig.ClientId },
                    { "refresh_token", refresh }, { "scope", AuthConfig.Scope }
                });
                await CompleteSignIn(token);
                return true;
            }
            catch (Exception e)
            {
                Debug.LogWarning("[SoulCraft] Silent sign-in failed: " + e.Message);
                return false;
            }
        }

        static async Task<MinecraftProfile> CompleteSignIn(object msToken)
        {
            string msAccess = Json.Str(msToken, "access_token");
            string refresh = Json.Str(msToken, "refresh_token");
            if (!string.IsNullOrEmpty(refresh)) { PlayerPrefs.SetString(RefreshKey, refresh); PlayerPrefs.Save(); }

            // Xbox Live
            var xbl = await Net.PostJson("https://user.auth.xboxlive.com/user/authenticate", new Dictionary<string, object>
            {
                { "Properties", new Dictionary<string, object> {
                    { "AuthMethod", "RPS" }, { "SiteName", "user.auth.xboxlive.com" }, { "RpsTicket", "d=" + msAccess } } },
                { "RelyingParty", "http://auth.xboxlive.com" },
                { "TokenType", "JWT" }
            });
            string xblToken = Json.Str(xbl, "Token");
            string uhs = Json.Str(xbl, "DisplayClaims", "xui", 0, "uhs");

            // XSTS
            object xsts;
            try
            {
                xsts = await Net.PostJson("https://xsts.auth.xboxlive.com/xsts/authorize", new Dictionary<string, object>
                {
                    { "Properties", new Dictionary<string, object> {
                        { "SandboxId", "RETAIL" }, { "UserTokens", new List<object> { xblToken } } } },
                    { "RelyingParty", "rp://api.minecraftservices.com/" },
                    { "TokenType", "JWT" }
                });
            }
            catch (HttpException e) when (e.Status == 401)
            {
                double xerr = Json.Num(Safe(e.Body), "XErr");
                if (xerr == 2148916233) throw new Exception("This Microsoft account has no Xbox profile yet. Create one at xbox.com first.");
                if (xerr == 2148916238) throw new Exception("Child accounts must be added to a Microsoft Family by an adult first.");
                throw;
            }
            string xstsToken = Json.Str(xsts, "Token");

            // Minecraft services
            var mc = await Net.PostJson("https://api.minecraftservices.com/authentication/login_with_xbox",
                new Dictionary<string, object> { { "identityToken", $"XBL3.0 x={uhs};{xstsToken}" } });
            string mcToken = Json.Str(mc, "access_token");
            var auth = new Dictionary<string, string> { { "Authorization", "Bearer " + mcToken } };

            object profile;
            try { profile = await Net.GetJson("https://api.minecraftservices.com/minecraft/profile", auth); }
            catch (HttpException e) when (e.Status == 404)
            {
                throw new Exception("This account doesn't own Minecraft: Java Edition.");
            }

            var p = new MinecraftProfile { name = Json.Str(profile, "name"), uuid = Json.Str(profile, "id"), accessToken = mcToken };
            foreach (var s in Json.Arr(profile, "skins"))
            {
                if (Json.Str(s, "state") != "ACTIVE") continue;
                p.skinUrl = Json.Str(s, "url");
                p.slim = Json.Str(s, "variant") == "SLIM";
            }
            SetProfile(p, demo: false);
            return p;
        }

        /// <summary>Offline preview account so the launcher (and its animations) can be explored without a client id.</summary>
        public static void SignInDemo(string name)
        {
            SetProfile(new MinecraftProfile { name = string.IsNullOrWhiteSpace(name) ? "SoulWalker" : name.Trim(), uuid = "demo" }, demo: true);
        }

        static void SetProfile(MinecraftProfile p, bool demo)
        {
            Profile = p;
            var d = Save.Data;
            d.accountName = p.name;
            d.accountUuid = p.uuid;
            d.skinUrl = p.skinUrl;
            d.skinSlim = p.slim;
            d.demoAccount = demo;
            Save.Write();
            SignedInEvent?.Invoke(p);
        }

        public static void SignOut()
        {
            Profile = null;
            PlayerPrefs.DeleteKey(RefreshKey);
            var d = Save.Data;
            d.accountName = d.accountUuid = d.skinUrl = null;
            d.demoAccount = false;
            Save.Write();
            SignedOutEvent?.Invoke();
        }

        static object Safe(string body)
        {
            try { return Json.Parse(body); } catch { return null; }
        }
    }
}
