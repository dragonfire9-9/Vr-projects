using System;
using System.Collections.Generic;
using System.IO;
using System.Threading.Tasks;
using UnityEngine;

namespace SoulCraft
{
    public class ModSearchHit
    {
        public string projectId, slug, title, description, author;
        public long downloads;
    }

    /// <summary>
    /// Mod management per instance:
    ///  • Sodium + Fabric API are installed automatically on Fabric/Quilt instances when a build exists for that version.
    ///  • Browse/install from Modrinth (with required dependencies).
    ///  • Players add their own .jar files through the Import folder or a direct download link.
    /// </summary>
    public static class ModService
    {
        const string Api = "https://api.modrinth.com/v2";
        public const string FabricApiId = "P7dR8mSH";
        public const string SodiumId = "AANobbMI";
        public static event Action<GameInstance> ModsChanged;

        public static bool SupportsMods(GameInstance i) => i.loader != Loaders.Vanilla;

        static string[] LoaderTags(GameInstance i)
        {
            switch (i.loader)
            {
                case Loaders.Fabric: return new[] { "fabric" };
                case Loaders.Quilt: return new[] { "quilt", "fabric" };
                case Loaders.Forge: return new[] { "forge" };
                case Loaders.NeoForge: return new[] { "neoforge" };
            }
            return new string[0];
        }

        public static async Task EnsureAutoMods(GameInstance inst)
        {
            if (inst.loader != Loaders.Fabric && inst.loader != Loaders.Quilt) return;
            var s = Save.Data.settings;
            if (s.autoFabricApi) await TryAuto(inst, FabricApiId, "Fabric API");
            if (s.autoSodium) await TryAuto(inst, SodiumId, "Sodium");
        }

        static async Task TryAuto(GameInstance inst, string projectId, string name)
        {
            if (inst.mods.Exists(m => m.projectId == projectId)) return;
            try { await InstallProject(inst, projectId, name, auto: true); }
            catch (Exception e) { Debug.Log($"[SoulCraft] {name} skipped for {inst.version}: {e.Message}"); }
        }

        public static async Task<List<ModSearchHit>> Search(GameInstance inst, string query)
        {
            var facets = new List<object>
            {
                new List<object> { "project_type:mod" },
                new List<object> { "versions:" + inst.version },
            };
            var loaderFacet = new List<object>();
            foreach (var l in LoaderTags(inst)) loaderFacet.Add("categories:" + l);
            if (loaderFacet.Count > 0) facets.Add(loaderFacet);

            string url = $"{Api}/search?limit=25&index=relevance&query={Uri.EscapeDataString(query ?? "")}&facets={Uri.EscapeDataString(Json.Serialize(facets))}";
            var j = await Net.GetJson(url);
            var hits = new List<ModSearchHit>();
            foreach (var h in Json.Arr(j, "hits"))
                hits.Add(new ModSearchHit
                {
                    projectId = Json.Str(h, "project_id"), slug = Json.Str(h, "slug"), title = Json.Str(h, "title"),
                    description = Json.Str(h, "description"), author = Json.Str(h, "author"), downloads = (long)Json.Num(h, "downloads")
                });
            return hits;
        }

        public static async Task InstallProject(GameInstance inst, string projectId, string displayName, bool auto = false, int depth = 0)
        {
            if (!SupportsMods(inst)) throw new Exception("Pick a mod loader for this instance first.");
            if (inst.mods.Exists(m => m.projectId == projectId)) return;

            string url = $"{Api}/project/{projectId}/version?loaders={Uri.EscapeDataString(Json.Serialize(new List<object>(LoaderTags(inst))))}" +
                         $"&game_versions={Uri.EscapeDataString(Json.Serialize(new List<object> { inst.version }))}";
            var versions = Json.Parse(await Net.GetText(url)) as List<object>;
            if (versions == null || versions.Count == 0) throw new Exception($"No build for {inst.version} {inst.loader}.");
            var v = versions[0];

            object file = null;
            foreach (var f in Json.Arr(v, "files")) if (Json.Bool(f, "primary")) file = f;
            if (file == null) file = Json.At(v, "files", 0);
            string fileName = Json.Str(file, "filename");
            await Net.DownloadFile(Json.Str(file, "url"), Path.Combine(AppPaths.Mods(inst), fileName), Json.Str(file, "hashes", "sha1"));

            inst.mods.Add(new ModEntry
            {
                fileName = fileName, displayName = displayName ?? fileName, source = auto ? "auto" : "modrinth",
                projectId = projectId, enabled = true, autoManaged = auto
            });
            Save.Write();
            ModsChanged?.Invoke(inst);

            if (depth < 3)
                foreach (var dep in Json.Arr(v, "dependencies"))
                {
                    if (Json.Str(dep, "dependency_type") != "required") continue;
                    string depId = Json.Str(dep, "project_id");
                    if (depId == null) continue;
                    try
                    {
                        string depName = Json.Str(await Net.GetJson($"{Api}/project/{depId}"), "title");
                        await InstallProject(inst, depId, depName, auto, depth + 1);
                    }
                    catch (Exception e) { Debug.LogWarning("[SoulCraft] Dependency skipped: " + e.Message); }
                }
        }

        /// <summary>Moves every .jar from the Import folder into the instance's mods folder.</summary>
        public static int ImportFromFolder(GameInstance inst)
        {
            int count = 0;
            foreach (var path in Directory.GetFiles(AppPaths.Import, "*.jar"))
            {
                string name = Path.GetFileName(path);
                string dest = Path.Combine(AppPaths.Mods(inst), name);
                if (File.Exists(dest)) File.Delete(dest);
                File.Move(path, dest);
                inst.mods.RemoveAll(m => m.fileName == name);
                inst.mods.Add(new ModEntry { fileName = name, displayName = Path.GetFileNameWithoutExtension(name), source = "import", enabled = true });
                count++;
            }
            if (count > 0) { Save.Write(); ModsChanged?.Invoke(inst); }
            return count;
        }

        public static async Task<string> DownloadFromUrl(GameInstance inst, string url)
        {
            url = url.Trim();
            if (!url.StartsWith("https://")) throw new Exception("Links must start with https://");
            string name = Path.GetFileName(new Uri(url).AbsolutePath);
            if (!name.EndsWith(".jar", StringComparison.OrdinalIgnoreCase)) throw new Exception("The link must point to a .jar mod file.");
            name = Uri.UnescapeDataString(name);
            await Net.DownloadFile(url, Path.Combine(AppPaths.Mods(inst), name));
            inst.mods.RemoveAll(m => m.fileName == name);
            inst.mods.Add(new ModEntry { fileName = name, displayName = Path.GetFileNameWithoutExtension(name), source = "url", enabled = true });
            Save.Write();
            ModsChanged?.Invoke(inst);
            return name;
        }

        public static void SetEnabled(GameInstance inst, ModEntry mod, bool enabled)
        {
            string dir = AppPaths.Mods(inst);
            string on = Path.Combine(dir, mod.fileName), off = on + ".disabled";
            try
            {
                if (enabled && File.Exists(off)) File.Move(off, on);
                if (!enabled && File.Exists(on)) File.Move(on, off);
            }
            catch (Exception e) { Debug.LogWarning(e.Message); }
            mod.enabled = enabled;
            Save.Write();
            ModsChanged?.Invoke(inst);
        }

        public static void Remove(GameInstance inst, ModEntry mod)
        {
            string p = Path.Combine(AppPaths.Mods(inst), mod.fileName);
            if (File.Exists(p)) File.Delete(p);
            if (File.Exists(p + ".disabled")) File.Delete(p + ".disabled");
            inst.mods.Remove(mod);
            Save.Write();
            ModsChanged?.Invoke(inst);
        }
    }
}
