// Blocky lit shader for characters, terrain and props.
// Lighting comes from global values driven by the day/night cycle (BackdropDirector).
Shader "SoulCraft/Voxel"
{
    Properties
    {
        _MainTex ("Texture", 2D) = "white" {}
        _Color ("Tint", Color) = (1,1,1,1)
        _Emission ("Emission", Range(0,4)) = 0
        _Cutoff ("Alpha cutoff", Range(0,1)) = 0.5
    }
    SubShader
    {
        Tags { "Queue"="AlphaTest" "RenderType"="TransparentCutout" }
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #pragma multi_compile_instancing
            #include "UnityCG.cginc"

            sampler2D _MainTex; float4 _MainTex_ST;
            fixed4 _Color; float _Emission; float _Cutoff;
            float4 _SC_SunDir;      // xyz direction towards the light
            float4 _SC_LightColor;
            float4 _SC_Ambient;
            float4 _SC_FogColor;
            float4 _SC_FogParams;   // x start, y end

            struct appdata { float4 vertex : POSITION; float3 normal : NORMAL; float2 uv : TEXCOORD0; fixed4 color : COLOR; UNITY_VERTEX_INPUT_INSTANCE_ID };
            struct v2f { float4 pos : SV_POSITION; float2 uv : TEXCOORD0; fixed4 color : COLOR; float3 light : TEXCOORD1; float fog : TEXCOORD2; UNITY_VERTEX_OUTPUT_STEREO };

            v2f vert (appdata v)
            {
                v2f o;
                UNITY_SETUP_INSTANCE_ID(v);
                UNITY_INITIALIZE_VERTEX_OUTPUT_STEREO(o);
                o.pos = UnityObjectToClipPos(v.vertex);
                o.uv = TRANSFORM_TEX(v.uv, _MainTex);
                o.color = v.color * _Color;
                float3 n = normalize(UnityObjectToWorldNormal(v.normal));
                // Blocky "face shading" like classic voxel games plus a soft directional light.
                float face = 0.8 + 0.2 * n.y - 0.1 * abs(n.x);
                float ndl = saturate(dot(n, normalize(_SC_SunDir.xyz)));
                o.light = (_SC_Ambient.rgb + _SC_LightColor.rgb * ndl * 0.75) * face;
                float dist = length(UnityObjectToViewPos(v.vertex));
                o.fog = saturate((dist - _SC_FogParams.x) / max(0.01, _SC_FogParams.y - _SC_FogParams.x));
                return o;
            }

            fixed4 frag (v2f i) : SV_Target
            {
                fixed4 c = tex2D(_MainTex, i.uv) * i.color;
                clip(c.a - _Cutoff);
                float3 rgb = c.rgb * i.light + c.rgb * _Emission;
                rgb = lerp(rgb, _SC_FogColor.rgb, i.fog);
                return fixed4(rgb, 1);
            }
            ENDCG
        }
    }
}
