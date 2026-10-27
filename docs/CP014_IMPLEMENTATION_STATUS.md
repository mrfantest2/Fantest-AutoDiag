# CP014 catalogue implementation checkpoint

Implemented: offline vPIC model-name index (1628 records, 24 makes), brand-filtered model suggestions, manual-entry fallback and explicit partial/US-market scope. Source URLs are retained in each TSV row. This is not comprehensive global or Chinese-market coverage. No diagnostic compatibility inferred.

Validation: :library:test, :androbd:testDebugUnitTest, :androbd:assembleDebug and :androbd:assembleRelease completed successfully; 191 tests, zero failures/errors. No physical selector or photo-picker acceptance yet. No CP014 APK deployed. Version remains CP013 pending final acceptance/version bump.

Remaining: global/Chinese source enrichment, licensed image pack/attribution, asynchronous image loading and legacy Android thumbnail support, year/market selection, complete scanner visual parity and physical QA on both devices.

Known photo limitation: Android 26-28 shows the empty-state fallback; selected photos currently render on Android 29+. Neither image loading performance nor restart/provider edge cases have physical acceptance yet.