using System;
using System.Collections.Generic;
using System.Linq;
using System.Reflection;
using UnityEngine;
using UnityEngine.XR;

namespace SoulCraft
{
    /// <summary>
    /// Keeps the launcher smooth: requests the chosen headset refresh rate (72/90/120 Hz),
    /// matches the frame cap to it, sets render scale and fixed foveated rendering.
    /// Vendor-specific calls are found by reflection so the project builds with or
    /// without the Meta / Oculus packages installed.
    /// </summary>
    public class PerformanceManager : MonoBehaviour
    {
        public static float Fps { get; private set; }
        float acc; int frames;

        void Start()
        {
            QualitySettings.vSyncCount = 0;
            Apply();
        }

        public static void Apply()
        {
            var s = Save.Data.settings;
            Application.targetFrameRate = s.refreshRate;
            if (XRSettings.enabled) XRSettings.eyeTextureResolutionScale = Mathf.Clamp(s.renderScale, 0.6f, 1.5f);
            var display = Display();
            if (display == null) return;
            RequestRefreshRate(display, s.refreshRate);
            SetFoveation(display, s.foveation / 3f);
        }

        void Update()
        {
            acc += Time.unscaledDeltaTime; frames++;
            if (acc >= 0.5f) { Fps = frames / acc; acc = 0; frames = 0; }
        }

        static XRDisplaySubsystem Display()
        {
            var list = new List<XRDisplaySubsystem>();
#if UNITY_2023_1_OR_NEWER
            SubsystemManager.GetSubsystems(list);
#else
            SubsystemManager.GetInstances(list);
#endif
            return list.FirstOrDefault(d => d.running);
        }

        static void RequestRefreshRate(XRDisplaySubsystem display, float hz)
        {
            // Direct method (newer Unity) or extension methods from Meta OpenXR / Oculus packages.
            foreach (var m in Candidates("TryRequestDisplayRefreshRate", "TrySetDisplayRefreshRate"))
            {
                try
                {
                    var ps = m.GetParameters();
                    object result = null;
                    if (!m.IsStatic && ps.Length == 1) result = m.Invoke(display, new object[] { hz });
                    else if (m.IsStatic && ps.Length == 2 && ps[0].ParameterType.IsInstanceOfType(display)) result = m.Invoke(null, new object[] { display, hz });
                    else if (m.IsStatic && ps.Length == 1 && ps[0].ParameterType == typeof(float)) result = m.Invoke(null, new object[] { hz });
                    else continue;
                    if (result is bool ok && ok) { Debug.Log($"[SoulCraft] Refresh rate set to {hz} Hz"); return; }
                }
                catch (Exception e) { Debug.LogWarning("[SoulCraft] Refresh rate call failed: " + e.Message); }
            }
        }

        static void SetFoveation(XRDisplaySubsystem display, float level)
        {
            var prop = typeof(XRDisplaySubsystem).GetProperty("foveatedRenderingLevel");
            if (prop != null && prop.CanWrite) { try { prop.SetValue(display, level); } catch { } }
        }

        static IEnumerable<MethodInfo> Candidates(params string[] names)
        {
            foreach (var m in typeof(XRDisplaySubsystem).GetMethods(BindingFlags.Instance | BindingFlags.Public))
                if (names.Contains(m.Name)) yield return m;
            foreach (var asm in AppDomain.CurrentDomain.GetAssemblies())
            {
                string an = asm.GetName().Name;
                if (!an.Contains("XR") && !an.Contains("Oculus") && !an.Contains("Meta")) continue;
                Type[] types;
                try { types = asm.GetTypes(); } catch { continue; }
                foreach (var t in types)
                {
                    if (!t.IsAbstract || !t.IsSealed) continue; // static classes only
                    MethodInfo[] ms;
                    try { ms = t.GetMethods(BindingFlags.Static | BindingFlags.Public); } catch { continue; }
                    foreach (var m in ms) if (names.Contains(m.Name)) yield return m;
                }
            }
        }
    }
}
