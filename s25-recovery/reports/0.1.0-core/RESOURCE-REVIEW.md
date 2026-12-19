# Diagnostic resource review — 23 October 2026
Curated primary-source research; no exhaustive or all-vehicle coverage claim.
| Source | Use | Integration status |
|---|---|---|
| https://github.com/fr3ts0n/AndrOBD | Native Android standard ELM/OBD engine, reading, clearing, graphs, logs, transports | Selected GPL-3.0 foundation, pinned V2.7.10 commit 8c1e094700b70ed090fd544984a6bba8acfc382b |
| https://github.com/rnd-ash/ecu_diagnostics | UDS/KWP/OBD protocols with J2534/SocketCAN paths | Future enhanced layer; GPL-3.0 |
| https://github.com/pylessard/python-udsoncan | UDS protocol/reference implementation | Candidate; MIT |
| https://github.com/mercedes-benz/odxtools | ODX definitions and request/response encoding | Candidate for authorised data imports |
| https://www.asam.net/standards/detail/mcd-2-d/ | Vehicle/ECU diagnostic definition model | Explains per-variant function data requirement |
| https://github.com/OBDb/BYD-Atto-3 | BYD model repository | Reference; exact data contents/model suitability not validated or imported |
| https://github.com/OBDb/BYD-Dolphin-Mini | BYD model repository | Reference only |
| https://github.com/OBDb/Haval-H6-HEV | Haval model repository; upstream CC-BY-SA-4.0 | Reference only |
| https://docs.openvehicles.com/en/latest/components/vehicle_mgev/docs/index.html | Model-specific MG EV telemetry/diagnostics | Reference, different hardware/model applicability |
| https://github.com/aciseau/geely-ex5-obd-mqtt-gateway | Geely EX5 read-only UDS telemetry research | Model-specific reference, not coding implementation |
| https://github.com/commaai/opendbc | CAN and model integration research | Not a universal service/reset/coding database |
| https://github.com/Ircama/ELM327-emulator | Multi-ECU bench simulator | CC BY-NC-SA; not bundled in app |
| https://www.topdon.com/pages/vehicle-coverage | Official per-product/model/function check | Exact hardware model still required |
| https://service.topdon.com/portal/zh/kb/articles/topscan-faq | TopScan USB power and diagnostic connection information | USB enumeration alone does not identify a diagnostic transport |
Implementation boundary: standard OBD functions first; Chinese makes included in vehicle profiles without falsely enabling enhanced support. ABS/SRS/body/EV modules, service functions, coding and programming require model/ECU-specific data, addressing, supported transport and any required authorised access. No proprietary OEM data dumps, seed-key bypasses or firmware files are bundled.
Current hardware: original TOPDON model unidentified; USB claims/restoration pass, ATI silent at four baud rates; live vehicle communication and writing not verified.
