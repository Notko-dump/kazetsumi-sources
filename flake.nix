{
  description = "Kazetsumi source pack: native Browse sources for Kazetsumi";

  inputs.nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";

  outputs =
    { nixpkgs, ... }:
    let
      # Linux x86_64, like the CI and Docker builds.
      systems = [ "x86_64-linux" ];
      forAllSystems = f: nixpkgs.lib.genAttrs systems (system: f system);

      # Same SDK parts as the Dockerfile and CI: platform 37, build-tools 37.0.0 (d8).
      buildToolsVersion = "37.0.0";
    in
    {
      devShells = forAllSystems (
        system:
        let
          pkgs = import nixpkgs {
            inherit system;
            config = {
              allowUnfree = true;
              android_sdk.accept_license = true;
            };
          };
          android = pkgs.androidenv.composeAndroidPackages {
            platformVersions = [ "37.0" ];
            # 36.0.0 is the Android Gradle Plugin's default; the SDK in the store is read-only, so
            # Gradle cannot download it on demand.
            buildToolsVersions = [
              buildToolsVersion
              "36.0.0"
            ];
            includeEmulator = false;
            includeSystemImages = false;
          };
          sdk = "${android.androidsdk}/libexec/android-sdk";
        in
        {
          default = pkgs.mkShell {
            packages = [
              android.androidsdk
              pkgs.jdk21
              pkgs.openssl
              pkgs.unzip
              pkgs.zip
              pkgs.git
            ];
            ANDROID_HOME = sdk;
            ANDROID_SDK_ROOT = sdk;
            JAVA_HOME = pkgs.jdk21.home;
            # Gradle's own aapt2 download is dynamically linked and does not run on NixOS.
            GRADLE_OPTS = "-Dorg.gradle.project.android.aapt2FromMavenOverride=${sdk}/build-tools/${buildToolsVersion}/aapt2";
          };
        }
      );
    };
}
