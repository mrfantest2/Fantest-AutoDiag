# CP014 Vehicle catalogue and visual parity

Approved scope: preserve the existing native Android app, package, signing, saved profiles and read-only transport gates. Match supplied dark/cyan phone and landscape mockups across Garage, Scanner, Live Data and Reports.

## Catalogue contract
Stable vehicle ID; make; model; generation; year range; market; optional engine/trim; field-level source and retrieval date. Unknown fields remain unknown. Include global and Chinese manufacturers; do not label a partial dataset complete. Existing free-text profiles remain usable.

## Images
Use real licensed photographs with author, source URL, licence and modification notices. Label representative generation/trim photos. Provide user photo import and offline caching. Never substitute generated imagery as a verified vehicle photograph.

## Data sources
NHTSA vPIC is US-market scoped and insufficient alone. Supplement with separately verified market/manufacturer records. Candidate photo: Wikimedia Commons File:2021 Mitsubishi Attrage 1.2L GLX Advance Edition bodykit grey front view.jpg (CC BY-SA 4.0; attribution review pending).

## Delivery sequence
1. Catalogue schema, validation and migration tests.
2. Searchable make/model/year/market selector with coverage counts.
3. Licensed photo manifest and offline image rendering.
4. Garage and scanner visual parity; preserve real/simulated/imported provenance.
5. Automated regression, debug/release builds, Steam Deck and S25 visual acceptance.

## Acceptance
No catalogue entry implies diagnostic coverage. No automatic connection or ECU requests. Check portrait, landscape, freeform resize, large fonts, long names, image failure/offline states, navigation, recording persistence and existing 188-test baseline. Keep PR 1 draft until acceptance passes.

## Current status
Planning/source inspection only; no CP014 APK built or deployed. Termux errors separately traced to win.fantest.androidcommander Refresh Direct Commander status calls while allow-external-apps is disabled; not caused by AutoDiag USB claims.