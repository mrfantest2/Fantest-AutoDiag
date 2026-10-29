# AutoDiag Light and Dark appearance
User request: retain the existing dark appearance and add a white daytime appearance.
Implementation choice: a saved app-wide Dark / Light / Follow system selector. Default remains Dark.
Use native matching window/dialog themes and one centralized palette for custom screens and charts.
Keep vehicle artwork and user-selected trace colors intact. Never modify diagnostics, profiles or recordings.
Approaches: screen-by-screen duplication would drift; forced Android inversion cannot reliably style custom charts. Shared palette and native styles fit the existing native Java UI.
Acceptance: switching, restart persistence, themed navigation/dialogs, readable foregrounds, regressions, same-signature update. Steam Deck preferred for QA; S25 update as authorized.
