#!/usr/bin/env bash
# Builds everything into dist/:
#   Lumina-<ver>.jar        Fabric mod (shader pack + sounds + particles + 3D models, all in one)
#   Lumina-Shaders.zip      Stand-alone shader pack (Iris / OptiFine)
#   Lumina-Resources.zip    Stand-alone resource pack (sounds, particles, 3D models)
set -euo pipefail
cd "$(dirname "$0")"
VERSION=1.0.0
BUILD=build
rm -rf "$BUILD" && mkdir -p "$BUILD"/{stubs,classes,jar,rp} dist

echo "==> Validating shaders"
if command -v glslangValidator >/dev/null; then
  python3 tools/validate_shaders.py shaderpack/shaders
else
  echo "   (glslangValidator not installed - skipping)"
fi

echo "==> Shader pack"
rm -f dist/Lumina-Shaders.zip
(cd shaderpack && zip -qr -X ../dist/Lumina-Shaders.zip shaders)

echo "==> Resource pack"
cp -r resources/assets "$BUILD/rp/"
cp resources/assets/lumina/icon.png "$BUILD/rp/pack.png"
cat > "$BUILD/rp/pack.mcmeta" <<JSON
{
  "pack": {
    "pack_format": 34,
    "supported_formats": { "min_inclusive": 15, "max_inclusive": 99 },
    "description": "§6Lumina§r - sounds, soft particles & 3D view models"
  }
}
JSON
rm -f dist/Lumina-Resources.zip
(cd "$BUILD/rp" && zip -qr -X ../../dist/Lumina-Resources.zip .)

echo "==> Compiling mod"
javac --release 17 -d "$BUILD/stubs" $(find stubs -name '*.java')
javac --release 17 -cp "$BUILD/stubs" -d "$BUILD/classes" $(find src/main/java -name '*.java')

echo "==> Packaging jar"
cp -r "$BUILD/classes/." "$BUILD/jar/"
cp -r resources/assets "$BUILD/jar/"
sed "s/\${version}/$VERSION/" resources/fabric.mod.json > "$BUILD/jar/fabric.mod.json"
mkdir -p "$BUILD/jar/lumina"
cp dist/Lumina-Shaders.zip "$BUILD/jar/lumina/"
cp LICENSE "$BUILD/jar/LICENSE_lumina"
rm -f dist/Lumina-*.jar
jar --create --file "dist/Lumina-$VERSION.jar" -C "$BUILD/jar" .

ls -lh dist
