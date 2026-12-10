using System.Collections.Generic;
using UnityEngine;

namespace SoulCraft
{
    /// <summary>Material + procedural texture helpers. Shaders live in Resources/Shaders so they ship in builds.</summary>
    public static class Mats
    {
        static readonly Dictionary<string, Shader> shaders = new Dictionary<string, Shader>();

        static Shader S(string name)
        {
            if (!shaders.TryGetValue(name, out var s) || s == null)
            {
                s = Resources.Load<Shader>("Shaders/" + name) ?? Shader.Find("SoulCraft/" + name);
                if (s == null) Debug.LogError("[SoulCraft] Missing shader " + name);
                shaders[name] = s;
            }
            return s;
        }

        public static Material Voxel(Texture tex = null, Color? tint = null, float emission = 0f)
        {
            var m = new Material(S("Voxel")) { enableInstancing = true };
            if (tex) m.mainTexture = tex;
            m.color = tint ?? Color.white;
            m.SetFloat("_Emission", emission);
            return m;
        }

        public static Material Unlit(Texture tex = null, Color? c = null) => Make("Unlit", tex, c);
        public static Material Alpha(Texture tex = null, Color? c = null) => Make("UnlitAlpha", tex, c);
        public static Material Additive(Texture tex = null, Color? c = null) => Make("Additive", tex, c);
        public static Material Sky() => new Material(S("Sky"));

        static Material Make(string shader, Texture tex, Color? c)
        {
            var m = new Material(S(shader)) { enableInstancing = true };
            if (tex) m.mainTexture = tex;
            m.color = c ?? Color.white;
            return m;
        }

        static Texture2D softDot;
        /// <summary>Round soft-edged dot for glows, cursors and particles.</summary>
        public static Texture2D SoftDot
        {
            get
            {
                if (softDot) return softDot;
                const int n = 64;
                softDot = new Texture2D(n, n, TextureFormat.RGBA32, false) { wrapMode = TextureWrapMode.Clamp };
                var px = new Color32[n * n];
                for (int y = 0; y < n; y++)
                    for (int x = 0; x < n; x++)
                    {
                        float d = Vector2.Distance(new Vector2(x + .5f, y + .5f), new Vector2(n / 2f, n / 2f)) / (n / 2f);
                        float a = Mathf.Clamp01(1f - d);
                        a = a * a * (3f - 2f * a);
                        px[y * n + x] = new Color32(255, 255, 255, (byte)(a * 255));
                    }
                softDot.SetPixels32(px);
                softDot.Apply();
                return softDot;
            }
        }

        public static Mesh Quad(float w = 1f, float h = 1f)
        {
            var m = new Mesh();
            m.vertices = new[] { new Vector3(-w / 2, -h / 2), new Vector3(w / 2, -h / 2), new Vector3(w / 2, h / 2), new Vector3(-w / 2, h / 2) };
            m.uv = new[] { new Vector2(0, 0), new Vector2(1, 0), new Vector2(1, 1), new Vector2(0, 1) };
            m.triangles = new[] { 0, 2, 1, 0, 3, 2 };
            m.colors = new[] { Color.white, Color.white, Color.white, Color.white };
            m.RecalculateNormals();
            m.RecalculateBounds();
            return m;
        }

        public static GameObject MeshObject(string name, Transform parent, Mesh mesh, Material mat)
        {
            var go = new GameObject(name);
            go.transform.SetParent(parent, false);
            go.AddComponent<MeshFilter>().sharedMesh = mesh;
            var r = go.AddComponent<MeshRenderer>();
            r.sharedMaterial = mat;
            r.shadowCastingMode = UnityEngine.Rendering.ShadowCastingMode.Off;
            r.receiveShadows = false;
            return go;
        }
    }
}
