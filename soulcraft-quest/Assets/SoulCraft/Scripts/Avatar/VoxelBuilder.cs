using System.Collections.Generic;
using UnityEngine;

namespace SoulCraft
{
    /// <summary>
    /// Builds box meshes either textured with the standard 64x64 player-skin layout
    /// or flat vertex-coloured (props, terrain). All sizes in metres.
    /// </summary>
    public class VoxelBuilder
    {
        readonly List<Vector3> verts = new List<Vector3>();
        readonly List<Vector3> norms = new List<Vector3>();
        readonly List<Vector2> uvs = new List<Vector2>();
        readonly List<Color32> cols = new List<Color32>();
        readonly List<int> tris = new List<int>();

        public int VertexCount => verts.Count;

        /// <summary>
        /// Skin-mapped box. (u,v) is the top-left of the part in the skin texture,
        /// w/h/d are the part's width, height, depth in skin pixels.
        /// Local +Z is the character's front, +X the character's right.
        /// </summary>
        public void SkinBox(Vector3 c, Vector3 size, int u, int v, int w, int h, int d, int texW, int texH)
        {
            Vector3 e = size * 0.5f;
            float x0 = c.x - e.x, x1 = c.x + e.x, y0 = c.y - e.y, y1 = c.y + e.y, z0 = c.z - e.z, z1 = c.z + e.z;
            // Corners listed bottom-left, bottom-right, top-right, top-left as seen from outside.
            Face(new Vector3(x1, y0, z1), new Vector3(x0, y0, z1), new Vector3(x0, y1, z1), new Vector3(x1, y1, z1), Vector3.forward,
                 Rect(u + d, v + d, w, h, texW, texH), Color.white);                         // front
            Face(new Vector3(x0, y0, z0), new Vector3(x1, y0, z0), new Vector3(x1, y1, z0), new Vector3(x0, y1, z0), Vector3.back,
                 Rect(u + d + w + d, v + d, w, h, texW, texH), Color.white);                 // back
            Face(new Vector3(x1, y0, z0), new Vector3(x1, y0, z1), new Vector3(x1, y1, z1), new Vector3(x1, y1, z0), Vector3.right,
                 Rect(u, v + d, d, h, texW, texH), Color.white);                             // character's right
            Face(new Vector3(x0, y0, z1), new Vector3(x0, y0, z0), new Vector3(x0, y1, z0), new Vector3(x0, y1, z1), Vector3.left,
                 Rect(u + d + w, v + d, d, h, texW, texH), Color.white);                     // character's left
            Face(new Vector3(x1, y1, z1), new Vector3(x0, y1, z1), new Vector3(x0, y1, z0), new Vector3(x1, y1, z0), Vector3.up,
                 Rect(u + d, v, w, d, texW, texH), Color.white);                             // top
            Face(new Vector3(x1, y0, z0), new Vector3(x0, y0, z0), new Vector3(x0, y0, z1), new Vector3(x1, y0, z1), Vector3.down,
                 Rect(u + d + w, v, w, d, texW, texH), Color.white);                         // bottom
        }

        /// <summary>Flat-coloured box (uses the white centre of whatever texture is bound).</summary>
        public void ColorBox(Vector3 c, Vector3 size, Color color, bool skipBottom = false)
        {
            Vector3 e = size * 0.5f;
            float x0 = c.x - e.x, x1 = c.x + e.x, y0 = c.y - e.y, y1 = c.y + e.y, z0 = c.z - e.z, z1 = c.z + e.z;
            var r = new Rect(0.5f, 0.5f, 0f, 0f);
            Face(new Vector3(x1, y0, z1), new Vector3(x0, y0, z1), new Vector3(x0, y1, z1), new Vector3(x1, y1, z1), Vector3.forward, r, color);
            Face(new Vector3(x0, y0, z0), new Vector3(x1, y0, z0), new Vector3(x1, y1, z0), new Vector3(x0, y1, z0), Vector3.back, r, color);
            Face(new Vector3(x1, y0, z0), new Vector3(x1, y0, z1), new Vector3(x1, y1, z1), new Vector3(x1, y1, z0), Vector3.right, r, color);
            Face(new Vector3(x0, y0, z1), new Vector3(x0, y0, z0), new Vector3(x0, y1, z0), new Vector3(x0, y1, z1), Vector3.left, r, color);
            Face(new Vector3(x1, y1, z1), new Vector3(x0, y1, z1), new Vector3(x0, y1, z0), new Vector3(x1, y1, z0), Vector3.up, r, color);
            if (!skipBottom)
                Face(new Vector3(x1, y0, z0), new Vector3(x0, y0, z0), new Vector3(x0, y0, z1), new Vector3(x1, y0, z1), Vector3.down, r, color);
        }

        /// <summary>Box rotated around its centre (used for curved scythe blades etc.).</summary>
        public void ColorBoxRotated(Vector3 c, Vector3 size, Quaternion rot, Color color)
        {
            int start = verts.Count;
            ColorBox(Vector3.zero, size, color);
            for (int i = start; i < verts.Count; i++)
            {
                verts[i] = c + rot * verts[i];
                norms[i] = rot * norms[i];
            }
        }

        static Rect Rect(int px, int py, int pw, int ph, int texW, int texH)
        {
            const float inset = 0.02f; // avoids bleeding between skin regions
            float u0 = (px + inset) / texW, u1 = (px + pw - inset) / texW;
            float vTop = 1f - (py + inset) / texH, vBottom = 1f - (py + ph - inset) / texH;
            return new Rect(u0, vBottom, u1 - u0, vTop - vBottom);
        }

        void Face(Vector3 bl, Vector3 br, Vector3 tr, Vector3 tl, Vector3 n, Rect uv, Color color)
        {
            int i = verts.Count;
            verts.Add(bl); verts.Add(br); verts.Add(tr); verts.Add(tl);
            for (int k = 0; k < 4; k++) { norms.Add(n); cols.Add(color); }
            uvs.Add(new Vector2(uv.xMin, uv.yMin));
            uvs.Add(new Vector2(uv.xMax, uv.yMin));
            uvs.Add(new Vector2(uv.xMax, uv.yMax));
            uvs.Add(new Vector2(uv.xMin, uv.yMax));
            tris.Add(i); tris.Add(i + 3); tris.Add(i + 2);
            tris.Add(i); tris.Add(i + 2); tris.Add(i + 1);
        }

        public Mesh ToMesh(string name = "Voxel")
        {
            var m = new Mesh { name = name };
            if (verts.Count > 65000) m.indexFormat = UnityEngine.Rendering.IndexFormat.UInt32;
            m.SetVertices(verts);
            m.SetNormals(norms);
            m.SetUVs(0, uvs);
            m.SetColors(cols);
            m.SetTriangles(tris, 0);
            m.RecalculateBounds();
            return m;
        }
    }
}
