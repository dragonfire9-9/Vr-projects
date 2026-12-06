using System.Collections.Generic;
using UnityEngine;

namespace SoulCraft
{
    /// <summary>
    /// The animated "living background": a small blocky world rendered by its own camera
    /// onto a big cinema screen behind the launcher panel. Rendering it to a screen (instead
    /// of moving the player) keeps the camera pans comfortable in VR.
    ///
    /// Story: before sign-in the Wanderer stands breathing in daylight. On sign-in the sky
    /// turns to night, he looks to his left and the shot slides over to the player's own
    /// avatar in a black cloak, scythe in one hand and a dripping severed head in the other.
    /// Party members load in beside the avatar, startled at first, then serious.
    /// </summary>
    public class BackdropDirector : MonoBehaviour
    {
        public static BackdropDirector Instance { get; private set; }

        static readonly Vector3 WorldOffset = new Vector3(0, -1000, 0); // far outside the head camera's range
        const float CamXDay = 1.9f, AvatarX = 6f, CamXNight = AvatarX + 1.9f;

        Transform world;
        Camera cam;
        RenderTexture rt;
        GameObject screen, screenFrame;
        Material skyMat;
        Transform sun, moon, skyRoot;
        Material starMat, sunMat, moonMat;
        readonly List<SoulFlame> flames = new List<SoulFlame>();
        FloatingParticles wisps;

        BlockCharacter wanderer, avatar;
        CharacterAnimator wanderAnim, avatarAnim;
        ReaperOutfit.Parts outfit;
        readonly Dictionary<string, (BlockCharacter c, CharacterAnimator a, int slot)> party = new Dictionary<string, (BlockCharacter, CharacterAnimator, int)>();
        static readonly Vector3[] Slots = { new Vector3(AvatarX + 1.25f, 0, 0.9f), new Vector3(AvatarX - 1.15f, 0, 1.1f), new Vector3(AvatarX + 2.45f, 0, 1.9f) };

        float night, camX = CamXDay, camLook;
        public bool AvatarRevealed { get; private set; }

        public static BackdropDirector Build(Transform parent, Camera headCam)
        {
            var go = new GameObject("Backdrop");
            go.transform.SetParent(parent, false);
            var d = go.AddComponent<BackdropDirector>();
            d.Setup(headCam);
            return d;
        }

        void Setup(Camera headCam)
        {
            Instance = this;
            world = new GameObject("Backdrop World").transform;
            world.SetParent(transform, false);
            world.position = WorldOffset;

            // ---- Camera + render texture ----
            var camGo = new GameObject("Backdrop Camera");
            camGo.transform.SetParent(world, false);
            cam = camGo.AddComponent<Camera>();
            cam.fieldOfView = 40f;
            cam.nearClipPlane = 0.1f;
            cam.farClipPlane = 200f;
            cam.clearFlags = CameraClearFlags.SolidColor;
            cam.backgroundColor = Color.black;
            cam.stereoTargetEye = StereoTargetEyeMask.None;
            ApplyQuality();

            // ---- Sky ----
            skyRoot = new GameObject("Sky").transform;
            skyRoot.SetParent(camGo.transform, false);
            var dome = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            Destroy(dome.GetComponent<Collider>());
            dome.name = "Sky Dome";
            dome.transform.SetParent(skyRoot, false);
            dome.transform.localScale = Vector3.one * 160f;
            skyMat = Mats.Sky();
            dome.GetComponent<MeshRenderer>().sharedMaterial = skyMat;
            skyRoot.gameObject.AddComponent<KeepUpright>();

            sunMat = Mats.Additive(Mats.SoftDot, new Color(1f, 0.95f, 0.8f));
            moonMat = Mats.Additive(Mats.SoftDot, new Color(0.75f, 0.85f, 1f));
            sun = Mats.MeshObject("Sun", skyRoot, Mats.Quad(14, 14), sunMat).transform;
            moon = Mats.MeshObject("Moon", skyRoot, Mats.Quad(8, 8), moonMat).transform;
            var moonDisc = BlockCharacter.Attach(moon, "Moon Disc", b => b.ColorBox(Vector3.zero, new Vector3(2.6f, 2.6f, 0.1f), new Color(0.9f, 0.93f, 1f)), emission: 1.5f);
            moonDisc.transform.localPosition = new Vector3(0, 0, 0.5f);
            BuildStars();

            BuildTerrain();
            BuildProps();

            // ---- Characters ----
            wanderer = BlockCharacter.Create("Wanderer", world, SkinFactory.Make(SkinFactory.Look.Wanderer), false);
            wanderer.transform.localPosition = new Vector3(0, 0, 0);
            wanderer.transform.localRotation = Quaternion.Euler(0, 180f + 12f, 0); // facing the camera, slightly turned
            wanderAnim = wanderer.gameObject.AddComponent<CharacterAnimator>();
            wanderAnim.character = wanderer;

            avatar = BlockCharacter.Create("Player Avatar", world, SkinFactory.Make(SkinFactory.Look.Reaper), false);
            avatar.transform.localPosition = new Vector3(AvatarX, 0, 0);
            avatar.transform.localRotation = Quaternion.Euler(0, 180f - 14f, 0);
            avatarAnim = avatar.gameObject.AddComponent<CharacterAnimator>();
            avatarAnim.character = avatar;
            avatarAnim.breathRate = 0.9f;
            outfit = ReaperOutfit.Apply(avatar, avatarAnim, avatar.transform);

            wisps = FloatingParticles.Create("Soul Wisps", world, new Vector3(AvatarX, 0, 1f), new Vector3(7, 3.5f, 5), 40,
                new Color(0.35f, 0.95f, 0.95f, 0.8f), 0.05f, 0.18f, cam);

            // ---- Screen in the player's space ----
            BuildScreen();
            SetNight(0f);
            UpdateCamera();
        }

        public void ApplyQuality()
        {
            int q = Mathf.Clamp(Save.Data.settings.backdropQuality, 0, 2);
            int w = q == 0 ? 1280 : q == 1 ? 1600 : 2048;
            int h = w * 9 / 16;
            if (rt != null && rt.width == w) return;
            var old = rt;
            rt = new RenderTexture(w, h, 24, RenderTextureFormat.ARGB32) { antiAliasing = q == 2 ? 4 : 2, name = "Backdrop RT" };
            rt.Create();
            cam.targetTexture = rt;
            if (screen) screen.GetComponent<MeshRenderer>().sharedMaterial.mainTexture = rt;
            if (old) { old.Release(); Destroy(old); }
        }

        void BuildScreen()
        {
            float w = 7.2f, h = w * 9f / 16f;
            screen = Mats.MeshObject("Backdrop Screen", transform, CurvedQuad(w, h, 10f, 24), Mats.Unlit(rt));
            screen.transform.localPosition = new Vector3(0, 1.55f, 4.3f);

            // Soft vignette so the screen melts into the dark room
            var vig = new Texture2D(128, 72, TextureFormat.RGBA32, false) { wrapMode = TextureWrapMode.Clamp };
            for (int y = 0; y < 72; y++)
                for (int x = 0; x < 128; x++)
                {
                    float dx = Mathf.Abs(x / 127f - .5f) * 2f, dy = Mathf.Abs(y / 71f - .5f) * 2f;
                    float edge = Mathf.Max(Mathf.SmoothStep(0.72f, 1f, dx), Mathf.SmoothStep(0.62f, 1f, dy));
                    vig.SetPixel(x, y, new Color(0.02f, 0.025f, 0.04f, edge));
                }
            vig.Apply();
            screenFrame = Mats.MeshObject("Screen Vignette", screen.transform, CurvedQuad(w * 1.001f, h * 1.001f, 10f, 24), Mats.Alpha(vig));
            screenFrame.transform.localPosition = new Vector3(0, 0, -0.01f);
        }

        /// <summary>Gently curved screen mesh (curves towards the viewer at the sides).</summary>
        static Mesh CurvedQuad(float w, float h, float radius, int seg)
        {
            var m = new Mesh();
            var v = new List<Vector3>(); var uv = new List<Vector2>(); var t = new List<int>(); var c = new List<Color>();
            float arc = w / radius;
            for (int i = 0; i <= seg; i++)
            {
                float u = i / (float)seg, a = (u - .5f) * arc;
                float x = Mathf.Sin(a) * radius, z = radius - Mathf.Cos(a) * radius;
                v.Add(new Vector3(x, -h / 2, -z)); uv.Add(new Vector2(u, 0)); c.Add(Color.white);
                v.Add(new Vector3(x, h / 2, -z)); uv.Add(new Vector2(u, 1)); c.Add(Color.white);
                if (i < seg) { int k = i * 2; t.AddRange(new[] { k, k + 1, k + 3, k, k + 3, k + 2 }); }
            }
            m.SetVertices(v); m.SetUVs(0, uv); m.SetTriangles(t, 0); m.SetColors(c);
            m.RecalculateNormals(); m.RecalculateBounds();
            return m;
        }

        void BuildStars()
        {
            var v = new List<Vector3>(); var uv = new List<Vector2>(); var t = new List<int>(); var c = new List<Color>();
            var rng = new System.Random(7);
            for (int i = 0; i < 260; i++)
            {
                var dir = new Vector3((float)rng.NextDouble() * 2 - 1, (float)rng.NextDouble() * 0.9f + 0.08f, (float)rng.NextDouble() * 2 - 1).normalized;
                var p = dir * 75f;
                var right = Vector3.Cross(Vector3.up, dir).normalized; var up = Vector3.Cross(dir, right);
                float s = 0.12f + (float)rng.NextDouble() * 0.3f;
                int k = v.Count;
                v.Add(p - right * s - up * s); v.Add(p + right * s - up * s); v.Add(p + right * s + up * s); v.Add(p - right * s + up * s);
                uv.Add(new Vector2(0, 0)); uv.Add(new Vector2(1, 0)); uv.Add(new Vector2(1, 1)); uv.Add(new Vector2(0, 1));
                var col = Color.white * (0.4f + (float)rng.NextDouble() * 0.6f); col.a = 1;
                for (int q = 0; q < 4; q++) c.Add(col);
                t.AddRange(new[] { k, k + 2, k + 1, k, k + 3, k + 2 });
            }
            var m = new Mesh(); m.SetVertices(v); m.SetUVs(0, uv); m.SetColors(c); m.SetTriangles(t, 0); m.RecalculateBounds();
            starMat = Mats.Additive(Mats.SoftDot, Color.clear);
            Mats.MeshObject("Stars", skyRoot, m, starMat);
        }

        // ---------------- World ----------------
        static float HeightAt(int x, int z)
        {
            if (z < 4) return 0;
            float n = Mathf.PerlinNoise(x * 0.13f + 3.1f, z * 0.13f + 7.7f);
            float rise = Mathf.Clamp01((z - 4) / 9f);
            return Mathf.Floor(n * 6f * rise + rise * 3f);
        }

        void BuildTerrain()
        {
            var b = new VoxelBuilder();
            var rng = new System.Random(42);
            Color Grass() => Color.HSVToRGB(0.27f + (float)rng.NextDouble() * 0.03f, 0.55f, 0.55f + (float)rng.NextDouble() * 0.08f);
            Color Dirt() => Color.HSVToRGB(0.07f, 0.45f, 0.38f + (float)rng.NextDouble() * 0.05f);
            for (int x = -12; x <= 24; x++)
                for (int z = -4; z <= 22; z++)
                {
                    float h = HeightAt(x, z);
                    // column from h-3 up to h, top face at y = h
                    float lowest = Mathf.Min(h, Mathf.Min(HeightAt(x - 1, z), HeightAt(x + 1, z), Mathf.Min(HeightAt(x, z - 1), HeightAt(x, z + 1))));
                    for (float y = h; y > lowest - 1f && y > h - 4f; y--)
                    {
                        bool top = y == h;
                        b.ColorBox(new Vector3(x, y - 0.5f, z), Vector3.one, top ? Grass() : Dirt(), skipBottom: true);
                    }
                    // Flowers & tall grass
                    if (z < 4 && rng.NextDouble() < 0.09 && Mathf.Abs(x - AvatarX) > 1.2f && Mathf.Abs(x) > 1.2f)
                    {
                        var col = rng.NextDouble() < 0.5 ? new Color(0.95f, 0.85f, 0.25f) : new Color(0.85f, 0.25f, 0.3f);
                        if (rng.NextDouble() < 0.5) col = new Color(0.35f, 0.62f, 0.3f);
                        b.ColorBox(new Vector3(x + (float)rng.NextDouble() * .6f - .3f, 0.15f, z + (float)rng.NextDouble() * .6f - .3f), new Vector3(0.12f, 0.3f, 0.12f), col);
                    }
                }
            Mats.MeshObject("Terrain", world, b.ToMesh("Terrain"), Mats.Voxel());
        }

        void BuildProps()
        {
            var b = new VoxelBuilder();
            void Tree(int x, int z, int trunk)
            {
                float g = HeightAt(x, z);
                var bark = new Color(0.36f, 0.26f, 0.16f);
                var leaf = Color.HSVToRGB(0.3f, 0.6f, 0.38f);
                for (int i = 0; i < trunk; i++) b.ColorBox(new Vector3(x, g + i + 0.5f, z), Vector3.one, bark);
                for (int lx = -2; lx <= 2; lx++)
                    for (int lz = -2; lz <= 2; lz++)
                        for (int ly = 0; ly < 2; ly++)
                            if (!(Mathf.Abs(lx) == 2 && Mathf.Abs(lz) == 2) && !(lx == 0 && lz == 0 && ly == 0))
                                b.ColorBox(new Vector3(x + lx, g + trunk - 1 + ly + 0.5f, z + lz), Vector3.one, leaf * (0.9f + 0.1f * ((lx + lz + ly) & 1)));
                for (int lx = -1; lx <= 1; lx++)
                    for (int lz = -1; lz <= 1; lz++)
                        b.ColorBox(new Vector3(x + lx, g + trunk + 1.5f, z + lz), Vector3.one, leaf);
            }
            Tree(-5, 6, 5); Tree(3, 9, 4); Tree(-9, 3, 5); Tree(11, 7, 5); Tree(16, 4, 4); Tree(20, 10, 5);
            Mats.MeshObject("Trees", world, b.ToMesh("Trees"), Mats.Voxel());

            // Soul lanterns near the avatar's spot (they wake up at night)
            var post = new VoxelBuilder();
            foreach (var px in new[] { AvatarX - 1.9f, AvatarX + 3.4f })
            {
                post.ColorBox(new Vector3(px, 0.9f, 0.6f), new Vector3(0.12f, 1.8f, 0.12f), new Color(0.2f, 0.18f, 0.2f));
                post.ColorBox(new Vector3(px, 1.82f, 0.6f), new Vector3(0.3f, 0.06f, 0.3f), new Color(0.15f, 0.14f, 0.16f));
                flames.Add(SoulFlame.Create(world, new Vector3(px, 1.85f, 0.6f), 1f));
            }
            // Soul campfire in front of the avatar
            post.ColorBox(new Vector3(AvatarX + 0.9f, 0.08f, -0.9f), new Vector3(0.6f, 0.12f, 0.15f), new Color(0.3f, 0.2f, 0.12f));
            post.ColorBox(new Vector3(AvatarX + 0.9f, 0.08f, -0.9f), new Vector3(0.15f, 0.12f, 0.6f), new Color(0.27f, 0.18f, 0.11f));
            flames.Add(SoulFlame.Create(world, new Vector3(AvatarX + 0.9f, 0.12f, -0.9f), 1.6f));
            Mats.MeshObject("Lantern Posts", world, post.ToMesh("Posts"), Mats.Voxel());
        }

        // ---------------- Day / night ----------------
        static readonly Color DayTop = new Color(0.30f, 0.54f, 0.95f), DayHorizon = new Color(0.72f, 0.84f, 0.98f);
        static readonly Color DuskTop = new Color(0.28f, 0.24f, 0.5f), DuskHorizon = new Color(0.98f, 0.52f, 0.32f);
        static readonly Color NightTop = new Color(0.015f, 0.02f, 0.06f), NightHorizon = new Color(0.05f, 0.08f, 0.16f);

        static Color Tri(Color a, Color b, Color c, float t) => t < .5f ? Color.Lerp(a, b, t * 2f) : Color.Lerp(b, c, t * 2f - 1f);

        public void SetNight(float n)
        {
            night = Mathf.Clamp01(n);
            var top = Tri(DayTop, DuskTop, NightTop, night);
            var hor = Tri(DayHorizon, DuskHorizon, NightHorizon, night);
            skyMat.SetColor("_Top", top);
            skyMat.SetColor("_Horizon", hor);
            skyMat.SetColor("_Bottom", hor * 0.6f);

            float sunElev = Mathf.Lerp(38f, -14f, Mathf.Clamp01(night * 1.4f));
            float moonElev = Mathf.Lerp(-12f, 32f, Mathf.Clamp01(night * 1.5f - 0.4f));
            var sunDir = Quaternion.Euler(-sunElev, -35f, 0) * Vector3.forward;
            var moonDir = Quaternion.Euler(-moonElev, 30f, 0) * Vector3.forward;
            sun.localPosition = sunDir * 70f; sun.localRotation = Quaternion.LookRotation(sunDir);
            moon.localPosition = moonDir * 70f; moon.localRotation = Quaternion.LookRotation(moonDir);
            sunMat.color = new Color(1f, Mathf.Lerp(0.95f, 0.6f, night), Mathf.Lerp(0.8f, 0.4f, night), Mathf.Clamp01(1.2f - night * 1.5f));
            moonMat.color = new Color(0.75f, 0.85f, 1f, Mathf.Clamp01(night * 1.6f - 0.5f) * 0.8f);
            starMat.color = new Color(1, 1, 1, Mathf.Clamp01(night * 1.8f - 0.8f));
            skyMat.SetColor("_Glow", new Color(1f, 0.55f, 0.3f));
            skyMat.SetVector("_GlowDir", sunDir);
            skyMat.SetFloat("_GlowAmount", Mathf.Sin(night * Mathf.PI) * 0.9f);

            var lightDir = night < 0.55f ? sunDir : moonDir;
            Shader.SetGlobalVector("_SC_SunDir", lightDir + Vector3.up * 0.4f);
            Shader.SetGlobalColor("_SC_LightColor", Tri(new Color(1f, 0.95f, 0.86f), new Color(1f, 0.6f, 0.4f), new Color(0.3f, 0.38f, 0.6f), night));
            Shader.SetGlobalColor("_SC_Ambient", Tri(new Color(0.52f, 0.56f, 0.64f), new Color(0.42f, 0.34f, 0.4f), new Color(0.1f, 0.12f, 0.2f), night));
            Shader.SetGlobalColor("_SC_FogColor", hor);
            Shader.SetGlobalVector("_SC_FogParams", new Vector4(22f, 70f, 0, 0));

            foreach (var f in flames) f.night = night;
            if (wisps) wisps.intensity = Mathf.Clamp01(night * 1.5f - 0.4f);
        }

        // ---------------- Sequences ----------------
        public void SetAvatarSkin(Texture2D skin, bool slim)
        {
            if (skin == null) skin = SkinFactory.Make(SkinFactory.Look.Reaper);
            avatar.SetSkin(skin, slim);
        }

        public void PlaySignIn(bool instant)
        {
            AvatarRevealed = true;
            if (instant)
            {
                Tween.Kill("bd-night"); Tween.Kill("bd-pan");
                SetNight(1f); camX = CamXNight; wanderAnim.lookYaw = -55f;
                return;
            }
            Tween.To("bd-night", 2.8f, t => SetNight(t), Ease.InOutSine);
            Tween.To("bd-look", 0.01f, null, Ease.Linear, () => { wanderAnim.lookYaw = -58f; wanderAnim.lookPitch = 4f; }, delay: 2.3f);
            float from = camX;
            Tween.To("bd-pan", 2.6f, t => camX = Mathf.Lerp(from, CamXNight, t), Ease.InOutCubic, () =>
            {
                avatarAnim.lookPitch = -6f; // looks up at you
                avatarAnim.lookYaw = 6f;
            }, delay: 3.3f);
        }

        public void PlaySignOut()
        {
            AvatarRevealed = false;
            float from = camX, n0 = night;
            avatarAnim.lookPitch = 0; avatarAnim.lookYaw = 0;
            Tween.To("bd-pan", 2.2f, t => camX = Mathf.Lerp(from, CamXDay, t), Ease.InOutCubic);
            Tween.To("bd-night", 2.4f, t => SetNight(Mathf.Lerp(n0, 0f, t)), Ease.InOutSine, delay: 0.6f);
            Tween.To("bd-look", 0.01f, null, Ease.Linear, () => { wanderAnim.lookYaw = 0f; wanderAnim.lookPitch = 0f; }, delay: 1.4f);
        }

        // ---------------- Party ----------------
        public void AddPartyMember(string name)
        {
            if (party.ContainsKey(name)) return;
            int slot = 0;
            while (slot < Slots.Length && IsSlotUsed(slot)) slot++;
            if (slot >= Slots.Length) return;

            var c = BlockCharacter.Create("Party: " + name, world, SkinFactory.Make(SkinFactory.Look.Friend, name.GetHashCode()), false);
            c.transform.localPosition = Slots[slot];
            float yawToAvatar = Slots[slot].x > AvatarX ? -22f : 22f;
            c.transform.localRotation = Quaternion.Euler(0, 180f + yawToAvatar, 0);
            var a = c.gameObject.AddComponent<CharacterAnimator>();
            a.character = c;
            party[name] = (c, a, slot);

            c.transform.localScale = Vector3.zero;
            SoulBurst.Spawn(world, c.transform.position, 30, 1f);
            Tween.To(c, 0.55f, t => { if (c) c.transform.localScale = Vector3.one * t; }, Ease.OutBack, () => a.PlayFrightThenSerious(), delay: 0.12f);
            LoadRealSkin(name, c);
        }

        async void LoadRealSkin(string name, BlockCharacter c)
        {
            var skin = await SkinService.ForUsername(name);
            if (skin.HasValue && c != null) c.SetSkin(skin.Value.texture, skin.Value.slim);
        }

        bool IsSlotUsed(int s) { foreach (var kv in party) if (kv.Value.slot == s) return true; return false; }

        public void RemovePartyMember(string name)
        {
            if (!party.TryGetValue(name, out var p)) return;
            party.Remove(name);
            SoulBurst.Spawn(world, p.c.transform.position, 18, 0.7f);
            var c = p.c;
            Tween.To(c, 0.35f, t => { if (c) c.transform.localScale = Vector3.one * (1f - t); }, Ease.InCubic, () => { if (c) Destroy(c.gameObject); });
        }

        public void ClearParty() { foreach (var n in new List<string>(party.Keys)) RemovePartyMember(n); }

        // ---------------- Per frame ----------------
        void LateUpdate()
        {
            bool show = Save.Data.settings.showBackdrop;
            if (cam.enabled != show) { cam.enabled = show; screen.SetActive(show); }
            if (!show) return;
            UpdateCamera();
        }

        void UpdateCamera()
        {
            // Subtle handheld drift keeps the shot alive.
            float t = Time.time;
            float drift = Save.Data.settings.reduceMotion ? 0f : 1f;
            camLook = Mathf.Sin(t * 0.21f) * 0.06f * drift;
            var pos = new Vector3(camX + Mathf.Sin(t * 0.13f) * 0.05f * drift, 1.5f + Mathf.Sin(t * 0.17f) * 0.03f * drift, -5.4f);
            cam.transform.localPosition = pos;
            cam.transform.localRotation = Quaternion.LookRotation(new Vector3(camX + camLook, 1.05f, 0f) - pos);
        }
    }

    /// <summary>Keeps the sky dome level while the backdrop camera tilts.</summary>
    public class KeepUpright : MonoBehaviour
    {
        void LateUpdate() { transform.rotation = Quaternion.identity; }
    }
}
