using UnityEngine;

namespace SoulCraft
{
    public enum Expression { Neutral, Frightened, Serious }

    /// <summary>
    /// Procedural animation for BlockCharacter: breathing idle, smooth head look,
    /// arm poses, lean/tremble and face expressions drawn as overlays on top of any skin.
    /// Everything is damped so transitions stay soft at any frame rate.
    /// </summary>
    public class CharacterAnimator : MonoBehaviour
    {
        public BlockCharacter character;
        public Transform cape;               // optional, sways with breathing
        public float breathRate = 1.15f;     // breaths per ~5 s
        public float breathDepth = 1f;

        public float lookYaw, lookPitch;     // targets in degrees (+yaw = character's right)
        public Vector3 armRPose, armLPose;   // target euler angles
        public bool useArmPoses;
        public float lean;                   // degrees backwards (+) / forwards (-)
        public float tremble;                // 0..1
        public float headTilt;               // roll in degrees

        Expression expression = Expression.Neutral;
        GameObject faceFright, faceSerious;
        float t, curYaw, curPitch, curLean, curTremble, curTilt;
        Vector3 curArmR, curArmL;
        float scriptTimer = -1f;
        Vector3 modelBase;

        void Start()
        {
            if (character == null) character = GetComponent<BlockCharacter>();
            modelBase = character.Model.localPosition;
            BuildFaces();
            t = Random.value * 10f;
        }

        void BuildFaces()
        {
            float P = BlockCharacter.Px;
            float z = 4.65f * P;
            Color white = new Color(0.97f, 0.97f, 0.97f), dark = new Color(0.08f, 0.06f, 0.07f), mouth = new Color(0.18f, 0.05f, 0.06f);

            faceFright = BlockCharacter.Attach(character.Head, "Face Frightened", b =>
            {
                // Wide eyes with small pupils
                b.ColorBox(new Vector3(2f, 4f, 0) * P + new Vector3(0, 0, z), new Vector3(2.2f, 2.2f, .2f) * P, white);
                b.ColorBox(new Vector3(-2f, 4f, 0) * P + new Vector3(0, 0, z), new Vector3(2.2f, 2.2f, .2f) * P, white);
                b.ColorBox(new Vector3(2f, 3.8f, 0) * P + new Vector3(0, 0, z + .12f * P), new Vector3(.8f, .8f, .2f) * P, dark);
                b.ColorBox(new Vector3(-2f, 3.8f, 0) * P + new Vector3(0, 0, z + .12f * P), new Vector3(.8f, .8f, .2f) * P, dark);
                // Raised, worried brows (inner ends up)
                b.ColorBoxRotated(new Vector3(2f, 6.1f, 0) * P + new Vector3(0, 0, z), new Vector3(2.4f, .55f, .2f) * P, Quaternion.Euler(0, 0, -18f), dark);
                b.ColorBoxRotated(new Vector3(-2f, 6.1f, 0) * P + new Vector3(0, 0, z), new Vector3(2.4f, .55f, .2f) * P, Quaternion.Euler(0, 0, 18f), dark);
                // Open mouth
                b.ColorBox(new Vector3(0, 1.4f, 0) * P + new Vector3(0, 0, z), new Vector3(1.6f, 1.4f, .2f) * P, mouth);
            });
            faceSerious = BlockCharacter.Attach(character.Head, "Face Serious", b =>
            {
                // Angled-down brows (inner ends low) and narrowed lids
                b.ColorBoxRotated(new Vector3(2f, 5.3f, 0) * P + new Vector3(0, 0, z), new Vector3(2.6f, .6f, .2f) * P, Quaternion.Euler(0, 0, 16f), dark);
                b.ColorBoxRotated(new Vector3(-2f, 5.3f, 0) * P + new Vector3(0, 0, z), new Vector3(2.6f, .6f, .2f) * P, Quaternion.Euler(0, 0, -16f), dark);
                b.ColorBox(new Vector3(2f, 4.55f, 0) * P + new Vector3(0, 0, z), new Vector3(2f, .45f, .2f) * P, dark);
                b.ColorBox(new Vector3(-2f, 4.55f, 0) * P + new Vector3(0, 0, z), new Vector3(2f, .45f, .2f) * P, dark);
                // Firm mouth
                b.ColorBox(new Vector3(0, 1.6f, 0) * P + new Vector3(0, 0, z), new Vector3(2.6f, .4f, .2f) * P, mouth);
            });
            faceFright.SetActive(false);
            faceSerious.SetActive(false);
        }

        public void SetExpression(Expression e)
        {
            expression = e;
            if (faceFright) faceFright.SetActive(e == Expression.Frightened);
            if (faceSerious) faceSerious.SetActive(e == Expression.Serious);
        }

        /// <summary>Party join: startled jump-back with wide eyes, then composes into a serious stance.</summary>
        public void PlayFrightThenSerious()
        {
            scriptTimer = 0f;
        }

        void RunScript(float dt)
        {
            if (scriptTimer < 0f) return;
            scriptTimer += dt;
            float s = scriptTimer;
            if (s < 0.05f)
            {
                SetExpression(Expression.Frightened);
                lean = 11f; tremble = 1f; useArmPoses = true;
                armRPose = new Vector3(-55f, 0, 18f); armLPose = new Vector3(-55f, 0, -18f);
                lookYaw = Random.Range(-25f, 25f); lookPitch = -8f;
            }
            else if (s < 1.6f)
            {
                // nervous glances
                if (Mathf.Repeat(s, 0.5f) < dt) lookYaw = Random.Range(-35f, 35f);
            }
            else if (s < 1.75f)
            {
                SetExpression(Expression.Serious);
                tremble = 0f; lean = -2f; lookYaw = 0f; lookPitch = 6f; headTilt = 0f;
                armRPose = new Vector3(-6f, 0, 6f); armLPose = new Vector3(-6f, 0, -6f);
            }
            else if (s < 2.3f) { lookPitch = Mathf.Lerp(6f, -3f, (s - 1.75f) / 0.55f); } // a slow nod
            else
            {
                lean = 0f; lookPitch = 0f; useArmPoses = false;
                scriptTimer = -1f;
            }
        }

        void Update()
        {
            float dt = Time.deltaTime;
            t += dt;
            RunScript(dt);
            bool reduce = Save.Data.settings.reduceMotion;

            // Breathing: chest rises, shoulders follow, head bobs slightly.
            float br = Mathf.Sin(t * breathRate * 1.25f) * breathDepth * (reduce ? 0.4f : 1f);
            float P = BlockCharacter.Px;
            character.Body.localScale = new Vector3(1f + br * 0.012f, 1f + br * 0.018f, 1f + br * 0.03f);
            character.Model.localPosition = modelBase + new Vector3(0, br * 0.004f, 0);
            character.Head.localPosition = new Vector3(0, 24 * P + br * 0.006f, 0);

            curYaw = Smooth.Damp(curYaw, lookYaw, 5f, dt);
            curPitch = Smooth.Damp(curPitch, lookPitch, 5f, dt);
            curLean = Smooth.Damp(curLean, lean, 9f, dt);
            curTremble = Smooth.Damp(curTremble, tremble, 6f, dt);
            curTilt = Smooth.Damp(curTilt, headTilt, 5f, dt);

            var jitter = curTremble > 0.01f ? new Vector3(Mathf.PerlinNoise(t * 22f, 0) - .5f, Mathf.PerlinNoise(0, t * 22f) - .5f, 0) * 6f * curTremble : Vector3.zero;
            character.Head.localRotation = Quaternion.Euler(curPitch + jitter.y - br * 0.8f, curYaw + jitter.x, curTilt);
            character.Model.localRotation = Quaternion.Euler(-curLean, 0, 0);

            // Arms: idle sway, or held pose
            float sway = Mathf.Sin(t * breathRate * 1.25f + 0.6f) * 2.2f;
            var idleR = new Vector3(-sway * 0.4f, 0, 3f + sway * 0.5f);
            var idleL = new Vector3(sway * 0.4f, 0, -3f - sway * 0.5f);
            curArmR = Smooth.Damp(curArmR, useArmPoses ? armRPose + new Vector3(sway * .3f, 0, 0) : idleR, 7f, dt);
            curArmL = Smooth.Damp(curArmL, useArmPoses ? armLPose + new Vector3(-sway * .3f, 0, 0) : idleL, 7f, dt);
            character.ArmR.localRotation = Quaternion.Euler(curArmR + jitter * 0.5f);
            character.ArmL.localRotation = Quaternion.Euler(curArmL - jitter * 0.5f);

            if (cape) cape.localRotation = Quaternion.Euler(4f + br * 1.5f + Mathf.Sin(t * 0.7f) * 2.5f, 0, Mathf.Sin(t * 0.45f) * 1.2f);
        }
    }
}
