# Fantest AutoDiag design
Goal: full diagnostic application with broad read/write capability, including Chinese brands.
Current deliverable: a distinct GPL-3.0 derivative of the mature AndrOBD core, with vehicle profiles, research/coverage references, adapter shortcut and explicit attribution. Existing scanner and bridge remain installed.
Core functions: standard OBD data, DTC reading/confirmed clearing, advertised standard test controls, graphs, freeze-frame/readiness, vehicle information, logs and BT/USB/Wi-Fi transport.
Architecture: retain engine namespace and protocol implementation; use applicationId win.fantest.autodiag and a new workspace launcher. Manufacturer-specific support is a separate validated profile/operation layer.
Alternatives considered: USB bridge alone cannot provide vehicle diagnostics; recreating all standard protocols would duplicate an existing mature core. Reuse AndrOBD and keep GPL notices/source.
Further scope: validated UDS/KWP/DoIP/J2534 access and licensed ODX/model definitions for enhanced ECUs and write procedures. No universal all-car write support is asserted.
Verification: upstream unit tests and build; install/launch on S25 and Steam Deck; verify workspace, engine navigation and profile persistence without sending vehicle writes.
