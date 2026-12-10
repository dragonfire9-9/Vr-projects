using System;
using System.Collections.Generic;
using System.IO;
using UnityEngine;

namespace SoulCraft
{
    public static class Loaders
    {
        public const string Vanilla = "Vanilla", Fabric = "Fabric", Forge = "Forge", NeoForge = "NeoForge", Quilt = "Quilt";
        public static readonly string[] All = { Vanilla, Fabric, Forge, NeoForge, Quilt };
    }

    [Serializable]
    public class ModEntry
    {
        public string fileName;
        public string displayName;
        public string source;       // "auto", "modrinth", "import", "url"
        public string projectId;    // Modrinth project id when known
        public bool enabled = true;
        public bool autoManaged;    // Sodium / Fabric API installed by the launcher
    }

    [Serializable]
    public class GameInstance
    {
        public string id;
        public string name;
        public string version;
        public string loader;
        public float hue;
        public float ramGB = 4f;
        public bool installed;
        public long lastPlayedUnix;
        public List<ModEntry> mods = new List<ModEntry>();
    }

    [Serializable]
    public class Friend
    {
        public string name;
        public string uuid;
        public long addedUnix;
    }

    [Serializable]
    public class AppSettings
    {
        // Appearance
        public string themeName = "Soul";
        public bool useCustomTheme;
        public float customAccentHue = 0.49f, customAccentSat = 0.7f, customBgHue = 0.63f, customBgBrightness = 0.08f;
        public float animationSpeed = 1f;
        public bool reduceMotion;
        public bool bloodEffects = true;
        public bool showBackdrop = true;

        // VR & comfort
        public bool snapTurn = true;
        public int snapAngle = 45;
        public bool seated;
        public bool leftHanded;
        public bool comfortVignette = true;
        public float panelDistance = 1.35f;

        // Performance
        public int refreshRate = 90;
        public float renderScale = 1.0f;
        public int foveation = 2;       // 0 off .. 3 high
        public int backdropQuality = 1; // 0 low, 1 medium, 2 high
        public bool showFps;

        // Game defaults
        public float defaultRamGB = 4f;
        public int renderDistance = 8;
        public bool autoSodium = true;
        public bool autoFabricApi = true;
        public bool showSnapshots;
    }

    [Serializable]
    public class SaveData
    {
        public int selected;
        public List<GameInstance> instances = new List<GameInstance>();
        public List<Friend> friends = new List<Friend>();
        public AppSettings settings = new AppSettings();

        // Account (tokens are stored separately, see AccountService)
        public string accountName;
        public string accountUuid;
        public string skinUrl;
        public bool skinSlim;
        public bool demoAccount;

        public GameInstance Current => instances.Count == 0 ? null : instances[Mathf.Clamp(selected, 0, instances.Count - 1)];
    }

    public static class Save
    {
        static SaveData data;
        static string FilePath => Path.Combine(Application.persistentDataPath, "soulcraft.json");

        public static event Action Changed;

        public static SaveData Data
        {
            get
            {
                if (data == null) Load();
                return data;
            }
        }

        public static void Load()
        {
            try
            {
                if (File.Exists(FilePath)) data = JsonUtility.FromJson<SaveData>(File.ReadAllText(FilePath));
            }
            catch (Exception e) { Debug.LogWarning("[SoulCraft] Couldn't read save file, starting fresh: " + e.Message); }

            if (data == null) data = new SaveData();
            if (data.settings == null) data.settings = new AppSettings();
            if (data.instances.Count == 0) SeedInstances();
        }

        static void SeedInstances()
        {
            data.instances.Add(NewInstance("Survival World", "1.21.4", Loaders.Fabric, 0.5f));
            data.instances.Add(NewInstance("Classic PvP", "1.8.9", Loaders.Forge, 0.0f));
            data.instances.Add(NewInstance("Skyblock", "1.20.1", Loaders.Fabric, 0.75f));
        }

        public static GameInstance NewInstance(string name, string version, string loader, float hue)
        {
            return new GameInstance
            {
                id = Guid.NewGuid().ToString("N").Substring(0, 10),
                name = name, version = version, loader = loader, hue = hue,
                ramGB = data != null ? data.settings.defaultRamGB : 4f
            };
        }

        public static void Write()
        {
            try
            {
                File.WriteAllText(FilePath, JsonUtility.ToJson(data, true));
            }
            catch (Exception e) { Debug.LogError("[SoulCraft] Save failed: " + e.Message); }
            Changed?.Invoke();
        }
    }

    public static class AppPaths
    {
        public static string Root => Application.persistentDataPath;
        public static string Game => Ensure(Path.Combine(Root, "game"));
        public static string Libraries => Ensure(Path.Combine(Game, "libraries"));
        public static string Assets => Ensure(Path.Combine(Game, "assets"));
        public static string Versions => Ensure(Path.Combine(Game, "versions"));
        public static string Import => Ensure(Path.Combine(Root, "Import"));
        public static string Instance(GameInstance i) => Ensure(Path.Combine(Root, "instances", i.id));
        public static string Mods(GameInstance i) => Ensure(Path.Combine(Instance(i), "mods"));

        static string Ensure(string p) { Directory.CreateDirectory(p); return p; }
    }
}
