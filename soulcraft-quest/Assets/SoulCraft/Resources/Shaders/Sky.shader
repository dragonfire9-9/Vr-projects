// Gradient sky dome. Colours are set per material by the day/night cycle.
Shader "SoulCraft/Sky"
{
    Properties
    {
        _Top ("Top", Color) = (0.35,0.6,1,1)
        _Horizon ("Horizon", Color) = (0.75,0.85,1,1)
        _Bottom ("Bottom", Color) = (0.2,0.25,0.3,1)
        _Glow ("Sun glow colour", Color) = (1,0.6,0.3,1)
        _GlowDir ("Sun glow direction", Vector) = (0,0,1,0)
        _GlowAmount ("Sun glow amount", Range(0,2)) = 0
    }
    SubShader
    {
        Tags { "Queue"="Background" "RenderType"="Opaque" }
        Cull Front ZWrite Off
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #pragma multi_compile_instancing
            #include "UnityCG.cginc"
            fixed4 _Top, _Horizon, _Bottom, _Glow; float4 _GlowDir; float _GlowAmount;
            struct appdata { float4 vertex : POSITION; UNITY_VERTEX_INPUT_INSTANCE_ID };
            struct v2f { float4 pos : SV_POSITION; float3 dir : TEXCOORD0; UNITY_VERTEX_OUTPUT_STEREO };
            v2f vert (appdata v)
            {
                v2f o;
                UNITY_SETUP_INSTANCE_ID(v);
                UNITY_INITIALIZE_VERTEX_OUTPUT_STEREO(o);
                o.pos = UnityObjectToClipPos(v.vertex);
                o.dir = normalize(v.vertex.xyz);
                return o;
            }
            fixed4 frag (v2f i) : SV_Target
            {
                float y = i.dir.y;
                fixed3 c = y > 0 ? lerp(_Horizon.rgb, _Top.rgb, pow(saturate(y), 0.6)) : lerp(_Horizon.rgb, _Bottom.rgb, saturate(-y * 4));
                float g = pow(saturate(dot(normalize(i.dir), normalize(_GlowDir.xyz))), 6) * _GlowAmount;
                c += _Glow.rgb * g;
                return fixed4(c, 1);
            }
            ENDCG
        }
    }
}
