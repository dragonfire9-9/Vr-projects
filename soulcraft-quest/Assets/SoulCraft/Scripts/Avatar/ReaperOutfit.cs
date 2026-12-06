using System.Collections.Generic;
using UnityEngine;

namespace SoulCraft
{
    /// <summary>
    /// Dresses a BlockCharacter as the signed-in player's avatar: black hooded cloak with
    /// soul-fire trim and a cape, a scythe in the right hand and a severed head in the left
    /// that slowly drips blood (can be turned off in Settings &gt; Appearance).
    /// </summary>
    public static class ReaperOutfit
    {
        static readonly Color Cloak = new Color(0.055f, 0.05f, 0.075f);
        static readonly Color CloakHi = new Color(0.09f, 0.08f, 0.12f);

        public class Parts
        {
            public Transform cape;
            public Transform heldHead;
            public BloodDrips blood;
            public List<GameObject> all = new List<GameObject>();
        }

        public static Parts Apply(BlockCharacter c, CharacterAnimator anim, Transform groundRef)
        {
            float P = BlockCharacter.Px;
            var parts = new Parts();
            float aw = c.Slim ? 3f : 4f;

            // Hood (open at the front)
            parts.all.Add(BlockCharacter.Attach(c.Head, "Hood", b =>
            {
                b.ColorBox(new Vector3(0, 8.7f, -0.3f) * P, new Vector3(9.8f, 1.3f, 9.2f) * P, Cloak);
                b.ColorBox(new Vector3(0, 4.2f, -4.7f) * P, new Vector3(9.8f, 9.6f, 1.2f) * P, Cloak);
                b.ColorBox(new Vector3(4.7f, 4.2f, -0.3f) * P, new Vector3(1.2f, 9.6f, 9.2f) * P, CloakHi);
                b.ColorBox(new Vector3(-4.7f, 4.2f, -0.3f) * P, new Vector3(1.2f, 9.6f, 9.2f) * P, CloakHi);
                b.ColorBox(new Vector3(0, 7.95f, 4.1f) * P, new Vector3(9.8f, 1.1f, 1.0f) * P, Cloak);
                b.ColorBox(new Vector3(0, 10.0f, -2.5f) * P, new Vector3(5f, 1.6f, 4f) * P, Cloak); // peak
            }));
            parts.all.Add(BlockCharacter.Attach(c.Head, "Hood Trim", b =>
            {
                b.ColorBox(new Vector3(0, 8.55f, 4.65f) * P, new Vector3(9.9f, .25f, .2f) * P, new Color(0.31f, 0.89f, 0.88f));
                b.ColorBox(new Vector3(5.35f, 4.2f, 3.9f) * P, new Vector3(.2f, 8.6f, .3f) * P, new Color(0.31f, 0.89f, 0.88f));
                b.ColorBox(new Vector3(-5.35f, 4.2f, 3.9f) * P, new Vector3(.2f, 8.6f, .3f) * P, new Color(0.31f, 0.89f, 0.88f));
            }, emission: 1.2f));

            // Robe over body, sleeves, skirt
            parts.all.Add(BlockCharacter.Attach(c.Body, "Robe", b =>
            {
                b.ColorBox(new Vector3(0, -6, 0) * P, new Vector3(8.9f, 12.6f, 4.9f) * P, Cloak);
                b.ColorBox(new Vector3(0, -15.2f, 0) * P, new Vector3(9.4f, 6.6f, 5.4f) * P, Cloak);
                b.ColorBox(new Vector3(0, -11.2f, 2.5f) * P, new Vector3(8.95f, .8f, .3f) * P, new Color(0.18f, 0.14f, 0.1f)); // belt
                b.ColorBox(new Vector3(0, -1.0f, 0) * P, new Vector3(9.6f, 2.0f, 5.6f) * P, CloakHi); // mantle
            }));
            parts.all.Add(BlockCharacter.Attach(c.ArmR, "Sleeve R", b => b.ColorBox(new Vector3(0, -3.2f, 0) * P, new Vector3(aw + 1f, 10.6f, 5f) * P, Cloak)));
            parts.all.Add(BlockCharacter.Attach(c.ArmL, "Sleeve L", b => b.ColorBox(new Vector3(0, -3.2f, 0) * P, new Vector3(aw + 1f, 10.6f, 5f) * P, Cloak)));

            // Cape with its own pivot at the shoulders so it can sway
            var capePivot = new GameObject("Cape Pivot").transform;
            capePivot.SetParent(c.Body, false);
            capePivot.localPosition = new Vector3(0, -0.5f, -2.7f) * P;
            parts.all.Add(BlockCharacter.Attach(capePivot, "Cape", b =>
            {
                b.ColorBox(new Vector3(0, -11.5f, -0.4f) * P, new Vector3(10f, 23f, .7f) * P, Cloak);
                b.ColorBox(new Vector3(0, -22.6f, -0.4f) * P, new Vector3(10f, .5f, .75f) * P, CloakHi);
            }));
            parts.all.Add(capePivot.gameObject);
            parts.cape = capePivot;
            anim.cape = capePivot;

            // Scythe in the right hand
            var grip = new GameObject("Scythe Grip").transform;
            grip.SetParent(c.ArmR, false);
            grip.localPosition = BlockCharacter.HandPoint;
            grip.localRotation = Quaternion.Euler(14f, 0, -6f); // keep the shaft upright against the arm pose
            BuildScythe(grip);
            parts.all.Add(grip.gameObject);

            // Severed head in the left hand
            var hold = new GameObject("Held Head").transform;
            hold.SetParent(c.ArmL, false);
            hold.localPosition = BlockCharacter.HandPoint + new Vector3(0, -0.02f, 0.02f);
            hold.localRotation = Quaternion.Euler(38f, 0, 10f);
            var head = BuildSeveredHead(hold);
            parts.heldHead = head;
            parts.blood = head.gameObject.AddComponent<BloodDrips>();
            parts.blood.Init(head, groundRef);
            parts.all.Add(hold.gameObject);

            anim.useArmPoses = true;
            anim.armRPose = new Vector3(-14f, 0, 6f);
            anim.armLPose = new Vector3(-38f, 0, -10f);
            return parts;
        }

        static void BuildScythe(Transform grip)
        {
            var wood = new Color(0.22f, 0.15f, 0.1f);
            var wrap = new Color(0.08f, 0.07f, 0.09f);
            var steel = new Color(0.55f, 0.58f, 0.64f);
            BlockCharacter.Attach(grip, "Scythe", b =>
            {
                b.ColorBox(new Vector3(0, 0.25f, 0), new Vector3(0.045f, 2.0f, 0.045f), wood);          // shaft
                for (int i = 0; i < 4; i++) b.ColorBox(new Vector3(0, -0.05f + i * 0.06f, 0), new Vector3(0.052f, 0.025f, 0.052f), wrap); // grip wraps
                b.ColorBox(new Vector3(0, 0.62f, 0), new Vector3(0.18f, 0.035f, 0.035f), wood);          // side handle
                b.ColorBox(new Vector3(0, 1.23f, 0), new Vector3(0.07f, 0.06f, 0.07f), wrap);            // collar
                // Curved blade: segments sweeping out and down from the top of the shaft
                Vector3 p = new Vector3(0.03f, 1.24f, 0);
                float ang = 8f;
                for (int i = 0; i < 9; i++)
                {
                    float len = 0.1f;
                    var rot = Quaternion.Euler(0, 0, -ang);
                    var dir = rot * Vector3.right;
                    float thick = Mathf.Lerp(0.11f, 0.025f, i / 8f);
                    b.ColorBoxRotated(p + dir * len * 0.5f + rot * new Vector3(0, -thick * 0.5f, 0), new Vector3(len + 0.01f, thick, 0.018f), rot, steel);
                    p += dir * len;
                    ang += 9f;
                }
            });
            // Glowing soul edge along the blade
            BlockCharacter.Attach(grip, "Scythe Edge", b =>
            {
                Vector3 p = new Vector3(0.03f, 1.24f, 0);
                float ang = 8f;
                for (int i = 0; i < 9; i++)
                {
                    float len = 0.1f;
                    var rot = Quaternion.Euler(0, 0, -ang);
                    var dir = rot * Vector3.right;
                    float thick = Mathf.Lerp(0.11f, 0.025f, i / 8f);
                    b.ColorBoxRotated(p + dir * len * 0.5f + rot * new Vector3(0, -thick - 0.004f, 0), new Vector3(len + 0.012f, 0.012f, 0.022f), rot, new Color(0.31f, 0.89f, 0.88f));
                    p += dir * len;
                    ang += 9f;
                }
            }, emission: 1.6f);
        }

        static Transform BuildSeveredHead(Transform hold)
        {
            float P = BlockCharacter.Px;
            var root = new GameObject("Severed Head").transform;
            root.SetParent(hold, false);
            // Held by the hair: the head hangs below the hand
            root.localPosition = new Vector3(0, -8.6f * P, 0);
            root.localRotation = Quaternion.Euler(8f, 20f, -6f);

            var b = new VoxelBuilder();
            var tex = SkinFactory.MerchantHead();
            b.SkinBox(new Vector3(0, 4, 0) * P, new Vector3(8, 8, 8) * P, 0, 0, 8, 8, 8, 64, 64);
            Mats.MeshObject("Head", root, b.ToMesh("Merchant Head"), Mats.Voxel(tex));

            BlockCharacter.Attach(root, "Nose & Gore", nb =>
            {
                nb.ColorBox(new Vector3(0, 2.6f, 5f) * P, new Vector3(2f, 3.6f, 2f) * P, new Color(0.66f, 0.48f, 0.35f));      // big nose
                nb.ColorBox(new Vector3(1.6f, -0.35f, 0.8f) * P, new Vector3(1.4f, .7f, 1.4f) * P, new Color(0.45f, 0.05f, 0.05f)); // torn neck bits
                nb.ColorBox(new Vector3(-1.2f, -0.5f, -1.2f) * P, new Vector3(1.8f, 1f, 1.6f) * P, new Color(0.38f, 0.04f, 0.04f));
                nb.ColorBox(new Vector3(0.2f, -0.3f, -2.4f) * P, new Vector3(1f, .6f, 1f) * P, new Color(0.5f, 0.06f, 0.06f));
            });
            return root;
        }
    }

    /// <summary>Blood that slowly gathers at the neck, drips and pools on the ground.</summary>
    public class BloodDrips : MonoBehaviour
    {
        class Drop { public Transform t; public float grow, vel; public bool falling; public float delay; }

        Transform source, ground;
        readonly List<Drop> drops = new List<Drop>();
        Transform puddle;
        float puddleSize;
        Mesh cube;
        Material mat;

        public void Init(Transform head, Transform groundRef)
        {
            source = head;
            ground = groundRef;
            var vb = new VoxelBuilder();
            vb.ColorBox(Vector3.zero, Vector3.one, Color.white);
            cube = vb.ToMesh("Drop");
            mat = Mats.Voxel(null, new Color(0.55f, 0.03f, 0.04f), 0.35f);
            for (int i = 0; i < 5; i++)
            {
                var go = Mats.MeshObject("Drop", transform.root, cube, mat);
                go.SetActive(false);
                drops.Add(new Drop { t = go.transform, delay = 0.6f + i * 0.9f });
            }
            var p = Mats.MeshObject("Blood Pool", groundRef, cube, Mats.Voxel(null, new Color(0.32f, 0.02f, 0.03f), 0.15f));
            puddle = p.transform;
            puddle.localScale = Vector3.zero;
        }

        void OnDisable()
        {
            foreach (var d in drops) if (d.t) d.t.gameObject.SetActive(false);
        }

        void Update()
        {
            bool on = Save.Data.settings.bloodEffects && source.gameObject.activeInHierarchy;
            if (puddle) puddle.gameObject.SetActive(on && puddleSize > 0.001f);
            if (!on) { foreach (var d in drops) d.t.gameObject.SetActive(false); return; }

            float dt = Time.deltaTime;
            Vector3 neck = source.TransformPoint(new Vector3(Random.Range(-1.5f, 1.5f), -0.3f, Random.Range(-1.5f, 1.5f)) * BlockCharacter.Px);
            float groundY = ground.position.y + 0.004f;

            foreach (var d in drops)
            {
                if (d.delay > 0) { d.delay -= dt; continue; }
                var go = d.t.gameObject;
                if (!go.activeSelf)
                {
                    go.SetActive(true);
                    d.t.position = neck;
                    d.grow = 0; d.vel = 0; d.falling = false;
                }
                if (!d.falling)
                {
                    // Bead swells slowly under the neck before letting go.
                    d.grow += dt / Random.Range(1.2f, 1.8f);
                    float s = Mathf.Lerp(0.004f, 0.016f, d.grow);
                    d.t.localScale = new Vector3(s, s * (1f + d.grow * 1.4f), s);
                    d.t.position = new Vector3(d.t.position.x, source.TransformPoint(new Vector3(0, -0.3f, 0) * BlockCharacter.Px).y - d.t.localScale.y * 0.5f, d.t.position.z);
                    if (d.grow >= 1f) d.falling = true;
                }
                else
                {
                    d.vel += 9.81f * dt;
                    d.t.position += Vector3.down * d.vel * dt;
                    d.t.localScale = new Vector3(0.012f, Mathf.Min(0.05f, 0.016f + d.vel * 0.012f), 0.012f);
                    if (d.t.position.y <= groundY)
                    {
                        var hitPos = new Vector3(d.t.position.x, groundY, d.t.position.z);
                        puddle.position = puddleSize < 0.001f ? hitPos : Vector3.Lerp(puddle.position, hitPos, 0.15f);
                        puddleSize = Mathf.Min(0.26f, puddleSize + 0.012f);
                        go.SetActive(false);
                        d.delay = Random.Range(0.7f, 1.9f);
                    }
                }
            }
            if (puddle)
            {
                puddle.localScale = new Vector3(puddleSize, 0.004f, puddleSize * 0.8f);
                puddle.rotation = Quaternion.Euler(0, 23f, 0);
            }
        }
    }
}
