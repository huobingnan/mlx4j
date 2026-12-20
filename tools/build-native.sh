#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
NATIVE_ROOT="${MLX4J_NATIVE_DIR:-$ROOT/.native}"
SRC_ROOT="$NATIVE_ROOT/src"
BUILD_ROOT="$NATIVE_ROOT/build"
PREFIX="$NATIVE_ROOT/install"
WHEEL_ROOT="$NATIVE_ROOT/wheels"
MLX_PREFIX="$NATIVE_ROOT/mlx"
CMAKE="${CMAKE:-$HOME/env/cmake/CMake.app/Contents/bin/cmake}"
JOBS="${JOBS:-4}"

MLX_C_TAG="v0.4.1"
MLX_C_COMMIT="d5e49a7078eb98b9afbc8e88d23ede6dec49fba5"
MLX_VERSION="0.30.1"

mkdir -p "$SRC_ROOT" "$BUILD_ROOT"

checkout() {
  local name="$1" url="$2" tag="$3" expected="${4:-}"
  local dir="$SRC_ROOT/$name"
  if [ ! -d "$dir/.git" ]; then
    git clone --depth 1 --branch "$tag" "$url" "$dir"
  fi
  local actual
  actual="$(git -C "$dir" rev-parse HEAD)"
  if [ -n "$expected" ] && [ "$actual" != "$expected" ]; then
    echo "$name is at $actual, expected $expected ($tag). Remove $dir and retry." >&2
    exit 1
  fi
  printf '%s: %s (%s)\n' "$name" "$tag" "$actual"
}

checkout "mlx-c" "https://github.com/ml-explore/mlx-c.git" "$MLX_C_TAG" "$MLX_C_COMMIT"

# Building MLX itself requires Apple's Metal command-line compiler. The official
# mlx-metal wheel contains the same pinned MLX dylib, headers, CMake package
# configuration, and already-built metallib, so it can host the C binding build
# on a machine that only has Command Line Tools.
if [ ! -f "$MLX_PREFIX/mlx/share/cmake/MLX/MLXConfig.cmake" ]; then
  mkdir -p "$WHEEL_ROOT"
  python3 -m pip download "mlx-metal==$MLX_VERSION" \
    --only-binary=:all: --no-deps \
    --platform macosx_14_0_arm64 --python-version 3.13 \
    -d "$WHEEL_ROOT"
  wheel="$(find "$WHEEL_ROOT" -maxdepth 1 -name "mlx_metal-${MLX_VERSION}-*.whl" -print -quit)"
  if [ -z "$wheel" ]; then
    echo "No mlx-metal wheel for $MLX_VERSION in $WHEEL_ROOT" >&2
    exit 1
  fi
  mkdir -p "$MLX_PREFIX"
  unzip -q -o "$wheel" -d "$MLX_PREFIX"
fi

if [ ! -f "$BUILD_ROOT/CMakeCache.txt" ]; then
  "$CMAKE" -S "$SRC_ROOT/mlx-c" -B "$BUILD_ROOT" \
    -DCMAKE_BUILD_TYPE=Release \
    -DCMAKE_INSTALL_PREFIX="$PREFIX" \
    -DCMAKE_INSTALL_RPATH='@loader_path' \
    -DBUILD_SHARED_LIBS=ON \
    -DMLX_C_BUILD_EXAMPLES=OFF \
    -DMLX_BUILD_TESTS=OFF \
    -DMLX_BUILD_EXAMPLES=OFF \
    -DMLX_BUILD_BENCHMARKS=OFF \
    -DMLX_BUILD_PYTHON_BINDINGS=OFF \
    -DMLX_C_USE_SYSTEM_MLX=ON \
    -DCMAKE_PREFIX_PATH="$MLX_PREFIX/mlx"
fi

"$CMAKE" --build "$BUILD_ROOT" --config Release --parallel "$JOBS"
"$CMAKE" --install "$BUILD_ROOT" --config Release
mkdir -p "$PREFIX/lib"
cp -f "$MLX_PREFIX/mlx/lib/libmlx.dylib" "$PREFIX/lib/"
cp -f "$MLX_PREFIX/mlx/lib/mlx.metallib" "$PREFIX/lib/"

RESOURCE_ROOT="$ROOT/mlx4j-core/src/main/resources"
RESOURCE_DIR="$RESOURCE_ROOT/stone/mlx4j/core/native/mlx-c-${MLX_C_TAG#v}/macos-aarch64"
mkdir -p "$RESOURCE_DIR"
cp -f "$PREFIX/lib/libmlxc.dylib" "$RESOURCE_DIR/"
cp -f "$PREFIX/lib/libmlx.dylib" "$RESOURCE_DIR/"
# GitHub rejects blobs above 100 MiB. The metallib is ~100.3 MiB on disk,
# so keep it gzip-compressed in the repository and inflate it at extraction.
gzip -9 -n -c "$PREFIX/lib/mlx.metallib" > "$RESOURCE_DIR/mlx.metallib.gz"
rm -f "$RESOURCE_DIR/mlx.metallib"

LICENSE_DIR="$RESOURCE_ROOT/META-INF/licenses"
mkdir -p "$LICENSE_DIR"
cp -f "$SRC_ROOT/mlx-c/LICENSE" "$LICENSE_DIR/mlx-c-LICENSE.txt"
cp -f "$(find "$MLX_PREFIX" -path '*.dist-info/licenses/LICENSE' -print -quit)" \
  "$LICENSE_DIR/mlx-LICENSE.txt"

echo
echo "Native libraries installed under: $PREFIX"
echo "Bundled native resources staged under: $RESOURCE_DIR"
echo "Run Java tests with MLX4J_NATIVE_DIR=$PREFIX"
