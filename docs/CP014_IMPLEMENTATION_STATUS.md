# CP014 catalogue and vehicle-photo status

Updated 2026-10-27. Source baseline 54eb0afeee4ad11098113f72cd073d65e9a0dbdd; this patch builds 0.9.6-photo-compat / versionCode 19, package win.fantest.autodiag.

## Catalogue
Offline vPIC model-name index: 1,628 records across 24 makes, source URLs, brand-filtered suggestions, manual-entry fallback and explicit partial/US-market scope. Not comprehensive global or Chinese coverage. Catalogue selection does not establish diagnostic support.

## Vehicle photos
Previously Android 26-28 always displayed the empty-state fallback even after a photo was selected; Android 29+ called loadThumbnail synchronously.
Replaced that branch with stream-based BitmapFactory decoding available throughout minSdk 26+, bounded to a 640-pixel edge before bitmap allocation and 640x360 after orientation/scale. Framework EXIF handles rotated/mirrored images. Decoding runs on a single worker, stale tasks are cancelled on rerender, callbacks check view generation/activity lifecycle, and the worker shuts down on destroy. Missing/revoked/damaged photos show a reselection message without clearing the profile or saved URI. Existing persistable document permissions remain unchanged.
This is user-selected photography, not a licensed catalogue image pack.

## Validation
Seven sampling boundary tests failed against the initial unimplemented sampling method, then passed after implementation. Full JVM suite: 198 tests, zero failures/errors.
Debug APK, unsigned release APK and Android-test APK builds succeeded offline. Existing Gradle deprecation/compiler warnings remain.
Three device tests were added and compiled for sampled image bounds, EXIF rotation and damaged input; NOT executed because Deck/RP2/OP7 access is unavailable.
Debug APK SHA256: D53B837DEA0BA3AAE0848D06D1BC82E7BDF621D2BDB8C6807153AFF9396A0B89.
No version 19 installation, physical photo-picker/restart validation or visual acceptance is claimed. Last verified Deck installation remains 0.9.5/code 18.

## Hardware/account state
Deck Tailscale and the S25's last local ADB target are unavailable at the latest checks. TOPDON linked-account sign-in was not confirmed after the interrupted verification attempt. No old code was resubmitted or new code requested during this patch.
TOPDON protocol, live OBD readings, real CAN capture and physical signal repeatability remain unverified. No vehicle commands were sent.

## Remaining
Physical Android 9 photo-picker, EXIF and lifecycle acceptance; phone/tablet visual QA; verified global/Chinese model/year/market data; licensed catalogue image pack and attribution; full mockup parity; remaining offline Signal Finder features; live adapter provider.

## Later device validation — 2026-10-27
The earlier offline/deployment status above is superseded: Deck connectivity returned, version 0.9.6 / code 19 installed successfully with app data retained, and all three VehiclePhotoLoaderDeviceTest tests passed on real BlissOS Android 13. Android 9/RP2+ photo-picker, restart/provider-edge cases and full visual QA remain pending. Official TopScan account sign-in and engine-on OBD readings also succeeded; this does not establish AutoDiag's TOPDON driver compatibility. See CP011_RESUMED_ACCEPTANCE.md for separate official-app and direct-AutoDiag test evidence.
