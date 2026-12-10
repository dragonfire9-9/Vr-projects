using System.Collections.Generic;
using UnityEngine;

namespace SoulCraft
{
    /// <summary>Burst of soul-fire cubes (party members loading in / leaving).</summary>
    public class SoulBurst : MonoBehaviour
    {
        class P { public Transform t; public Vector3 v; public float life, max, size; }
        readonly List<P> ps = new List<P>();
        static Mesh cube;

        public static void Spawn(Transform parent, Vector3 worldPos, int count = 26, float power = 1f)
        {
            var go = new GameObject("Soul Burst");
            go.transform.SetParent(parent, true);
            go.transform.position = worldPos;
            var b = go.AddComponent<SoulBurst>();
            if (cube == null) { var vb = new VoxelBuilder(); vb.ColorBox(Vector3.zero, Vector3.one, Color.white); cube = vb.ToMesh("Burst Cube"); }
            var accent = ThemeManager.Get(ThemeRole.Accent);
            for (int i = 0; i < count; i++)
            {
                var mat = Mats.Voxel(null, Color.Lerp(accent, Color.white, Random.value * 0.4f), 2.2f);
                var p = Mats.MeshObject("p", go.transform, cube, mat).transform;
                p.localPosition = Random.insideUnitSphere * 0.25f + Vector3.up * Random.Range(0.1f, 1.6f);
                var dir = (p.localPosition - Vector3.up * 0.9f).normalized;
                b.ps.Add(new P { t = p, v = (dir + Vector3.up * 0.6f) * Random.Range(0.6f, 2.2f) * power, max = Random.Range(0.5f, 1.1f), size = Random.Range(0.03f, 0.07f) });
            }
        }

        void Update()
        {
            float dt = Time.deltaTime;
            bool any = false;
            foreach (var p in ps)
            {
                if (p.life >= p.max) continue;
                any = true;
                p.life += dt;
                p.v *= 1f - 2.2f * dt;
                p.v += Vector3.up * 0.8f * dt;
                p.t.localPosition += p.v * dt;
                float k = 1f - p.life / p.max;
                p.t.localScale = Vector3.one * p.size * k;
                p.t.Rotate(120f * dt, 90f * dt, 0);
                if (p.life >= p.max) p.t.gameObject.SetActive(false);
            }
            if (!any) Destroy(gameObject);
        }
    }

    /// <summary>Cheap camera-facing particles drifting upwards (embers, soul wisps).</summary>
    public class FloatingParticles : MonoBehaviour
    {
        public Vector3 area = new Vector3(6, 3, 6);
        public float speed = 0.12f, size = 0.03f;
        public Camera faceCamera;
        public float intensity = 1f;
        Material mat;
        readonly List<(Transform t, float phase, float speedMul)> ps = new List<(Transform, float, float)>();
        Color baseColor;

        public static FloatingParticles Create(string name, Transform parent, Vector3 centre, Vector3 area, int count, Color color, float size, float speed, Camera cam)
        {
            var go = new GameObject(name);
            go.transform.SetParent(parent, false);
            go.transform.localPosition = centre;
            var f = go.AddComponent<FloatingParticles>();
            f.area = area; f.size = size; f.speed = speed; f.faceCamera = cam; f.baseColor = color;
            f.mat = Mats.Additive(Mats.SoftDot, color);
            var mesh = Mats.Quad(1, 1);
            for (int i = 0; i < count; i++)
            {
                var t = Mats.MeshObject("p", go.transform, mesh, f.mat).transform;
                t.localPosition = new Vector3((Random.value - .5f) * area.x, Random.value * area.y, (Random.value - .5f) * area.z);
                t.localScale = Vector3.one * size * Random.Range(0.5f, 1.4f);
                f.ps.Add((t, Random.value * 10f, Random.Range(0.6f, 1.4f)));
            }
            return f;
        }

        public void SetColor(Color c) { baseColor = c; }

        void Update()
        {
            float dt = Time.deltaTime, time = Time.time;
            var c = baseColor; c.a *= intensity;
            mat.color = c;
            bool visible = intensity > 0.01f;
            for (int i = 0; i < ps.Count; i++)
            {
                var (t, ph, sm) = ps[i];
                if (t.gameObject.activeSelf != visible) t.gameObject.SetActive(visible);
                if (!visible) continue;
                var p = t.localPosition;
                p.y += speed * sm * dt;
                p.x += Mathf.Sin(time * 0.7f + ph) * 0.05f * dt;
                if (p.y > area.y) p = new Vector3((Random.value - .5f) * area.x, 0, (Random.value - .5f) * area.z);
                t.localPosition = p;
                if (faceCamera) t.rotation = Quaternion.LookRotation(t.position - faceCamera.transform.position);
            }
        }
    }

    /// <summary>Flickering soul-fire block (lanterns / campfire). Brightness follows night.</summary>
    public class SoulFlame : MonoBehaviour
    {
        public float night;
        Material mat;
        Transform[] tongues;
        float seed;

        public static SoulFlame Create(Transform parent, Vector3 pos, float scale)
        {
            var go = new GameObject("Soul Flame");
            go.transform.SetParent(parent, false);
            go.transform.localPosition = pos;
            var f = go.AddComponent<SoulFlame>();
            f.seed = Random.value * 10f;
            f.mat = Mats.Voxel(null, new Color(0.3f, 0.9f, 0.9f), 1f);
            var vb = new VoxelBuilder(); vb.ColorBox(Vector3.zero, Vector3.one, Color.white);
            var mesh = vb.ToMesh("Flame");
            f.tongues = new Transform[4];
            for (int i = 0; i < 4; i++)
            {
                var t = Mats.MeshObject("tongue", go.transform, mesh, f.mat).transform;
                t.localPosition = new Vector3((i % 2 - .5f) * 0.08f, 0, (i / 2 - .5f) * 0.08f) * scale;
                f.tongues[i] = t;
            }
            go.transform.localScale = Vector3.one * scale;
            return f;
        }

        void Update()
        {
            float time = Time.time + seed;
            mat.SetFloat("_Emission", Mathf.Lerp(0.6f, 2.4f, night) * (0.85f + Mathf.PerlinNoise(time * 6f, 0) * 0.3f));
            for (int i = 0; i < tongues.Length; i++)
            {
                float h = 0.14f + Mathf.PerlinNoise(time * 4f + i * 3.1f, i) * 0.16f;
                tongues[i].localScale = new Vector3(0.07f, h, 0.07f);
                tongues[i].localPosition = new Vector3(tongues[i].localPosition.x, h * 0.5f, tongues[i].localPosition.z);
            }
        }
    }
}
