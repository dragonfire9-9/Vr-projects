using System;
using System.Collections.Generic;
using System.Text;
using System.Threading.Tasks;
using UnityEngine;

namespace SoulCraft
{
    /// <summary>Loads player skins (64x64 or legacy 64x32) from the official skin servers.</summary>
    public static class SkinService
    {
        public struct Skin { public Texture2D texture; public bool slim; }
        static readonly Dictionary<string, Skin> cache = new Dictionary<string, Skin>(StringComparer.OrdinalIgnoreCase);

        public static async Task<Skin?> FromUrl(string url, bool slim)
        {
            if (string.IsNullOrEmpty(url)) return null;
            if (cache.TryGetValue(url, out var s)) return s;
            try
            {
                var tex = await Net.GetTexture(url);
                s = new Skin { texture = tex, slim = slim };
                cache[url] = s;
                return s;
            }
            catch (Exception e) { Debug.LogWarning("[SoulCraft] Skin download failed: " + e.Message); return null; }
        }

        /// <summary>Looks up a Java Edition username and returns its uuid (or null if it doesn't exist).</summary>
        public static async Task<string> LookupUuid(string username)
        {
            try
            {
                var j = await Net.GetJson("https://api.mojang.com/users/profiles/minecraft/" + Uri.EscapeDataString(username));
                return Json.Str(j, "id");
            }
            catch (HttpException) { return null; }
        }

        public static async Task<Skin?> ForUsername(string username)
        {
            if (string.IsNullOrWhiteSpace(username)) return null;
            if (cache.TryGetValue("user:" + username, out var cached)) return cached;
            string uuid = await LookupUuid(username);
            if (uuid == null) return null;
            try
            {
                var profile = await Net.GetJson("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid);
                foreach (var prop in Json.Arr(profile, "properties"))
                {
                    if (Json.Str(prop, "name") != "textures") continue;
                    var decoded = Json.Parse(Encoding.UTF8.GetString(Convert.FromBase64String(Json.Str(prop, "value"))));
                    string url = Json.Str(decoded, "textures", "SKIN", "url");
                    bool slim = Json.Str(decoded, "textures", "SKIN", "metadata", "model") == "slim";
                    var skin = await FromUrl(url, slim);
                    if (skin.HasValue) cache["user:" + username] = skin.Value;
                    return skin;
                }
            }
            catch (Exception e) { Debug.LogWarning("[SoulCraft] Profile lookup failed: " + e.Message); }
            return null;
        }
    }
}
