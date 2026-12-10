using System;
using System.IO;
using System.Linq;
using System.Reflection;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.Build.Reporting;
using UnityEditor.SceneManagement;
using UnityEngine;
using UnityEngine.Rendering;

namespace SoulCraft.EditorTools
{
    /// <summary>
    /// Headless build used by the GitHub Actions workflow (.github/workflows/soulcraft-quest-apk.yml).
    /// It does steps 1-3 of the README in one go, with no dialogs, so the APK can be built
    /// online without a computer:
    ///   Unity -batchmode -executeMethod SoulCraft.EditorTools.SoulCraftCI.Build -customBuildPath build/Android/SoulCraft.apk
    /// The XR packages are listed in Packages/manifest.json, so they are already installed here.
    /// </summary>
    public static class SoulCraftCI
    {
        const string ScenePath = "Assets/SoulCraft/Scenes/Main.unity";
        const string BundleId = "com.soulcraft.launcher";
        const string MetaQuestFeatureId = "com.unity.openxr.feature.metaquest";

        public static void Build()
        {
            try
            {
                ConfigurePlayer();
                ConfigureXR();
                EnsureScene();
                AssetDatabase.SaveAssets();

                string output = Arg("-customBuildPath") ?? "build/Android/SoulCraft.apk";
                if (Directory.Exists(output)) output = Path.Combine(output, "SoulCraft.apk");
                if (!output.EndsWith(".apk", StringComparison.OrdinalIgnoreCase)) output += ".apk";
                Directory.CreateDirectory(Path.GetDirectoryName(Path.GetFullPath(output)));
                EditorUserBuildSettings.buildAppBundle = false;

                Log("Building " + output);
                var report = BuildPipeline.BuildPlayer(new BuildPlayerOptions
                {
                    scenes = new[] { ScenePath },
                    locationPathName = output,
                    target = BuildTarget.Android,
                    targetGroup = BuildTargetGroup.Android,
                    options = BuildOptions.None
                });

                var s = report.summary;
                Log($"Result: {s.result}, {s.totalErrors} errors, {s.totalWarnings} warnings, {s.totalSize / (1024 * 1024)} MB, {s.totalTime}");
                EditorApplication.Exit(s.result == BuildResult.Succeeded ? 0 : 101);
            }
            catch (Exception e)
            {
                Debug.LogException(e);
                EditorApplication.Exit(102);
            }
        }

        // ------------------------------------------------------------------
        static void ConfigurePlayer()
        {
            if (EditorUserBuildSettings.activeBuildTarget != BuildTarget.Android)
                EditorUserBuildSettings.SwitchActiveBuildTarget(BuildTargetGroup.Android, BuildTarget.Android);

            PlayerSettings.companyName = "Soul Craft";
            PlayerSettings.productName = "Soul Craft";
            string version = Arg("-buildVersion");
            PlayerSettings.bundleVersion = string.IsNullOrEmpty(version) || version == "none" ? "0.2.0" : version;
            if (int.TryParse(Arg("-androidVersionCode"), out int code) && code > 0)
                PlayerSettings.Android.bundleVersionCode = code;

            var android = NamedBuildTarget.Android;
            PlayerSettings.SetApplicationIdentifier(android, BundleId);
            PlayerSettings.SetScriptingBackend(android, ScriptingImplementation.IL2CPP);
            PlayerSettings.Android.targetArchitectures = AndroidArchitecture.ARM64;
            PlayerSettings.Android.minSdkVersion = (AndroidSdkVersions)32; // Quest 2 / 3 / 3S / Pro
            PlayerSettings.Android.forceInternetPermission = true;
            PlayerSettings.Android.applicationEntry = AndroidApplicationEntry.Activity;
            PlayerSettings.colorSpace = ColorSpace.Linear;
            PlayerSettings.defaultInterfaceOrientation = UIOrientation.LandscapeLeft;
            PlayerSettings.SetUseDefaultGraphicsAPIs(BuildTarget.Android, false);
            PlayerSettings.SetGraphicsAPIs(BuildTarget.Android, new[] { GraphicsDeviceType.Vulkan });
            EditorUserBuildSettings.androidBuildSubtarget = MobileTextureSubtarget.ASTC;

            // The UI uses the old Input Manager through BaseInputModule, and OpenXR brings the
            // Input System package, so turn on "Both" (activeInputHandler = 2).
            var ps = AssetDatabase.LoadAllAssetsAtPath("ProjectSettings/ProjectSettings.asset").FirstOrDefault();
            if (ps != null)
            {
                var so = new SerializedObject(ps);
                var prop = so.FindProperty("activeInputHandler");
                if (prop != null && prop.intValue != 2)
                {
                    prop.intValue = 2;
                    so.ApplyModifiedPropertiesWithoutUndo();
                    Log("Active Input Handling set to Both.");
                }
            }
        }

        // ------------------------------------------------------------------
        // XR Plug-in Management + OpenXR + Meta Quest Support, created from scratch if needed.
        // Called by reflection, like SoulCraftSetup, so this file always compiles.
        // ------------------------------------------------------------------
        static void ConfigureXR()
        {
            var group = BuildTargetGroup.Android;

            var perTargetType = FindType("UnityEditor.XR.Management.XRGeneralSettingsPerBuildTarget")
                ?? throw new Exception("XR Plug-in Management (com.unity.xr.management) is not installed.");
            var generalType = FindType("UnityEngine.XR.Management.XRGeneralSettings");
            string key = generalType?.GetField("k_SettingsKey", BindingFlags.Public | BindingFlags.Static)?.GetValue(null) as string
                         ?? "com.unity.xr.management.loader_settings";

            EditorBuildSettings.TryGetConfigObject(key, out UnityEngine.Object perTarget);
            if (perTarget == null)
            {
                var guid = AssetDatabase.FindAssets("t:XRGeneralSettingsPerBuildTarget").FirstOrDefault();
                if (guid != null) perTarget = AssetDatabase.LoadAssetAtPath(AssetDatabase.GUIDToAssetPath(guid), perTargetType);
            }
            if (perTarget == null)
            {
                Directory.CreateDirectory("Assets/XR");
                perTarget = ScriptableObject.CreateInstance(perTargetType);
                AssetDatabase.CreateAsset(perTarget, "Assets/XR/XRGeneralSettingsPerBuildTarget.asset");
                Log("Created XR general settings.");
            }
            EditorBuildSettings.AddConfigObject(key, perTarget, true);

            object[] g = { group };
            if (!(bool)Call(perTarget, "HasSettingsForBuildTarget", g)) Call(perTarget, "CreateDefaultSettingsForBuildTarget", g);
            if (!(bool)Call(perTarget, "HasManagerSettingsForBuildTarget", g)) Call(perTarget, "CreateDefaultManagerSettingsForBuildTarget", g);

            var general = Call(perTarget, "SettingsForBuildTarget", g);
            var manager = Call(perTarget, "ManagerSettingsForBuildTarget", g)
                          ?? throw new Exception("Couldn't create XR manager settings for Android.");
            general?.GetType().GetProperty("InitManagerOnStart")?.SetValue(general, true);

            var store = FindType("UnityEditor.XR.Management.Metadata.XRPackageMetadataStore");
            var assign = store?.GetMethods(BindingFlags.Public | BindingFlags.Static)
                .FirstOrDefault(m => m.Name == "AssignLoader" && m.GetParameters().Length == 3)
                ?? throw new Exception("XRPackageMetadataStore.AssignLoader not found.");
            bool assigned = (bool)assign.Invoke(null, new object[] { manager, "UnityEngine.XR.OpenXR.OpenXRLoader", group });
            Log(assigned ? "OpenXR loader assigned for Android." : "OpenXR loader was already assigned (or could not be assigned).");

            // OpenXR features
            FindType("UnityEditor.XR.OpenXR.Features.FeatureHelpers")
                ?.GetMethod("RefreshFeatures", BindingFlags.Public | BindingFlags.Static)
                ?.Invoke(null, g);

            var settingsType = FindType("UnityEngine.XR.OpenXR.OpenXRSettings")
                ?? throw new Exception("OpenXR (com.unity.xr.openxr) is not installed.");
            var settings = settingsType.GetMethod("GetSettingsForBuildTargetGroup", BindingFlags.Public | BindingFlags.Static)
                ?.Invoke(null, g) as UnityEngine.Object
                ?? throw new Exception("Couldn't get OpenXR settings for Android.");

            var getFeatures = settingsType.GetMethods().FirstOrDefault(m => m.Name == "GetFeatures" && !m.IsGenericMethod && m.GetParameters().Length == 0);
            var features = getFeatures?.Invoke(settings, null) as Array;
            int enabled = 0;
            bool quest = false;
            if (features != null)
                foreach (var f in features)
                {
                    var t = f.GetType();
                    string id = t.GetField("featureIdInternal", BindingFlags.NonPublic | BindingFlags.Public | BindingFlags.Instance)?.GetValue(f) as string;
                    string n = t.Name;
                    bool want = n == "MetaQuestFeature" || id == MetaQuestFeatureId
                                || n == "OculusTouchControllerProfile"
                                || n == "MetaQuestTouchPlusControllerProfile"
                                || n == "MetaQuestTouchProControllerProfile";
                    if (!want) continue;
                    t.GetProperty("enabled")?.SetValue(f, true);
                    EditorUtility.SetDirty((UnityEngine.Object)f);
                    enabled++;
                    if (n == "MetaQuestFeature") quest = true;
                    Log("Enabled OpenXR feature " + n);
                }
            EditorUtility.SetDirty(settings);
            AssetDatabase.SaveAssets();
            if (!quest) throw new Exception("Meta Quest Support feature not found in OpenXR settings for Android.");
            Log($"OpenXR ready for Quest ({enabled} features).");
        }

        static void EnsureScene()
        {
            if (!File.Exists(ScenePath))
            {
                var scene = EditorSceneManager.NewScene(NewSceneSetup.EmptyScene, NewSceneMode.Single);
                new GameObject("Soul Craft").AddComponent<SoulCraftApp>();
                RenderSettings.skybox = null;
                RenderSettings.ambientMode = AmbientMode.Flat;
                RenderSettings.ambientLight = new Color(0.2f, 0.22f, 0.28f);
                Directory.CreateDirectory(Path.GetDirectoryName(ScenePath));
                EditorSceneManager.SaveScene(scene, ScenePath);
                Log("Created " + ScenePath);
            }
            EditorBuildSettings.scenes = new[] { new EditorBuildSettingsScene(ScenePath, true) };
        }

        // ------------------------------------------------------------------
        static object Call(object target, string method, object[] args)
        {
            var m = target.GetType().GetMethod(method, BindingFlags.Public | BindingFlags.Instance)
                    ?? throw new MissingMethodException(target.GetType().Name, method);
            return m.Invoke(target, args);
        }

        static string Arg(string name)
        {
            var args = Environment.GetCommandLineArgs();
            for (int i = 0; i < args.Length - 1; i++)
                if (args[i] == name) return args[i + 1];
            return null;
        }

        static Type FindType(string fullName)
        {
            foreach (var asm in AppDomain.CurrentDomain.GetAssemblies())
            {
                var t = asm.GetType(fullName, false);
                if (t != null) return t;
            }
            return null;
        }

        static void Log(string msg) => Debug.Log("[SoulCraftCI] " + msg);
    }
}
