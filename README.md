# NOVA MCBE — Android launcher project

NOVA MCBE 1.2.0 is a landscape-first Android launcher shell using the cyan C logo supplied for this project.

## Target

- Minecraft Bedrock 26.60+ (also commonly displayed in internal build notation as 1.26.60+)
- Includes 26.70 in the target range
- Android min SDK 26; compile/target SDK 36
- Java-only application code; compatible with ARM64 Android devices
- Android app category is set to `game`

## Included

- GitHub Releases update sensor: configure `owner/repository`, checks the latest public GitHub Release, compares semantic version tags, and opens the APK release asset when available
- Performance dashboard showing actual available RAM and NOVA library/free storage (not fabricated Minecraft FPS)
- Mod file extension detection/status for `.mcmod`, `.levimod`, and `.so`
- Expanded shader/resource-pack browsing shortcut and loader compatibility status

- Landscape-first dashboard inspired by the general launcher layout requested, with an original NOVA design
- APK import using Android's system package installer
- Installed Minecraft/app picker and launch handoff
- Local file library for `.mcmod`, `.levimod`, `.so`, `.mcpack`, `.mcaddon`, texture packs, skin PNGs and cape artwork
- Force Compatible action for `.mcpack` and `.mcaddon` archives: rewrites `header.min_engine_version` (or root `min_engine_version`) to the chosen 1.26.70 or 1.26.60 target and saves a separate copy
- Bedrock pack handoff to Minecraft for `.mcpack` / `.mcaddon` / `.mcworld`
- Shortcuts to MCPEDL and CurseForge Bedrock content pages
- User-enabled draggable floating quick-access panel using Android overlay permission
- App icon generated from the supplied image; caption under the logo was removed

## Build into an APK

This environment did not have the Android SDK, Android build-tools, or Gradle installed, so no APK was compiled here.

On a computer with Android Studio:

1. Extract this project folder.
2. Open the `NOVA_MCBE_Android_Project` folder in Android Studio.
3. Allow Gradle to sync and install Android SDK Platform 36 if prompted.
4. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Android Studio writes the debug APK to `app/build/outputs/apk/debug/app-debug.apk`.

The project uses Android Gradle Plugin 9.5.0 and Gradle 9.6.0. A compatible JDK 17+ is needed.

## Important compatibility limits

- NOVA does not patch or modify Minecraft APKs. Imported APKs are installed by Android's package installer, then selected from the launch list.
- `.mcpack`, `.mcaddon`, and `.mcworld` files can be passed to Minecraft's normal import flow when Android has a compatible app installed.
- `.mcmod`, `.levimod`, and `.so` files are stored and listed. NOVA does not load arbitrary native libraries into Minecraft. They require a loader that explicitly supports the file format, architecture, package, and exact Bedrock build.
- Force Compatible is a manifest metadata override for valid `.mcpack` / `.mcaddon` ZIP archives only. It does not translate scripting APIs, fix broken pack code, convert Java shaders, patch native libraries, or guarantee runtime compatibility. It creates a separate copy and leaves the source file unchanged.
- A Java Iris/OptiFine shader is not directly usable as a Bedrock shader. The shader/resource pack and its loader must support the target Bedrock rendering system.
- Skin PNGs are stored for manual import through Minecraft's skin interface. A cape PNG alone cannot unlock or apply an account-linked cape.
- Download buttons open the provider's website in the browser; the app does not scrape or mirror third-party content.
- The floating overlay requires Android's **Display over other apps** permission. Android may show a persistent notification while it is active.
- The launcher does not claim an FPS increase or invent a live FPS reading for another app. Actual FPS depends on Minecraft, the device, renderer, world, and installed packs.

## Version note

Mojang's public release/changelog naming uses `26.70`; the project labels its compatibility target `26.60+` to include `26.70`. It does not guarantee third-party loader compatibility for every build in that range.

If Android SDK Platform 36 and build-tools are already configured, you can also run `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`) from the project directory.


## GitHub update sensor setup

1. Create a public GitHub repository for NOVA.
2. Upload the project source.
3. Build a signed APK and create a GitHub Release with a version tag such as `v1.2.0`.
4. Attach the APK file to that Release.
5. In NOVA, open Settings → Set GitHub Repository and enter `owner/repository`.
6. Use Check GitHub Updates. The app checks the latest public Release API and offers the attached APK download link.

The updater does not silently install APKs; Android package installation and user confirmation remain required. A GitHub commit alone is not treated as an app update: publish a Release and attach the APK.
