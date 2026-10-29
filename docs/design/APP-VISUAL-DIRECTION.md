# Approved app visual direction
Approved phone and tablet visual concepts, 23 October 2026. These are design references; demo values are not verified vehicle telemetry.
## Design tokens
Background #0B1420; cards #152335; cyan #20D4F0; primary text #F3F7FC; secondary text #9FB0C4. Minimum48dp controls, rounded panels, readable contrast, scalable text, native accessibility labels and keyboard/gamepad focus.
## Phone
Stack vehicle, connection, scan and report panels with bottom navigation. Live/scan mockups require explicit demo badges until real telemetry exists.
## Tablet
Landscape: persistent left navigation, central diagnostic gauges/charts, right vehicle/module details. Portrait and split-screen stack panels by available width. Never infer usable width from device marketing category.
## Steam Deck
Compact landscape workspace, minimum48dp controls, all short-height content scrollable, focus navigation and no clipped labels at1280x800.
## First implementation checkpoint
Responsive Garage, Connection, Resources and About shell. Sidebar and two-column Garage at >=840dp with normal font scale; compact stacked layout otherwise. Preserve profile preference keys and original scanner engine. Scanner and bridge launch through explicit buttons. Scan/Live/Reports integration is subsequent scope; no dead navigation or fabricated live gauges.
## Connection and write truth
Default connection status unverified. Starting the scanner/bridge does not prove connectivity. Chinese/global brand profiles do not establish enhanced coverage. Live reads/writes, coding and flashing remain unverified/unavailable. No new vehicle command paths.
## Verification
Check every new tab/action, profile save/cancel and restart, launch/back paths, compact/wide portrait/landscape, system insets, large fonts and bounds. Record S25/Deck evidence separately. Screenshot inspection cannot establish frame-time performance.

## Original visual references
These images are concept mockups with demo data, not implemented product screenshots.

![Phone direction](images/phone-direction.png)

![Tablet landscape direction](images/tablet-direction.png)
