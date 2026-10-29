# CP009 mockup visual parity implementation plan
Goal: replace text-heavy workspace with native phone/tablet presentation following the two supplied FANTEST mockups.
Architecture: retain GarageActivity native adaptive shell, preferences, explicit scanner intents and all scanner transport/safety code. Add reusable Canvas icon/chart drawing with offline placeholders and opt-in static demo provenance.
Reference: user supplied 808974.png (phone) and 808973.png (landscape).
Constraints: preserve package/signing/data, no vehicle commands in workspace, no automatic adapter connection, no fictional manufacturer coverage. Existing real scanner remains the destination for reads/recording; do not imply shell is receiving live telemetry.

- [x] Replace button navigation with four icon phone tabs and a compact icon landscape rail; settings exposes Connection/Fault codes/Resources/About.
- [x] Garage: compact vehicle hero, adapter connect card, highlighted scan and reports rows, truthful support note. Correct Connection tools routing from Scan to Connection.
- [x] Scan: profile row, offline/demonstration progress, module rows with status chips, supported standard OBD route; unsupported rows explain limitation.
- [x] Live: four sensor tiles, chart selector/plot, wide overview panel; offline values are dashes, optional demo explicitly labelled at every data surface. No fabricated actual/session status. Real reading/recording routes use existing explicit scanner launch.
- [x] Reports: report icon, honest saved-file entry, recording action, provenance note.
- [x] Preserve 16 KB build gate; version 0.7.0-cp009-workspace/code 9.
- [x] Full unit/build/ELF/ZIP/signature validation; real device phone/landscape screenshots and navigation. Inspect text/spacing/touch targets, demo exit and no automatic connection; preserve ongoing scanner sessions before deployment.
- [x] Commit/push validated source, build clean GitHub checkout, install both devices when no diagnostic session is active, retain rollback/evidence. PR stays draft.

Review focus: long saved model text; font scaling; narrow landscape; Android system insets/dock; demo provenance across rotation/Back. Test with physical UI dumps/screenshots and saved state rather than implementation-mirroring unit tests.

Acceptance limits and exact checks are recorded in docs/qa/CP009_VISUAL_REFERENCE_VALIDATION.md. Full S25 screen-by-screen validation and connected-scanner visual parity are not claimed complete.
