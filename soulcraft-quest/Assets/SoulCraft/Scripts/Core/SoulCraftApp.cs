using UnityEngine;
using UnityEngine.EventSystems;

namespace SoulCraft
{
    /// <summary>
    /// Entry point. The scene only needs one GameObject with this component;
    /// everything else (rig, room, living background, launcher, keyboard) is built here.
    /// </summary>
    public class SoulCraftApp : MonoBehaviour
    {
        void Awake()
        {
            Application.runInBackground = true;
            Screen.sleepTimeout = SleepTimeout.NeverSleep;
            Save.Load();
            ThemeManager.ApplyFromSettings();
            var s = Save.Data.settings;
            Tween.SpeedScale = s.reduceMotion ? 0f : s.animationSpeed;

            // Input
            var es = new GameObject("EventSystem");
            es.transform.SetParent(transform, false);
            es.AddComponent<EventSystem>();
            es.AddComponent<LaserInputModule>();

            var rig = XRRig.Build(transform);
            gameObject.AddComponent<PerformanceManager>();

            BuildRoom(rig);
            BackdropDirector.Build(transform, rig.Head);

            var ui = LauncherUI.Build(rig.Origin);
            Pages.Register(ui);
            ui.Finish();
            VRKeyboard.Build(transform, ui.Root);

            HookParty();
            SignInFlow.Hook();
            _ = VersionService.Refresh();
        }

        void Update()
        {
            Party.Service.Tick(Time.unscaledDeltaTime);
            var rig = XRRig.Instance;
            // Menu / B button closes the keyboard
            if (rig != null && rig.XRActive && (rig.Left.primaryDown || rig.Right.primaryDown)) VRKeyboard.Hide();
        }

        static void HookParty()
        {
            var p = Party.Service;
            p.Notice += msg => Toast.Show(msg);
            p.MemberJoined += m => { if (!m.isLocal) BackdropDirector.Instance?.AddPartyMember(m.name); UISound.Chime(); };
            p.MemberLeft += m => BackdropDirector.Instance?.RemovePartyMember(m.name);
        }

        /// <summary>A dark, calm room with a glowing floor ring and drifting soul wisps.</summary>
        static void BuildRoom(XRRig rig)
        {
            var room = new GameObject("Room").transform;
            room.SetParent(rig.transform, false);

            var floorTex = new Texture2D(256, 256, TextureFormat.RGBA32, false) { wrapMode = TextureWrapMode.Clamp };
            for (int y = 0; y < 256; y++)
                for (int x = 0; x < 256; x++)
                {
                    float d = Vector2.Distance(new Vector2(x, y), new Vector2(128, 128)) / 128f;
                    float ring = Mathf.Exp(-Mathf.Pow((d - 0.42f) * 22f, 2)) * 0.7f + Mathf.Exp(-Mathf.Pow((d - 0.75f) * 30f, 2)) * 0.25f;
                    float grid = ((x % 16 == 0) || (y % 16 == 0)) ? 0.08f * Mathf.Clamp01(1f - d) : 0f;
                    float a = Mathf.Clamp01(ring + grid) * Mathf.Clamp01((1f - d) * 3f);
                    floorTex.SetPixel(x, y, new Color(1, 1, 1, a));
                }
            floorTex.Apply();
            var floor = Mats.MeshObject("Floor Glow", room, Mats.Quad(6, 6), Mats.Additive(floorTex, ThemeManager.Get(ThemeRole.Accent).WithA(0.5f)));
            floor.transform.localRotation = Quaternion.Euler(90, 0, 0);
            floor.transform.localPosition = new Vector3(0, 0.002f, 0);
            var floorMat = floor.GetComponent<MeshRenderer>().sharedMaterial;
            ThemeManager.Changed += () => floorMat.color = ThemeManager.Get(ThemeRole.Accent).WithA(0.5f);

            var wisps = FloatingParticles.Create("Room Wisps", room, new Vector3(0, 0, 0.5f), new Vector3(7, 3.2f, 7), 46,
                ThemeManager.Get(ThemeRole.Accent).WithA(0.45f), 0.025f, 0.07f, rig.Head);
            ThemeManager.Changed += () => wisps.SetColor(ThemeManager.Get(ThemeRole.Accent).WithA(0.45f));
        }
    }
}
