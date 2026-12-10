using System;
using System.Collections.Generic;
using System.IO;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using UnityEngine;

namespace SoulCraft
{
    public class GameVersion
    {
        public string id, type, url, sha1;
        public bool IsRelease => type == "release";

        /// <summary>"1.21.x", "1.8.x", "26.x" or "Snapshots".</summary>
        public string Group
        {
            get
            {
                if (!IsRelease) return "Snapshots";
                var m = Regex.Match(id, @"^(\d+)\.(\d+)");
                if (!m.Success) return "Other";
                return m.Groups[1].Value == "1" ? $"1.{m.Groups[2].Value}.x" : $"{m.Groups[1].Value}.x";
            }
        }
    }

    /// <summary>
    /// Version list straight from Mojang's public manifest, filtered to the supported
    /// window (1.8 → 26.x). Cached on disk so the picker works offline.
    /// </summary>
    public static class VersionService
    {
        const string ManifestUrl = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
        public static List<GameVersion> All { get; private set; } = Fallback();
        public static bool IsLive { get; private set; }
        public static event Action Updated;

        static string CachePath => Path.Combine(AppPaths.Versions, "manifest_cache.json");

        public static async Task Refresh()
        {
            string text = null;
            try
            {
                text = await Net.GetText(ManifestUrl);
                File.WriteAllText(CachePath, text);
                IsLive = true;
            }
            catch (Exception e)
            {
                Debug.LogWarning("[SoulCraft] Version manifest offline: " + e.Message);
                if (File.Exists(CachePath)) text = File.ReadAllText(CachePath);
            }
            if (text != null)
            {
                var list = new List<GameVersion>();
                foreach (var v in Json.Arr(Json.Parse(text), "versions"))
                {
                    var gv = new GameVersion { id = Json.Str(v, "id"), type = Json.Str(v, "type"), url = Json.Str(v, "url"), sha1 = Json.Str(v, "sha1") };
                    if (InWindow(gv)) list.Add(gv);
                }
                if (list.Count > 0) All = list;
            }
            Updated?.Invoke();
        }

        public static GameVersion Find(string id) => All.Find(v => v.id == id);

        public static List<GameVersion> Visible(bool snapshots)
            => All.FindAll(v => snapshots || v.IsRelease);

        public static bool InWindow(GameVersion v)
        {
            if (v.type != "release" && v.type != "snapshot") return false;
            var weekly = Regex.Match(v.id, @"^(\d\d)w\d\d");
            if (weekly.Success) return int.Parse(weekly.Groups[1].Value) >= 14; // 14wXX = 1.8 snapshots
            var m = Regex.Match(v.id, @"^(\d+)\.(\d+)");
            if (!m.Success) return false;
            int major = int.Parse(m.Groups[1].Value), minor = int.Parse(m.Groups[2].Value);
            return major == 1 ? minor >= 8 : major == 26;
        }

        /// <summary>Approximate minor version used for loader/mod availability. 26.x maps above every 1.x.</summary>
        public static int Minor(string id)
        {
            var m = Regex.Match(id ?? "", @"^(\d+)\.(\d+)");
            if (!m.Success) return 999;
            return m.Groups[1].Value == "1" ? int.Parse(m.Groups[2].Value) : 100 + int.Parse(m.Groups[2].Value);
        }

        public static bool LoaderAvailable(string loader, string versionId)
        {
            int minor = Minor(versionId);
            switch (loader)
            {
                case Loaders.Vanilla: return true;
                case Loaders.Forge: return true;
                case Loaders.Fabric: return minor >= 14;
                case Loaders.Quilt: return minor >= 18;
                case Loaders.NeoForge: return minor >= 20;
            }
            return false;
        }

        static List<GameVersion> Fallback()
        {
            var ids = new List<string> { "26.1" };
            void Add(string major, int max) { for (int i = max; i >= 0; i--) ids.Add(i == 0 ? major : major + "." + i); }
            Add("1.21", 11); Add("1.20", 6); Add("1.19", 4); Add("1.18", 2); Add("1.17", 1); Add("1.16", 5);
            Add("1.15", 2); Add("1.14", 4); Add("1.13", 2); Add("1.12", 2); Add("1.11", 2); Add("1.10", 2);
            Add("1.9", 4); Add("1.8", 9);
            return ids.ConvertAll(id => new GameVersion { id = id, type = "release" });
        }
    }
}
