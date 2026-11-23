# Teaclave Java TEE SDK on Ubuntu 26.04 + Intel SGX SDK 2.30 / DCAP 1.27 (MOCK_IN_SVM + TEE_SDK).
# EMBEDDED_LIB_OS (Occlum) is not supported: Occlum has no packages for this release.
#
#   docker build --platform linux/amd64 -f tools/cicd/ubuntu-26.04/Dockerfile -t teaclave-java-tee-sdk:ubuntu26.04 .

FROM ubuntu:26.04 AS base

SHELL ["/bin/bash", "-o", "pipefail", "-c"]

ARG SGX_SDK_VERSION=2.30.101.1
ARG SGX_REPO=https://download.01.org/intel-sgx
ARG GRAALVM_VERSION=22.2.0

ENV DEBIAN_FRONTEND=noninteractive \
    GRAALVM_HOME=/root/tools/graalvm-ce-java17-${GRAALVM_VERSION} \
    JAVA_HOME=/root/tools/graalvm-ce-java17-${GRAALVM_VERSION} \
    PATH=/root/tools/graalvm-ce-java17-${GRAALVM_VERSION}/bin:${PATH}

RUN apt-get update \
  && apt-get install -y --no-install-recommends \
    build-essential ca-certificates curl git jq libarchive-tools maven openssl python3 zlib1g-dev \
  && curl -fsSL "${SGX_REPO}/sgx_repo/ubuntu/intel-sgx-deb.key" -o /usr/share/keyrings/intel-sgx.asc \
  && echo "deb [arch=amd64 signed-by=/usr/share/keyrings/intel-sgx.asc] ${SGX_REPO}/sgx_repo/ubuntu resolute main" \
    > /etc/apt/sources.list.d/intel-sgx.list \
  && apt-get update \
  && apt-get install -y --no-install-recommends \
    libsgx-urts libsgx-quote-ex-dev \
    libsgx-dcap-ql-dev libsgx-dcap-quote-verify-dev libsgx-dcap-default-qpl \
  && rm -rf /var/lib/apt/lists/*

# GNU tar 1.35 (26.04) fails to create nested dirs under Rosetta/QEMU x86 emulation ("Cannot mkdir:
# Function not implemented"); bsdtar works everywhere, so it is used for all archive extraction.

# Intel SGX SDK (paths below are hard-coded by the SDK build: /opt/teesdk/sgxsdk).
RUN curl -fsSL -o /tmp/sgx_sdk.bin \
    "${SGX_REPO}/latest/linux-latest/distro/ubuntu26.04-server/sgx_linux_x64_sdk_${SGX_SDK_VERSION}.bin" \
  && sed -i '0,/^tar zxf/s//bsdtar zxf/' /tmp/sgx_sdk.bin \
  && chmod +x /tmp/sgx_sdk.bin \
  && /tmp/sgx_sdk.bin --prefix /opt/teesdk \
  && rm /tmp/sgx_sdk.bin

# GraalVM CE 22.2 (Java 17) + native-image. The graalvm.org component catalog is gone: install from the release jar.
RUN mkdir -p /root/tools \
  && base="https://github.com/graalvm/graalvm-ce-builds/releases/download/vm-${GRAALVM_VERSION}" \
  && curl -fsSL "${base}/graalvm-ce-java17-linux-amd64-${GRAALVM_VERSION}.tar.gz" | bsdtar -xzf - -C /root/tools \
  && curl -fsSL -o /tmp/native-image.jar "${base}/native-image-installable-svm-java17-linux-amd64-${GRAALVM_VERSION}.jar" \
  && gu install -L /tmp/native-image.jar \
  && rm /tmp/native-image.jar

# --- Build the SDK and install it to /opt/javaenclave ---------------------------------------
FROM base AS sdk

COPY . /tmp/teaclave-sdk
WORKDIR /tmp/teaclave-sdk
# Intel dropped the stdc_ex POSIX layer after SGX SDK 2.17; rebuild it against the installed SDK.
RUN make -C third-party-libs/sgx-stdc-ex install clean \
  && mvn -q install:install-file -DgroupId=org.graalvm.compiler -DartifactId=graal-processor \
    -Dversion=22.2.0 -Dpackaging=jar -Dfile="${GRAALVM_HOME}/lib/graal/graal-processor.jar" \
  && mvn -f third-party-libs/bouncycastle-native/pom.xml clean install -DskipTests \
  && mvn -f sdk/pom.xml clean install -DskipTests \
  && mkdir -p /opt/javaenclave \
  && cp -r sdk/native/bin sdk/native/config sdk/native/stubs sdk/native/script/build_app /opt/javaenclave/ \
  && rm -rf /tmp/teaclave-sdk
WORKDIR /
