using UnityEngine;

namespace SoulCraft
{
    /// <summary>
    /// Blocky humanoid built from a 64x64 (or legacy 64x32) player skin, with separate
    /// pivots for head, body, arms and legs so it can be animated. Local +Z is forward.
    /// </summary>
    public class BlockCharacter : MonoBehaviour
    {
        public const float Px = 1.8f / 32f; // one skin pixel in metres (character is 1.8 m tall)

        public Transform Model { get; private set; }
        public Transform Head { get; private set; }
        public Transform Body { get; private set; }
        public Transform ArmR { get; private set; }
        public Transform ArmL { get; private set; }
        public Transform LegR { get; private set; }
        public Transform LegL { get; private set; }
        public bool Slim { get; private set; }
        public Texture2D Skin { get; private set; }

        Material mat;
        MeshFilter fHead, fBody, fArmR, fArmL, fLegR, fLegL;

        public static BlockCharacter Create(string name, Transform parent, Texture2D skin, bool slim)
        {
            var go = new GameObject(name);
            go.transform.SetParent(parent, false);
            var c = go.AddComponent<BlockCharacter>();
            c.Init();
            c.SetSkin(skin, slim);
            return c;
        }

        void Init()
        {
            mat = Mats.Voxel();
            Model = new GameObject("Model").transform;
            Model.SetParent(transform, false);
            Body = Part("Body", Model, new Vector3(0, 24, 0), out fBody);
            Head = Part("Head", Model, new Vector3(0, 24, 0), out fHead);
            ArmR = Part("Arm R", Model, new Vector3(6, 22, 0), out fArmR);
            ArmL = Part("Arm L", Model, new Vector3(-6, 22, 0), out fArmL);
            LegR = Part("Leg R", Model, new Vector3(2, 12, 0), out fLegR);
            LegL = Part("Leg L", Model, new Vector3(-2, 12, 0), out fLegL);
        }

        Transform Part(string name, Transform parent, Vector3 pivotPx, out MeshFilter mf)
        {
            var go = Mats.MeshObject(name, parent, null, mat);
            go.transform.localPosition = pivotPx * Px;
            mf = go.GetComponent<MeshFilter>();
            return go.transform;
        }

        public void SetSkin(Texture2D skin, bool slim)
        {
            Skin = skin;
            Slim = slim;
            mat.mainTexture = skin;
            int W = skin.width, H = skin.height;
            bool legacy = H == 32;
            int aw = slim ? 3 : 4;
            float armX = 4f + aw / 2f;
            ArmR.localPosition = new Vector3(armX, 22, 0) * Px;
            ArmL.localPosition = new Vector3(-armX, 22, 0) * Px;

            fHead.sharedMesh = Build(b =>
            {
                b.SkinBox(new Vector3(0, 4, 0) * Px, new Vector3(8, 8, 8) * Px, 0, 0, 8, 8, 8, W, H);
                b.SkinBox(new Vector3(0, 4, 0) * Px, new Vector3(9, 9, 9) * Px, 32, 0, 8, 8, 8, W, H);
            });
            fBody.sharedMesh = Build(b =>
            {
                b.SkinBox(new Vector3(0, -6, 0) * Px, new Vector3(8, 12, 4) * Px, 16, 16, 8, 12, 4, W, H);
                if (!legacy) b.SkinBox(new Vector3(0, -6, 0) * Px, new Vector3(8.5f, 12.5f, 4.5f) * Px, 16, 32, 8, 12, 4, W, H);
            });
            fArmR.sharedMesh = Build(b => Limb(b, aw, 40, 16, 40, 32, legacy, W, H, -4));
            fArmL.sharedMesh = Build(b => { if (legacy) Limb(b, aw, 40, 16, 0, 0, true, W, H, -4); else Limb(b, aw, 32, 48, 48, 48, false, W, H, -4); });
            fLegR.sharedMesh = Build(b => Limb(b, 4, 0, 16, 0, 32, legacy, W, H, -6));
            fLegL.sharedMesh = Build(b => { if (legacy) Limb(b, 4, 0, 16, 0, 0, true, W, H, -6); else Limb(b, 4, 16, 48, 0, 48, false, W, H, -6); });
        }

        static void Limb(VoxelBuilder b, int w, int u, int v, int ou, int ov, bool noOverlay, int W, int H, float centreY)
        {
            b.SkinBox(new Vector3(0, centreY, 0) * Px, new Vector3(w, 12, 4) * Px, u, v, w, 12, 4, W, H);
            if (!noOverlay) b.SkinBox(new Vector3(0, centreY, 0) * Px, new Vector3(w + .5f, 12.5f, 4.5f) * Px, ou, ov, w, 12, 4, W, H);
        }

        static Mesh Build(System.Action<VoxelBuilder> f)
        {
            var b = new VoxelBuilder();
            f(b);
            return b.ToMesh();
        }

        /// <summary>Point at the bottom of an arm where held items attach (arm-local space).</summary>
        public static Vector3 HandPoint => new Vector3(0, -9.5f, 0) * Px;

        /// <summary>Adds a child of a part made of flat-coloured boxes (clothes, props).</summary>
        public static GameObject Attach(Transform part, string name, System.Action<VoxelBuilder> build, float emission = 0f)
        {
            var b = new VoxelBuilder();
            build(b);
            var go = Mats.MeshObject(name, part, b.ToMesh(name), Mats.Voxel(null, Color.white, emission));
            return go;
        }

        public void SetVisible(bool v)
        {
            foreach (var r in GetComponentsInChildren<Renderer>(true)) r.enabled = v;
        }
    }
}
