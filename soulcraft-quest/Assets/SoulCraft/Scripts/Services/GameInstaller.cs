using System;
using System.Collections.Generic;
using System.IO;
using System.Threading.Tasks;

namespace SoulCraft
{
    /// <summary>Everything a game runtime needs to start an instance.</summary>
    public class LaunchSpec
    {
        public GameInstance instance;
        public string mainClass;
        public List<string> classpath = new List<string>();
        public List<string> gameArgs = new List<string>();
        public string assetsIndex;
        public int javaMajor = 8;
    }

    /// <summary>
    /// Downloads the official game files for an instance from Mojang's servers
    /// (client jar, libraries, assets, checked by SHA-1), installs Fabric/Quilt from
    /// their public meta APIs, and builds a LaunchSpec. Files are shared between instances.
    /// </summary>
    public static class GameInstaller
    {
        const string ResourcesUrl = "https://resources.download.minecraft.net/";

        public static async Task<LaunchSpec> Install(GameInstance inst, Action<string, float> progress)
        {
            var spec = new LaunchSpec { instance = inst };
            progress("Reading version info", 0.01f);
            if (VersionService.Find(inst.version)?.url == null) await VersionService.Refresh();
            var gv = VersionService.Find(inst.version) ?? throw new Exception($"Version {inst.version} isn't in Mojang's version list.");
            if (string.IsNullOrEmpty(gv.url)) throw new Exception("Can't reach Mojang's servers. Check your Wi-Fi and try again.");

            string vDir = Path.Combine(AppPaths.Versions, gv.id);
            string vJsonPath = Path.Combine(vDir, gv.id + ".json");
            await Net.DownloadFile(gv.url, vJsonPath, gv.sha1);
            var vj = Json.Parse(File.ReadAllText(vJsonPath));

            spec.mainClass = Json.Str(vj, "mainClass");
            spec.javaMajor = (int)Json.Num(vj, "javaVersion", "majorVersion");
            if (spec.javaMajor == 0) spec.javaMajor = 8;

            // Client jar
            progress("Downloading game", 0.04f);
            string clientJar = Path.Combine(vDir, gv.id + ".jar");
            await Net.DownloadFile(Json.Str(vj, "downloads", "client", "url"), clientJar, Json.Str(vj, "downloads", "client", "sha1"));

            // Libraries
            var libs = new List<(string url, string path, string sha1)>();
            foreach (var lib in Json.Arr(vj, "libraries"))
            {
                if (!RulesAllow(Json.Arr(lib, "rules"))) continue;
                string path = Json.Str(lib, "downloads", "artifact", "path");
                string url = Json.Str(lib, "downloads", "artifact", "url");
                if (path == null || url == null) continue;
                libs.Add((url, Path.Combine(AppPaths.Libraries, path), Json.Str(lib, "downloads", "artifact", "sha1")));
            }

            // Mod loader libraries
            if (inst.loader == Loaders.Fabric || inst.loader == Loaders.Quilt)
            {
                progress($"Installing {inst.loader}", 0.08f);
                var loaderLibs = await LoaderProfile(inst, spec);
                libs.AddRange(loaderLibs);
            }

            await Jobs.ForEach(libs, 6, l => Net.DownloadFile(l.url, l.path, l.sha1),
                (d, n) => progress($"Libraries {d}/{n}", 0.1f + 0.2f * d / n));
            foreach (var l in libs) spec.classpath.Add(l.path);
            spec.classpath.Add(clientJar);

            // Assets
            string indexId = Json.Str(vj, "assetIndex", "id");
            spec.assetsIndex = indexId;
            string indexPath = Path.Combine(AppPaths.Assets, "indexes", indexId + ".json");
            await Net.DownloadFile(Json.Str(vj, "assetIndex", "url"), indexPath, Json.Str(vj, "assetIndex", "sha1"));
            var objects = Json.Obj(Json.Parse(File.ReadAllText(indexPath)), "objects");
            var assetJobs = new List<string>();
            var seen = new HashSet<string>();
            if (objects != null)
                foreach (var kv in objects)
                {
                    string hash = Json.Str(kv.Value, "hash");
                    if (hash != null && seen.Add(hash)) assetJobs.Add(hash);
                }
            await Jobs.ForEach(assetJobs, 10, hash =>
            {
                string sub = hash.Substring(0, 2);
                return Net.DownloadFile(ResourcesUrl + sub + "/" + hash, Path.Combine(AppPaths.Assets, "objects", sub, hash), hash);
            }, (d, n) => progress($"Assets {d}/{n}", 0.3f + 0.6f * d / n));

            // Recommended mods (Sodium + Fabric API) for Fabric/Quilt instances
            progress("Checking mods", 0.92f);
            await ModService.EnsureAutoMods(inst);

            BuildArgs(spec, vj, gv.id);
            inst.installed = true;
            Save.Write();
            progress("Ready", 1f);
            return spec;
        }

        static async Task<List<(string url, string path, string sha1)>> LoaderProfile(GameInstance inst, LaunchSpec spec)
        {
            string meta = inst.loader == Loaders.Quilt ? "https://meta.quiltmc.org/v3" : "https://meta.fabricmc.net/v2";
            var loaders = Json.Parse(await Net.GetText($"{meta}/versions/loader/{inst.version}")) as List<object>;
            if (loaders == null || loaders.Count == 0) throw new Exception($"{inst.loader} isn't available for {inst.version}.");
            string loaderVersion = Json.Str(loaders[0], "loader", "version");
            var profile = await Net.GetJson($"{meta}/versions/loader/{inst.version}/{loaderVersion}/profile/json");
            spec.mainClass = Json.Str(profile, "mainClass") ?? spec.mainClass;

            var result = new List<(string, string, string)>();
            foreach (var lib in Json.Arr(profile, "libraries"))
            {
                string name = Json.Str(lib, "name");
                string repo = Json.Str(lib, "url") ?? "https://maven.fabricmc.net/";
                if (!repo.EndsWith("/")) repo += "/";
                string rel = MavenPath(name);
                if (rel == null) continue;
                result.Add((repo + rel, Path.Combine(AppPaths.Libraries, rel), Json.Str(lib, "sha1")));
            }
            return result;
        }

        /// <summary>"group:artifact:version" → "group/path/artifact/version/artifact-version.jar"</summary>
        public static string MavenPath(string coords)
        {
            if (string.IsNullOrEmpty(coords)) return null;
            var p = coords.Split(':');
            if (p.Length < 3) return null;
            string file = p.Length > 3 ? $"{p[1]}-{p[2]}-{p[3]}.jar" : $"{p[1]}-{p[2]}.jar";
            return $"{p[0].Replace('.', '/')}/{p[1]}/{p[2]}/{file}";
        }

        /// <summary>Mojang library rules. Soul Craft runs on Android/Linux, so "linux" rules apply.</summary>
        static bool RulesAllow(List<object> rules)
        {
            if (rules == null || rules.Count == 0) return true;
            bool allowed = false;
            foreach (var r in rules)
            {
                string os = Json.Str(r, "os", "name");
                if (os == null || os == "linux") allowed = Json.Str(r, "action") == "allow";
            }
            return allowed;
        }

        static void BuildArgs(LaunchSpec spec, object vj, string versionId)
        {
            var p = AccountService.Profile;
            var vars = new Dictionary<string, string>
            {
                { "auth_player_name", p?.name ?? "Player" },
                { "auth_uuid", p?.uuid ?? "00000000000000000000000000000000" },
                { "auth_access_token", p?.accessToken ?? "0" },
                { "auth_session", p?.accessToken ?? "0" },
                { "user_type", "msa" },
                { "user_properties", "{}" },
                { "version_name", versionId },
                { "version_type", "release" },
                { "game_directory", AppPaths.Instance(spec.instance) },
                { "game_assets", AppPaths.Assets },
                { "assets_root", AppPaths.Assets },
                { "assets_index_name", spec.assetsIndex },
                { "clientid", AuthConfig.ClientId },
                { "auth_xuid", "0" },
            };
            string Sub(string a)
            {
                foreach (var kv in vars) a = a.Replace("${" + kv.Key + "}", kv.Value);
                return a;
            }

            string legacy = Json.Str(vj, "minecraftArguments"); // 1.8 – 1.12
            if (legacy != null)
            {
                foreach (var a in legacy.Split(' ')) spec.gameArgs.Add(Sub(a));
                return;
            }
            foreach (var a in Json.Arr(vj, "arguments", "game"))
                if (a is string s) spec.gameArgs.Add(Sub(s)); // conditional (feature-gated) args are skipped
        }
    }
}
