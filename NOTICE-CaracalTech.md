# Modification notice: CaracalTech Motors

This work is a modified version of **Fantest AutoDiag CP011** (Git HEAD `3e175e720c465f60a32e1a849542759a2d28f395`
plus CP011 overlays), itself derived from **AndrOBD V2.7.10** by fr3ts0n and contributors, licensed under the
**GNU General Public License v3.0** (see `LICENSE`). All original copyright and licence notices are retained.

**Modified by:** CaracalTech Motors · https://caracaltechmotors.com
**Date of modification:** 2026-10-25
**Version:** 0.8.1-cp011-caracaltech (versionCode 11)

## What changed

| # | Change | Files |
|---|---|---|
| 1 | The adapter-identity gate and read-only command guard, previously Bluetooth-only, now also protect the **USB serial** and **Wi-Fi** transports. | `UsbCommService.java`, `NetworkCommService.java` |
| 2 | Wire policy `isSafeRequest()` allows manufacturer **read** services: KWP `12 13 17 18 1A 21`, UDS `19 22`, `3E`, and `10` limited to sub-function `01`/`03`. Still blocked: `04 08 10 02 11 14 27 28 2C 2E 2F 30 31 34-37 3B 3D 85 87` and anything unknown. | `BluetoothAdapterPolicy.java`, `BluetoothIdentityGate.java` |
| 3 | `CanSignalDecoder.bigEndian()` fixed to real DBC Motorola start-bit numbering (it decoded `7\|16@0+` on `12 34` as `0x1A2B`; now `0x1234`). | `CanSignalDecoder.java` |
| 4 | Hard-coded-MAC hardware probes (`ElmCompatibilityProbeActivity`, `TopdonSdpProbeActivity`, `TopdonRfcommProbeActivity`) declared in a **debug-only** manifest; release builds no longer contain exported probe entry points. | `src/main/AndroidManifest.xml`, `src/debug/AndroidManifest.xml` |
| 5 | `SYSTEM_ALERT_WINDOW` removed at manifest merge (no code in this source draws overlays). | `src/main/AndroidManifest.xml` |
| 6 | `armeabi-v7a` added so the APK installs on 32-bit ARM devices (tablets, head units). | `androbd/build.gradle`, `jni/Application.mk` |
| 7 | Modification notice in the in-app Open Source card. | `GarageActivity.java` |
| 8 | New regression tests: `wirePolicyAllowsReadsOnly`, `verifiedAdapterReceivesManufacturerReadServices`, `bigEndianUsesDbcStartBits`. | `src/test/...` |

## Verification status (be precise)

- **Verified:** the changed pure-Java logic (policy, identity gate, command writer, CAN decoder) and all related unit
  tests compile and pass on JDK 25, against the real `library` module's `ObdProt` constants.
- **Not verified here:** the Android build itself (no Android SDK on the modifying machine), the USB and Wi-Fi
  service changes on a device, and any vehicle communication. Run `./gradlew :androbd:testDebugUnitTest
  :androbd:assembleDebug` before distributing.
- **TOPDON TopScan07DS:** still **unsupported**. On 2026-10-24 it returned 0 bytes to `ATZ` over SPP. It does not
  respond as an ELM327 adapter; its protocol and any activation are unknown.

## Source completeness

The `plugin` module is a Git submodule (`https://github.com/fr3ts0n/AndrOBD-libplugin.git`) that is not included in
this archive. Record and publish the exact submodule commit with every APK you distribute, as GPL-3.0 requires
the complete corresponding source.
