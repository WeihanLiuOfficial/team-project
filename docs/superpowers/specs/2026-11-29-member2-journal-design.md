# Member 2 complete journal

Continue the approved Curiosity photo + research journal story with Java 11/Swing.
Search by Sol and FHAZ/RHAZ/NAVCAM/MAST, with explicit pagination (12 per page).
NASA raw-image API supplies metadata; instrument A/B variants are mapped in the DAO.
Prefer https_url and follow image redirects. Cache only successful metadata pages.
Keep at most 32 cached queries. Show failures and empty results distinctly.

Use separate search/save/load interactors behind input boundaries, an output boundary,
controller/presenter/view model, API DAO and JSON journal DAO. Entities have no framework
imports. Journal entries include photo metadata plus the existing immutable annotation.
Save/upsert by photo ID; retain other entries and write via a temporary file + atomic move.
Malformed journals must report errors and must not be silently overwritten.
Default path: ~/.astroplan/research-journal.json; launcher supports a path argument.
The UI has query controls, a thumbnail list and note/tag editor, plus a saved-journal view.
All HTTP/disk work occurs in background workers, Swing rendering on EDT. Closing releases
listeners/cancels workers. Image failure leaves metadata and editing available.
No additional members' code changes or automatic main merges. No offline image archive.
