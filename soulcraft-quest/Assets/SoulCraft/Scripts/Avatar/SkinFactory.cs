using UnityEngine;

namespace SoulCraft
{
    /// <summary>
    /// Original procedural skins in the standard 64x64 layout. These are Soul Craft's own
    /// characters (no Mojang artwork is shipped); signed-in players see their real skin.
    /// </summary>
    public static class SkinFactory
    {
        public enum Look { Wanderer, Reaper, Friend }

        public static Texture2D Make(Look look, int seed = 0)
        {
            var t = new Texture2D(64, 64, TextureFormat.RGBA32, false) { filterMode = FilterMode.Point, wrapMode = TextureWrapMode.Clamp, name = look + " skin" };
            var clear = new Color32[64 * 64];
            t.SetPixels32(clear);
            var rng = new System.Random(seed * 7919 + (int)look * 31);

            Color skin, hair, shirt, shirtDark, pants, shoes, eye;
            switch (look)
            {
                case Look.Reaper:
                    skin = Hex("#d9cfc4"); hair = Hex("#141019"); shirt = Hex("#1c1a24"); shirtDark = Hex("#121018");
                    pants = Hex("#16141c"); shoes = Hex("#0c0b10"); eye = Hex("#4fe3e0"); break;
                case Look.Friend:
                    float h = (float)rng.NextDouble();
                    skin = Color.HSVToRGB(0.07f, 0.35f + (float)rng.NextDouble() * 0.25f, 0.55f + (float)rng.NextDouble() * 0.35f);
                    hair = Color.HSVToRGB((float)rng.NextDouble() * 0.12f, 0.6f, 0.15f + (float)rng.NextDouble() * 0.5f);
                    shirt = Color.HSVToRGB(h, 0.55f, 0.65f); shirtDark = Color.HSVToRGB(h, 0.6f, 0.45f);
                    pants = Color.HSVToRGB(Mathf.Repeat(h + 0.5f, 1f), 0.3f, 0.3f); shoes = Hex("#2a2420"); eye = Hex("#3a2a1e"); break;
                default: // Wanderer: rust jacket, teal scarf, charcoal trousers
                    skin = Hex("#c99a74"); hair = Hex("#3b2617"); shirt = Hex("#a6532c"); shirtDark = Hex("#7c3a1d");
                    pants = Hex("#34363d"); shoes = Hex("#4a3424"); eye = Hex("#2d4f5c"); break;
            }

            // ---- Head (0,0): right 0-8, front 8-16, left 16-24, back 24-32 on rows 8-16; top 8-16 / bottom 16-24 on rows 0-8
            Noise(t, rng, 0, 0, 32, 16, skin, 0.06f);
            Noise(t, rng, 8, 0, 8, 8, hair, 0.08f);                  // top
            Noise(t, rng, 0, 8, 32, 2, hair, 0.08f);                 // hair band around
            Noise(t, rng, 24, 8, 8, 6, hair, 0.08f);                 // back of head
            Noise(t, rng, 0, 10, 3, 3, hair, 0.08f); Noise(t, rng, 21, 10, 3, 3, hair, 0.08f); // sideburns
            Fill(t, 8, 10, 1, 1, hair); Fill(t, 15, 10, 1, 1, hair); // fringe corners

            // Face (front region x 8..16, y 8..16)
            if (look == Look.Reaper)
            {
                Fill(t, 9, 12, 2, 1, Hex("#0e0d12")); Fill(t, 13, 12, 2, 1, Hex("#0e0d12"));
                Fill(t, 10, 12, 1, 1, eye); Fill(t, 13, 12, 1, 1, eye);   // glowing eyes
                Fill(t, 11, 14, 2, 1, Hex("#8a7f78"));
            }
            else
            {
                Fill(t, 9, 12, 2, 1, Color.white); Fill(t, 13, 12, 2, 1, Color.white);
                Fill(t, 10, 12, 1, 1, eye); Fill(t, 13, 12, 1, 1, eye);
                Fill(t, 9, 11, 2, 1, hair.Mul(1.1f)); Fill(t, 13, 11, 2, 1, hair.Mul(1.1f)); // brows
                Fill(t, 11, 13, 2, 1, skin.Mul(0.82f));                                      // nose shade
                Fill(t, 11, 14, 2, 1, skin.Mul(0.6f));                                       // mouth
                if (look == Look.Wanderer) Noise(t, rng, 9, 15, 6, 1, hair.Mul(1.3f), 0.1f);  // stubble
            }

            // ---- Body (16,16): right 16-20, front 20-28, left 28-32, back 32-40 rows 20-32; top/bottom rows 16-20
            Noise(t, rng, 16, 16, 24, 16, shirt, 0.07f);
            Noise(t, rng, 20, 20, 1, 12, shirtDark, 0.05f); Noise(t, rng, 27, 20, 1, 12, shirtDark, 0.05f); // jacket edges
            Fill(t, 20, 30, 8, 1, shirtDark.Mul(0.7f));                                                    // belt
            if (look == Look.Wanderer) { Noise(t, rng, 20, 20, 8, 2, Hex("#2f8f8a"), 0.06f); Noise(t, rng, 21, 22, 2, 3, Hex("#2f8f8a"), 0.06f); } // scarf

            // ---- Arms: right (40,16) left (32,48). Sleeves + hands
            Arm(t, rng, 40, 16, shirt, skin);
            Arm(t, rng, 32, 48, shirt, skin);

            // ---- Legs: right (0,16) left (16,48)
            Leg(t, rng, 0, 16, pants, shoes);
            Leg(t, rng, 16, 48, pants, shoes);

            t.Apply(false);
            return t;
        }

        static void Arm(Texture2D t, System.Random rng, int u, int v, Color sleeve, Color skin)
        {
            Noise(t, rng, u, v, 16, 16, sleeve, 0.07f);
            Noise(t, rng, u, v + 4 + 9, 16, 3, skin, 0.05f);   // hands (bottom 3 rows of the side strip)
            Noise(t, rng, u + 8, v, 4, 4, skin, 0.05f);        // palm (bottom face)
        }

        static void Leg(Texture2D t, System.Random rng, int u, int v, Color pants, Color shoes)
        {
            Noise(t, rng, u, v, 16, 16, pants, 0.06f);
            Noise(t, rng, u, v + 4 + 9, 16, 3, shoes, 0.06f);
            Noise(t, rng, u + 8, v, 4, 4, shoes, 0.06f);
        }

        /// <summary>Head texture for the severed head prop: an original merchant character.</summary>
        public static Texture2D MerchantHead()
        {
            var t = new Texture2D(64, 64, TextureFormat.RGBA32, false) { filterMode = FilterMode.Point, wrapMode = TextureWrapMode.Clamp, name = "Merchant head" };
            t.SetPixels32(new Color32[64 * 64]);
            var rng = new System.Random(1234);
            Color skin = Hex("#b98f6a"), hair = Hex("#5a3a22"), pale = Hex("#9c7a5c");
            Noise(t, rng, 0, 0, 32, 16, skin, 0.07f);
            Noise(t, rng, 8, 0, 8, 8, hair, 0.08f);
            Noise(t, rng, 0, 8, 32, 2, hair, 0.08f);
            Noise(t, rng, 24, 8, 8, 5, hair, 0.08f);
            // Lifeless face: closed eyes, slack mouth
            Fill(t, 9, 12, 2, 1, Hex("#3a2a20")); Fill(t, 13, 12, 2, 1, Hex("#3a2a20"));
            Fill(t, 9, 13, 2, 1, pale); Fill(t, 13, 13, 2, 1, pale);
            Fill(t, 11, 15, 2, 1, Hex("#4a2020"));
            // Neck stump (bottom face region 16..24, 0..8)
            Fill(t, 16, 0, 8, 8, Hex("#5c0d0d"));
            Fill(t, 17, 1, 6, 6, Hex("#8e1414"));
            Fill(t, 19, 3, 2, 2, Hex("#d8c8b0")); // bone
            Fill(t, 18, 2, 1, 1, Hex("#b01a1a")); Fill(t, 21, 5, 1, 1, Hex("#b01a1a"));
            // Blood trickles on the lower face/sides
            Fill(t, 10, 15, 1, 1, Hex("#7a1010")); Fill(t, 3, 15, 1, 1, Hex("#7a1010")); Fill(t, 18, 14, 1, 2, Hex("#7a1010"));
            t.Apply(false);
            return t;
        }

        // ---------- helpers (y is measured from the top, like the skin layout) ----------
        public static void Fill(Texture2D t, int x, int y, int w, int h, Color c)
        {
            for (int yy = y; yy < y + h; yy++)
                for (int xx = x; xx < x + w; xx++)
                    t.SetPixel(xx, 63 - yy, c);
        }

        static void Noise(Texture2D t, System.Random rng, int x, int y, int w, int h, Color c, float amount)
        {
            for (int yy = y; yy < y + h; yy++)
                for (int xx = x; xx < x + w; xx++)
                {
                    float k = 1f + ((float)rng.NextDouble() * 2f - 1f) * amount;
                    var cc = c.Mul(k); cc.a = 1f;
                    t.SetPixel(xx, 63 - yy, cc);
                }
        }

        static Color Hex(string h) => ColorExt.Hex(h);
    }
}
