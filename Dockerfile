# Build environment for the source pack: JDK 21 and the Android SDK parts the build needs.
# CI builds this image and runs the tests and an unsigned pack build inside it
# (.github/workflows/docker.yml), so a contributor can reproduce CI with:
#   docker build -t kazetsumi-sources . && docker run --rm kazetsumi-sources
FROM eclipse-temurin:21-jdk-noble

ENV ANDROID_HOME=/opt/android-sdk
ENV PATH="${ANDROID_HOME}/cmdline-tools/latest/bin:${PATH}"

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl unzip zip openssl git \
    && rm -rf /var/lib/apt/lists/*

# Android command-line tools, pinned by version and checksum (from Google's repository2-3.xml).
ARG CMDLINE_TOOLS=17093898
ARG CMDLINE_TOOLS_SHA1=004febf4fc1c08a429c3a8bb9811ce5b48c69652
RUN curl -fsSL -o /tmp/cmdline-tools.zip \
        "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS}_latest.zip" \
    && echo "${CMDLINE_TOOLS_SHA1}  /tmp/cmdline-tools.zip" | sha1sum -c - \
    && mkdir -p "${ANDROID_HOME}/cmdline-tools" \
    && unzip -q /tmp/cmdline-tools.zip -d "${ANDROID_HOME}/cmdline-tools" \
    && mv "${ANDROID_HOME}/cmdline-tools/cmdline-tools" "${ANDROID_HOME}/cmdline-tools/latest" \
    && rm /tmp/cmdline-tools.zip

# Same compile SDK and build tools as the app (compileSdk 37; d8 from build-tools 37.0.0).
RUN yes | sdkmanager --licenses > /dev/null \
    && sdkmanager --install "platforms;android-37.0" "build-tools;37.0.0" > /dev/null

WORKDIR /src
COPY . .
CMD ["sh", "-c", "./gradlew --no-daemon :source-api:testDebugUnitTest :sources:testDebugUnitTest && tools/build-pack.sh --unsigned"]
