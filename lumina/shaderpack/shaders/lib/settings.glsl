// ============================================================================
//  LUMINA SHADERS - user settings
//  Every "// [ ... ]" list becomes an option in the in-game shader menu.
// ============================================================================

// ---- Shadows --------------------------------------------------------------
const int   shadowMapResolution = 2048;  // [1024 2048 3072 4096]
const float shadowDistance      = 128.0; // [64.0 96.0 128.0 160.0 192.0 256.0]
const float sunPathRotation     = -28.0; // [-45.0 -35.0 -28.0 -20.0 -10.0 0.0 10.0 20.0 30.0]
const bool  shadowHardwareFiltering = true;
const float shadowDistanceRenderMul = 1.0;
const float ambientOcclusionLevel   = 1.0;

#define SHADOW_SAMPLES 12        // [4 8 12 16 24]
#define SHADOW_SOFTNESS 1.0      // [0.5 0.75 1.0 1.5 2.0 3.0]
#define COLORED_SHADOWS

// ---- Lighting -------------------------------------------------------------
#define SUN_BRIGHTNESS 1.0       // [0.5 0.75 1.0 1.25 1.5 2.0]
#define AMBIENT_BRIGHTNESS 1.0   // [0.5 0.75 1.0 1.25 1.5 2.0]
#define BLOCKLIGHT_BRIGHTNESS 1.0 // [0.5 0.75 1.0 1.25 1.5 2.0]
#define MIN_LIGHT 0.012          // [0.0 0.006 0.012 0.025 0.05]
#define DYNAMIC_HANDLIGHT
#define HANDLIGHT_BRIGHTNESS 1.0 // [0.5 0.75 1.0 1.5 2.0]
#define TORCH_FLICKER
#define EMISSIVE_STRENGTH 1.0    // [0.0 0.5 1.0 1.5 2.0 3.0]
#define SPECULAR_HIGHLIGHTS
#define RAIN_PUDDLES

// ---- Atmosphere -----------------------------------------------------------
#define GODRAYS
#define GODRAY_STRENGTH 1.0      // [0.25 0.5 0.75 1.0 1.5 2.0 3.0]
#define GODRAY_STEPS 12          // [6 8 12 16 24]
#define FOG_DENSITY 1.0          // [0.0 0.5 1.0 1.5 2.0]
#define ROUND_SUN

// ---- Water ----------------------------------------------------------------
#define WATER_REFLECTIONS
#define WATER_WAVES
#define WATER_WAVE_HEIGHT 1.0    // [0.25 0.5 1.0 1.5 2.0]
#define WATER_CAUSTICS
#define SSR_STEPS 28             // [12 20 28 40]

// ---- Animation ------------------------------------------------------------
#define WAVING_FOLIAGE
#define WAVING_SPEED 1.0         // [0.5 0.75 1.0 1.5 2.0]
#define WAVING_STRENGTH 1.0      // [0.25 0.5 1.0 1.5 2.0]
#define VIEWMODEL_SWAY
#define VIEWMODEL_SWAY_STRENGTH 1.0 // [0.25 0.5 1.0 1.5 2.0]
#define VIEWMODEL_BREATHING

// ---- Post processing ------------------------------------------------------
#define EXPOSURE 1.0             // [0.5 0.75 1.0 1.25 1.5 2.0]
#define AUTO_EXPOSURE
#define BLOOM
#define BLOOM_STRENGTH 1.0       // [0.25 0.5 0.75 1.0 1.5 2.0]
#define LENS_FLARE
#define LENS_FLARE_STRENGTH 1.0  // [0.25 0.5 1.0 1.5 2.0]
#define ANAMORPHIC_GLARE
#define VIGNETTE
#define VIGNETTE_STRENGTH 1.0    // [0.5 1.0 1.5]
#define CHROMATIC_ABERRATION
#define FILM_GRAIN
#define SATURATION 1.08          // [0.8 0.9 1.0 1.08 1.15 1.25]
#define CONTRAST 1.04            // [0.9 1.0 1.04 1.1 1.2]

// ---- Material IDs (see block.properties) ----------------------------------
#define ID_LEAVES     10001.0
#define ID_PLANT      10002.0
#define ID_PLANT_LOW  10003.0
#define ID_PLANT_HIGH 10004.0
#define ID_EMISSIVE   10005.0
#define ID_LAVA       10006.0
#define ID_FIRE       10007.0
#define ID_WATER      10008.0
#define ID_GLASS      10009.0
#define ID_METAL      10010.0
#define ID_POLISHED   10011.0
#define ID_GEM        10012.0
