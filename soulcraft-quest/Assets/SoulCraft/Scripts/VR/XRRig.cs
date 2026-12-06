using System.Collections.Generic;
using UnityEngine;
using UnityEngine.XR;

namespace SoulCraft
{
    /// <summary>
    /// Minimal, dependency-free VR rig: head + two controllers read through UnityEngine.XR
    /// (works with OpenXR on Quest). Falls back to mouse look when no headset is active,
    /// so the launcher can be tested in the Editor's Play mode.
    /// </summary>
    public class XRRig : MonoBehaviour
    {
        public static XRRig Instance { get; private set; }

        public Transform Origin { get; private set; }
        public Camera Head { get; private set; }
        public Hand Left { get; private set; }
        public Hand Right { get; private set; }
        public bool XRActive => XRSettings.isDeviceActive;

        float desktopYaw, desktopPitch;
        bool originModeSet;

        public class Hand
        {
            public XRNode node;
            public Transform transform;
            public LineRenderer laser;
            public Transform cursor;
            public bool tracked;
            public bool trigger, triggerDown, triggerUp;
            public bool grip, gripDown;
            public bool primary, primaryDown;
            public Vector2 stick;
            bool lastTrigger, lastGrip, lastPrimary;

            public void Read()
            {
                var dev = InputDevices.GetDeviceAtXRNode(node);
                tracked = dev.isValid;
                if (!tracked) { trigger = grip = primary = false; stick = Vector2.zero; Edges(); return; }
                if (dev.TryGetFeatureValue(CommonUsages.devicePosition, out var p)) transform.localPosition = p;
                if (dev.TryGetFeatureValue(CommonUsages.deviceRotation, out var r)) transform.localRotation = r;
                dev.TryGetFeatureValue(CommonUsages.triggerButton, out trigger);
                dev.TryGetFeatureValue(CommonUsages.gripButton, out grip);
                dev.TryGetFeatureValue(CommonUsages.primaryButton, out primary);
                dev.TryGetFeatureValue(CommonUsages.primary2DAxis, out stick);
                Edges();
            }

            void Edges()
            {
                triggerDown = trigger && !lastTrigger; triggerUp = !trigger && lastTrigger;
                gripDown = grip && !lastGrip;
                primaryDown = primary && !lastPrimary;
                lastTrigger = trigger; lastGrip = grip; lastPrimary = primary;
            }

            public void Haptic(float amp = 0.25f, float dur = 0.02f)
            {
                var dev = InputDevices.GetDeviceAtXRNode(node);
                if (dev.isValid) dev.SendHapticImpulse(0, amp, dur);
            }
        }

        public static XRRig Build(Transform parent)
        {
            var go = new GameObject("XR Rig");
            go.transform.SetParent(parent, false);
            var rig = go.AddComponent<XRRig>();
            rig.Setup();
            return rig;
        }

        void Setup()
        {
            Instance = this;
            Origin = new GameObject("Tracking Origin").transform;
            Origin.SetParent(transform, false);

            var cam = new GameObject("Head Camera");
            cam.transform.SetParent(Origin, false);
            cam.transform.localPosition = new Vector3(0, 1.6f, 0);
            Head = cam.AddComponent<Camera>();
            Head.tag = "MainCamera";
            Head.nearClipPlane = 0.05f;
            Head.farClipPlane = 60f;
            Head.clearFlags = CameraClearFlags.SolidColor;
            Head.backgroundColor = new Color(0.02f, 0.025f, 0.04f);
            cam.AddComponent<AudioListener>();

            Left = MakeHand("Left Hand", XRNode.LeftHand);
            Right = MakeHand("Right Hand", XRNode.RightHand);
            Application.onBeforeRender += OnBeforeRender;
        }

        Hand MakeHand(string name, XRNode node)
        {
            var t = new GameObject(name).transform;
            t.SetParent(Origin, false);
            var h = new Hand { node = node, transform = t };

            // Controller body (simple rounded-ish block so players can see their hands)
            var body = GameObject.CreatePrimitive(PrimitiveType.Cube);
            Destroy(body.GetComponent<Collider>());
            body.name = "Controller";
            body.transform.SetParent(t, false);
            body.transform.localScale = new Vector3(0.035f, 0.03f, 0.11f);
            body.transform.localPosition = new Vector3(0, -0.01f, -0.03f);
            body.GetComponent<MeshRenderer>().sharedMaterial = Mats.Voxel(null, new Color(0.18f, 0.2f, 0.26f), 0.6f);

            // Laser
            var laserGo = new GameObject("Laser");
            laserGo.transform.SetParent(t, false);
            var lr = laserGo.AddComponent<LineRenderer>();
            lr.useWorldSpace = true;
            lr.positionCount = 2;
            lr.widthCurve = new AnimationCurve(new Keyframe(0, 0.004f), new Keyframe(1, 0.0015f));
            lr.material = Mats.Additive(null, Color.white);
            lr.numCapVertices = 2;
            lr.shadowCastingMode = UnityEngine.Rendering.ShadowCastingMode.Off;
            h.laser = lr;

            // Cursor dot
            var cur = Mats.MeshObject("Cursor", transform, Mats.Quad(0.022f, 0.022f), Mats.Additive(Mats.SoftDot, Color.white));
            h.cursor = cur.transform;
            cur.SetActive(false);
            return h;
        }

        void OnDestroy() { Application.onBeforeRender -= OnBeforeRender; }

        void Update()
        {
            ApplySeating();
            if (XRActive)
            {
                if (!originModeSet) TrySetFloorOrigin();
                UpdateHead();
                Left.Read();
                Right.Read();
            }
            else DesktopLook();
        }

        void OnBeforeRender() { if (XRActive) UpdateHead(); }

        void UpdateHead()
        {
            var dev = InputDevices.GetDeviceAtXRNode(XRNode.CenterEye);
            if (!dev.isValid) dev = InputDevices.GetDeviceAtXRNode(XRNode.Head);
            if (dev.TryGetFeatureValue(CommonUsages.centerEyePosition, out var p) || dev.TryGetFeatureValue(CommonUsages.devicePosition, out p))
                Head.transform.localPosition = p;
            if (dev.TryGetFeatureValue(CommonUsages.centerEyeRotation, out var r) || dev.TryGetFeatureValue(CommonUsages.deviceRotation, out r))
                Head.transform.localRotation = r;
        }

        void TrySetFloorOrigin()
        {
            var dev = InputDevices.GetDeviceAtXRNode(XRNode.Head);
            var sub = dev.isValid ? dev.subsystem : null;
            if (sub == null) return;
            sub.TrySetTrackingOriginMode(TrackingOriginModeFlags.Floor);
            originModeSet = true;
        }

        void ApplySeating()
        {
            float target = Save.Data.settings.seated ? 0.45f : 0f;
            var p = Origin.localPosition;
            p.y = Smooth.Damp(p.y, target, 6f, Time.unscaledDeltaTime);
            Origin.localPosition = p;
        }

        void DesktopLook()
        {
            // Right mouse drag looks around in the Editor.
            if (DesktopInput.RightHeld)
            {
                var d = DesktopInput.MouseDelta;
                desktopYaw += d.x * 0.15f;
                desktopPitch = Mathf.Clamp(desktopPitch - d.y * 0.15f, -60, 60);
            }
            Head.transform.localPosition = new Vector3(0, 1.6f, 0);
            Head.transform.localRotation = Quaternion.Euler(desktopPitch, desktopYaw, 0);
        }

        /// <summary>The hand that drives the main laser (respects left-handed mode).</summary>
        public Hand MainHand => Save.Data.settings.leftHanded ? Left : Right;
    }

    /// <summary>Mouse access that works with either input backend.</summary>
    public static class DesktopInput
    {
#if ENABLE_INPUT_SYSTEM && !ENABLE_LEGACY_INPUT_MANAGER
        static UnityEngine.InputSystem.Mouse M => UnityEngine.InputSystem.Mouse.current;
        public static Vector2 Position => M != null ? M.position.ReadValue() : Vector2.zero;
        public static Vector2 MouseDelta => M != null ? M.delta.ReadValue() : Vector2.zero;
        public static bool LeftHeld => M != null && M.leftButton.isPressed;
        public static bool RightHeld => M != null && M.rightButton.isPressed;
        public static float Scroll => M != null ? M.scroll.ReadValue().y / 120f : 0f;
        public static bool Present => M != null;
#else
        public static Vector2 Position => Input.mousePosition;
        public static Vector2 MouseDelta => new Vector2(Input.GetAxisRaw("Mouse X"), Input.GetAxisRaw("Mouse Y")) * 10f;
        public static bool LeftHeld => Input.GetMouseButton(0);
        public static bool RightHeld => Input.GetMouseButton(1);
        public static float Scroll => Input.mouseScrollDelta.y;
        public static bool Present => Input.mousePresent;
#endif
    }
}
