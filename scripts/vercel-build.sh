#!/usr/bin/env bash
set -euo pipefail

JDK_DIR="/tmp/temurin-jdk21"
if [ ! -x "${JDK_DIR}/bin/java" ]; then
  ARCH="$(uname -m)"
  case "${ARCH}" in
    x86_64)  ADOPTIUM_ARCH="x64" ;;
    aarch64|arm64) ADOPTIUM_ARCH="aarch64" ;;
    *)
      echo "Unsupported architecture for JDK 21: ${ARCH}" >&2
      exit 1
      ;;
  esac

  echo "Downloading Eclipse Temurin JDK 21 (${ADOPTIUM_ARCH})..."
  mkdir -p "${JDK_DIR}"
  curl -fsSL "https://api.adoptium.net/v3/binary/latest/21/ga/linux/${ADOPTIUM_ARCH}/jdk/hotspot/normal/eclipse" \
    | tar -xz --strip-components=1 -C "${JDK_DIR}"
fi

export JAVA_HOME="${JDK_DIR}"
export PATH="${JAVA_HOME}/bin:${PATH}"
export NODE_OPTIONS="--max-old-space-size=3584"

if [ -n "${VERCEL_GIT_COMMIT_SHA:-}" ] && [ -z "${GITHUB_SHA:-}" ]; then
  export GITHUB_SHA="${VERCEL_GIT_COMMIT_SHA}"
fi

echo "Using Java:"
java -version

chmod +x ./gradlew
./gradlew :app:webApp:jsBrowserDistribution \
  --no-daemon \
  --max-workers=2 \
  --console=plain \
  -Dorg.gradle.jvmargs="-Xmx3072m -Dfile.encoding=UTF-8" \
  -Dkotlin.compiler.execution.strategy=in-process

OUT_DIR="app/webApp/build/dist/js/productionExecutable"
test -f "${OUT_DIR}/index.html"
echo "Web distribution ready in ${OUT_DIR}:"
ls -lh "${OUT_DIR}"
