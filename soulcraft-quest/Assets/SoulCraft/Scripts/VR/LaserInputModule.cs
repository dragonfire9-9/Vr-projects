using System.Collections.Generic;
using UnityEngine;
using UnityEngine.EventSystems;

namespace SoulCraft
{
    /// <summary>
    /// UGUI input module for laser pointers. A hidden "event camera" is moved onto each
    /// laser before raycasting, so the stock GraphicRaycaster, Slider and ScrollRect all work
    /// in world space. Supports hover, click, drag (with a world-space threshold) and
    /// thumbstick scrolling. Falls back to the mouse in the Editor.
    /// </summary>
    public class LaserInputModule : BaseInputModule
    {
        public static LaserInputModule Instance { get; private set; }
        public Camera EventCamera { get; private set; }

        class Pointer
        {
            public int id;
            public PointerEventData data;
            public Vector3 pressWorld;
            public bool pressed;
        }

        readonly Pointer left = new Pointer { id = 1 }, right = new Pointer { id = 2 }, mouse = new Pointer { id = 3 };
        readonly List<RaycastResult> cache = new List<RaycastResult>();
        const float DragThreshold = 0.012f; // metres on the panel
        const float MaxLaser = 6f;

        protected override void Awake()
        {
            base.Awake();
            Instance = this;
            var camGo = new GameObject("UI Event Camera");
            camGo.transform.SetParent(transform, false);
            EventCamera = camGo.AddComponent<Camera>();
            EventCamera.enabled = false;
            EventCamera.fieldOfView = 5f;
            EventCamera.nearClipPlane = 0.01f;
            EventCamera.farClipPlane = MaxLaser;
            EventCamera.clearFlags = CameraClearFlags.Nothing;
            EventCamera.cullingMask = 0;
        }

        public override void Process()
        {
            var rig = XRRig.Instance;
            if (rig == null) return;
            if (rig.XRActive)
            {
                ProcessHand(left, rig.Left, rig);
                ProcessHand(right, rig.Right, rig);
            }
            else if (DesktopInput.Present)
            {
                var ray = rig.Head.ScreenPointToRay(DesktopInput.Position);
                ProcessPointer(mouse, ray, DesktopInput.LeftHeld, DesktopInput.Scroll * 40f, null);
            }
        }

        void ProcessHand(Pointer p, XRRig.Hand hand, XRRig rig)
        {
            bool active = hand.tracked;
            hand.laser.enabled = active;
            if (!active) { hand.cursor.gameObject.SetActive(false); return; }
            var t = hand.transform;
            // Tilt the ray down slightly: matches how Quest controllers are held.
            var dir = Quaternion.AngleAxis(25f, t.right) * t.forward;
            var ray = new Ray(t.position, dir);
            float scroll = Mathf.Abs(hand.stick.y) > 0.2f ? hand.stick.y * 900f * Time.unscaledDeltaTime : 0f;
            ProcessPointer(p, ray, hand.trigger, scroll, hand);
        }

        void ProcessPointer(Pointer p, Ray ray, bool pressedNow, float scroll, XRRig.Hand hand)
        {
            if (p.data == null) p.data = new PointerEventData(eventSystem) { pointerId = p.id };
            var data = p.data;

            // Aim the event camera down the ray and raycast from the centre of its view.
            EventCamera.transform.SetPositionAndRotation(ray.origin, Quaternion.LookRotation(ray.direction));
            var centre = new Vector2(EventCamera.pixelWidth * 0.5f, EventCamera.pixelHeight * 0.5f);
            data.Reset();
            data.position = centre;
            data.delta = Vector2.zero;
            data.scrollDelta = Vector2.zero;
            data.button = PointerEventData.InputButton.Left;

            cache.Clear();
            eventSystem.RaycastAll(data, cache);
            var hit = FindFirstRaycast(cache);
            data.pointerCurrentRaycast = hit;
            var go = hit.gameObject;
            Vector3 hitPos = go != null ? ray.origin + ray.direction * hit.distance : ray.origin + ray.direction * 2f;

            // Visuals
            if (hand != null)
            {
                hand.laser.SetPosition(0, ray.origin);
                hand.laser.SetPosition(1, go != null ? hitPos : ray.origin + ray.direction * 0.25f);
                var accent = ThemeManager.Get(ThemeRole.Accent);
                hand.laser.startColor = accent.WithA(go != null ? 0.9f : 0.35f);
                hand.laser.endColor = accent.WithA(go != null ? 0.6f : 0f);
                hand.cursor.gameObject.SetActive(go != null);
                if (go != null)
                {
                    hand.cursor.position = hitPos - ray.direction * 0.003f;
                    hand.cursor.rotation = Quaternion.LookRotation(ray.direction);
                    float s = pressedNow ? 0.75f : 1f;
                    hand.cursor.localScale = Vector3.one * s;
                    hand.cursor.GetComponent<MeshRenderer>().sharedMaterial.color = accent;
                }
            }

            var prevHover = data.pointerEnter;
            HandlePointerExitAndEnter(data, go);
            if (hand != null && go != null && data.pointerEnter != prevHover && ExecuteEvents.GetEventHandler<IPointerClickHandler>(go) != null)
                hand.Haptic(0.08f, 0.01f);

            // Press
            if (pressedNow && !p.pressed)
            {
                p.pressed = true;
                p.pressWorld = hitPos;
                data.eligibleForClick = true;
                data.dragging = false;
                data.useDragThreshold = true;
                data.pressPosition = data.position;
                data.pointerPressRaycast = hit;
                DeselectIfSelectionChanged(go, data);

                var pressed = ExecuteEvents.ExecuteHierarchy(go, data, ExecuteEvents.pointerDownHandler);
                if (pressed == null) pressed = ExecuteEvents.GetEventHandler<IPointerClickHandler>(go);
                data.pointerPress = pressed;
                data.rawPointerPress = go;
                data.clickTime = Time.unscaledTime;
                data.pointerDrag = ExecuteEvents.GetEventHandler<IDragHandler>(go);
                if (data.pointerDrag != null) ExecuteEvents.Execute(data.pointerDrag, data, ExecuteEvents.initializePotentialDrag);
                if (hand != null && pressed != null) hand.Haptic(0.3f, 0.02f);
            }

            // Held: drag
            if (pressedNow && p.pressed && data.pointerDrag != null)
            {
                if (!data.dragging && Vector3.Distance(p.pressWorld, hitPos) > DragThreshold)
                {
                    ExecuteEvents.Execute(data.pointerDrag, data, ExecuteEvents.beginDragHandler);
                    data.dragging = true;
                    if (data.pointerPress != data.pointerDrag)
                    {
                        ExecuteEvents.Execute(data.pointerPress, data, ExecuteEvents.pointerUpHandler);
                        data.eligibleForClick = false;
                        data.pointerPress = null;
                        data.rawPointerPress = null;
                    }
                }
                if (data.dragging) ExecuteEvents.Execute(data.pointerDrag, data, ExecuteEvents.dragHandler);
            }

            // Release
            if (!pressedNow && p.pressed)
            {
                p.pressed = false;
                ExecuteEvents.Execute(data.pointerPress, data, ExecuteEvents.pointerUpHandler);
                var clickHandler = ExecuteEvents.GetEventHandler<IPointerClickHandler>(go);
                if (data.pointerPress != null && data.pointerPress == clickHandler && data.eligibleForClick && !data.dragging)
                    ExecuteEvents.Execute(data.pointerPress, data, ExecuteEvents.pointerClickHandler);
                if (data.pointerDrag != null && data.dragging)
                {
                    ExecuteEvents.ExecuteHierarchy(go, data, ExecuteEvents.dropHandler);
                    ExecuteEvents.Execute(data.pointerDrag, data, ExecuteEvents.endDragHandler);
                }
                data.eligibleForClick = false;
                data.pointerPress = null;
                data.rawPointerPress = null;
                data.dragging = false;
                data.pointerDrag = null;
            }

            // Scroll
            if (Mathf.Abs(scroll) > 0.001f && go != null)
            {
                data.scrollDelta = new Vector2(0, scroll);
                var sh = ExecuteEvents.GetEventHandler<IScrollHandler>(go);
                if (sh != null) ExecuteEvents.ExecuteHierarchy(sh, data, ExecuteEvents.scrollHandler);
            }
        }

        void DeselectIfSelectionChanged(GameObject go, BaseEventData data)
        {
            var selectHandler = ExecuteEvents.GetEventHandler<ISelectHandler>(go);
            if (selectHandler != eventSystem.currentSelectedGameObject)
                eventSystem.SetSelectedGameObject(null, data);
        }
    }
}
