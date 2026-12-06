using System;
using System.Linq;
using System.Reflection;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.SceneManagement;
using UnityEngine;
using UnityEngine.Rendering;
using UnityEngine.SceneManagement;

namespace SoulCraft.EditorTools
{
    /// <summary>
    /// One-click project setup for Meta Quest:
    ///   Soul Craft ▸ 1. Install XR Packages
    ///   Soul Craft ▸ 2. Configure for Quest   (player settings, OpenXR + Meta Quest feature, scene)
    ///   Soul Craft ▸ 3. Build APK
    /// XR package APIs are called by reflection so this file compiles before they're installed.
    /// </summary>
    public static class SoulCraftSetup
    {
        const string ScenePath = "Assets/SoulCraft/Scenes/Main.unity";
        const string BundleId = "com.soulcraft.launcher";

        [MenuItem("Soul Craft/1. Install XR Packages", priority = 1)]
        public static void InstallPackages()
        {
            UnityEditor.PackageManager.Client.AddAndRemove(new[] { "com.unity.xr.management", "com.unity.xr.openxr" });
            EditorUtility.DisplayDialog("Soul Craft",
                "Installing XR Plug-in Management and OpenXR.\n\nWhen Unity finishes (and restarts if it asks about the new Input System, choose Yes), open Edit ▸ Project Settings ▸ XR Plug-in Management once, then run 'Soul Craft ▸ 2. Configure for Quest'.", "OK");
        }

        [MenuItem("Soul Craft/2. Configure for Quest", priority = 2)]
        public static void Configure()
        {
            // ---- Player settings ----
            PlayerSettings.companyName = "Soul Craft";
            PlayerSettings.productName = "Soul Craft";
            if (string.IsNullOrEmpty(PlayerSettings.bundleVersion) || PlayerSettings.bundleVersion == "0.1") PlayerSettings.bundleVersion = "0.2.0";
            var android = NamedBuildTarget.Android;
            PlayerSettings.SetApplicationIdentifier(android, BundleId);
            PlayerSettings.SetScriptingBackend(android, ScriptingImplementation.IL2CPP);
            PlayerSettings.Android.targetArchitectures = AndroidArchitecture.ARM64;
            PlayerSettings.Android.minSdkVersion = (AndroidSdkVersions)32;
            PlayerSettings.Android.forceInternetPermission = true;
            PlayerSettings.colorSpace = ColorSpace.Linear;
            PlayerSettings.defaultInterfaceOrientation = UIOrientation.LandscapeLeft;
            PlayerSettings.SetUseDefaultGraphicsAPIs(BuildTarget.Android, false);
            PlayerSettings.SetGraphicsAPIs(BuildTarget.Android, new[] { GraphicsDeviceType.Vulkan });
            EditorUserBuildSettings.androidBuildSubtarget = MobileTextureSubtarget.ASTC;
            if (EditorUserBuildSettings.activeBuildTarget != BuildTarget.Android)
                EditorUserBuildSettings.SwitchActiveBuildTarget(BuildTargetGroup.Android, BuildTarget.Android);

            string xr = ConfigureXR();

            // ---- Scene ----
            CreateScene();

            EditorUtility.DisplayDialog("Soul Craft", "Project configured for Meta Quest.\n\n" + xr + "\n\nPress Play to try it in the Editor (right-drag to look, click to use the menu), or use 'Soul Craft ▸ 3. Build APK'.", "OK");
        }

        [MenuItem("Soul Craft/Open Main Scene", priority = 20)]
        public static void OpenScene()
        {
            if (!System.IO.File.Exists(ScenePath)) CreateScene();
            else EditorSceneManager.OpenScene(ScenePath);
        }

        static void CreateScene()
        {
            if (!EditorSceneManager.SaveCurrentModifiedScenesIfUserWantsTo()) return;
            var scene = EditorSceneManager.NewScene(NewSceneSetup.EmptyScene, NewSceneMode.Single);
            new GameObject("Soul Craft").AddComponent<SoulCraftApp>();
            RenderSettings.skybox = null;
            RenderSettings.ambientMode = AmbientMode.Flat;
            RenderSettings.ambientLight = new Color(0.2f, 0.22f, 0.28f);
            System.IO.Directory.CreateDirectory("Assets/SoulCraft/Scenes");
            EditorSceneManager.SaveScene(scene, ScenePath);
            EditorBuildSettings.scenes = new[] { new EditorBuildSettingsScene(ScenePath, true) };
        }

        [MenuItem("Soul Craft/3. Build APK", priority = 3)]
        public static void BuildApk()
        {
            if (!System.IO.File.Exists(ScenePath)) CreateScene();
            System.IO.Directory.CreateDirectory("Builds");
            var report = BuildPipeline.BuildPlayer(new BuildPlayerOptions
            {
                scenes = new[] { ScenePath },
                locationPathName = "Builds/SoulCraft.apk",
                target = BuildTarget.Android,
                options = BuildOptions.None
            });
            var ok = report.summary.result == UnityEditor.Build.Reporting.BuildResult.Succeeded;
            EditorUtility.DisplayDialog("Soul Craft", ok
                ? "Built Builds/SoulCraft.apk\n\nInstall it with SideQuest or: adb install -r Builds/SoulCraft.apk"
                : "Build failed. See the Console for details.", "OK");
            if (ok) EditorUtility.RevealInFinder("Builds/SoulCraft.apk");
        }

        // ------------------------------------------------------------------
        // OpenXR + Meta Quest feature (via reflection)
        // ------------------------------------------------------------------
        static string ConfigureXR()
        {
            try
            {
                var perTarget = FindType("UnityEditor.XR.Management.XRGeneralSettingsPerBuildTarget");
                if (perTarget == null) return "⚠ XR Plug-in Management isn't installed yet. Run step 1 first.";
                var general = perTarget.GetMethod("XRGeneralSettingsForBuildTarget", BindingFlags.Public | BindingFlags.Static)
                    ?.Invoke(null, new object[] { BuildTargetGroup.Android });
                if (general == null) return "⚠ Open Edit ▸ Project Settings ▸ XR Plug-in Management once (Android tab), then run this again.";
                var manager = general.GetType().GetProperty("Manager")?.GetValue(general)
                              ?? general.GetType().GetProperty("AssignedSettings")?.GetValue(general);
                var store = FindType("UnityEditor.XR.Management.Metadata.XRPackageMetadataStore");
                var assign = store?.GetMethods(BindingFlags.Public | BindingFlags.Static).FirstOrDefault(m => m.Name == "AssignLoader" && m.GetParameters().Length == 3);
                if (manager == null || assign == null) return "⚠ Couldn't reach the XR loader settings. Enable OpenXR manually under XR Plug-in Management ▸ Android.";
                assign.Invoke(null, new object[] { manager, "UnityEngine.XR.OpenXR.OpenXRLoader", BuildTargetGroup.Android });

                var settingsType = FindType("UnityEngine.XR.OpenXR.OpenXRSettings");
                var getSettings = settingsType?.GetMethod("GetSettingsForBuildTargetGroup", BindingFlags.Public | BindingFlags.Static);
                var settings = getSettings?.Invoke(null, new object[] { BuildTargetGroup.Android });
                if (settings == null) return "✓ OpenXR enabled. ⚠ Turn on the 'Meta Quest Support' feature under XR Plug-in Management ▸ OpenXR ▸ Android.";

                var getFeatures = settingsType.GetMethods().FirstOrDefault(m => m.Name == "GetFeatures" && !m.IsGenericMethod && m.GetParameters().Length == 0);
                var features = getFeatures?.Invoke(settings, null) as Array;
                int enabled = 0;
                if (features != null)
                    foreach (var f in features)
                    {
                        string n = f.GetType().Name;
                        if (n == "MetaQuestFeature" || n == "OculusTouchControllerProfile" || n == "MetaQuestTouchPlusControllerProfile" || n == "MetaQuestTouchProControllerProfile")
                        {
                            f.GetType().GetProperty("enabled")?.SetValue(f, true);
                            EditorUtility.SetDirty((UnityEngine.Object)f);
                            enabled++;
                        }
                    }
                EditorUtility.SetDirty((UnityEngine.Object)settings);
                AssetDatabase.SaveAssets();
                return enabled > 0
                    ? $"✓ OpenXR enabled for Android with Meta Quest support ({enabled} features)."
                    : "✓ OpenXR enabled. ⚠ Turn on 'Meta Quest Support' and the Oculus Touch controller profile under XR Plug-in Management ▸ OpenXR.";
            }
            catch (Exception e)
            {
                Debug.LogException(e);
                return "⚠ Automatic XR setup failed (" + e.Message + "). Enable OpenXR + Meta Quest Support manually under XR Plug-in Management ▸ Android.";
            }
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
    }
}
