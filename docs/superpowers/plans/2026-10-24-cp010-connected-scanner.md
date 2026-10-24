# CP010 connected-scanner interface and handoff
Goal: apply the CP009 mockup direction to real scanner views on S25 and Steam Deck.
- Preserve existing engine, adapters, service allowlist, transport identity gates, package, signer and saved data.
- Wrap the scanner content with native session controls, readable provenance and read-only service navigation.
- Bind sensor cards and bounded chart to existing PID values/series; never synthesize vehicle readings.
- Restyle list, fault-code, vehicle-info, gauge and advanced-chart surfaces consistently.
- Add explicit simulator flow guarded against connected/connecting sessions; ending simulation removes temporary simulated values. Block saving simulated data as vehicle evidence.
- Regression tests for source labels, simulation eligibility, save eligibility and bounded invalid-data filtering.
- Build/test/alignment/signature verification, clean GitHub build, both-device install and foreground-guarded visual QA.
- Preserve PR draft/main and old archives. Save full source, APK, evidence, hashes and handoff under CP010 artifacts and both devices Downloads.
