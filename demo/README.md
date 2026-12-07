# AstroPlan Live Demo Kit

Everything needed to run the final-presentation demo on **any** computer: pull the repo, add the API keys, run one setup script, and launch.

```
demo/
├── README.md               ← this guide
├── setup-demo-data.cmd     ← Windows: double-click
├── setup-demo-data.ps1     ← Windows: the script the .cmd runs
├── setup-demo-data.sh      ← macOS / Linux
├── run-demo.cmd            ← Windows: double-click to launch AstroPlan
└── seed/
    └── astroplan/
        └── watchlist.json  ← Tab 1: two asteroids saved "in an earlier session"
.run/AstroPlan Demo.run.xml ← IntelliJ run configuration (appears in the Run menu)
```

---

## 1. Get the latest code

```sh
git switch main
git pull
```

## 2. Add the API keys (Tabs 1 and 4 only)

Tabs 2 and 3 need no keys. Keys are **never committed**; put them on the demo computer only.

1. In the repository root, copy `.env.example` to a new file named `.env`.
2. Fill in both lines:
   ```dotenv
   NASA_API_KEY=...
   N2YO_API_KEY=...
   ```
   `.env` is in `.gitignore`. AstroPlan reads it from the **working directory**, which is the repository root when launched as described below.

Without keys, Tabs 1 and 4 show a password field with a **Connect** button: paste the key there instead.

## 3. Install the demo data

| Computer | What to do |
|---|---|
| Windows | Double-click `demo\setup-demo-data.cmd` |
| macOS / Linux | In a terminal at the repository root: `bash demo/setup-demo-data.sh` |

The script:
- copies `demo/seed/astroplan/*.json` to `~/.astroplan/` (and `demo/seed/satellite-tracker/*.json` to `~/.satellite-tracker/`, if that folder exists);
- renames any file it replaces to `<name>.bak-<timestamp>` first, so no data is lost;
- reports whether `NASA_API_KEY` / `N2YO_API_KEY` are set (values are never printed) and which Java is on the PATH.

**Run it again right before the presentation** to reset the demo after rehearsals.

## 4. Launch AstroPlan

### IntelliJ IDEA
1. **File → Open…** → select the repository folder → trust the project. Wait for Maven to finish importing.
2. **File → Project Structure → Project → SDK**: any JDK 11 or newer.
3. In the run-configuration drop-down at the top right, pick **AstroPlan Demo** → click the green **▶**.
   - Fallback: open `src/main/java/app/AstroPlanApplication.java` and click the green ▶ next to `main`.

### VS Code
1. Install the **Extension Pack for Java** (Microsoft) and a JDK 11+.
2. **File → Open Folder…** → select the repository folder. Wait until the status bar shows the Java project is ready.
3. Open `src/main/java/app/AstroPlanApplication.java` and click **Run** above `public static void main`.
   VS Code runs from the workspace folder, so `.env` is found.
4. If it fails with `AstroPlanAppBuilder cannot be resolved` and the command line shows `jdt.ls-java-project`, VS Code opened the file without loading the Maven project:
   - Make sure the opened folder is the repository root (the one containing `pom.xml`), not a parent folder or a single file.
   - **Ctrl+Shift+P → "Java: Clean Java Language Server Workspace" → Restart and delete**, then wait for the Maven import to finish (the **Java Projects** panel should list `TeamProject`).
   - Or skip the IDE and use the command line below.

### Command line (needs Maven 3.8+)
Windows: double-click `demo\run-demo.cmd`. Or, in a terminal at the repository root:
```sh
mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.mainClass=app.AstroPlanApplication"
```
Keep the quotes: without them PowerShell splits the argument at the dot and Maven reports `Unknown lifecycle phase ".mainClass=..."`.

The window opens with four tabs: **NEO Hazard Monitor · Mars Research Journal · Session Planner · Satellite Tracker**.

## 5. Pre-flight checklist (5 minutes before presenting)

- [ ] `git pull`, then run the setup script once more (resets the demo data).
- [ ] Setup script shows both keys as **OK**.
- [ ] Launch AstroPlan, maximise it, leave it on **Tab 1 → Scan**.
- [ ] Tab 1 shows the Scan screen, not a Connect panel.
- [ ] Network works; phone hotspot ready as a backup.
- [ ] Practise Alt+Tab (Cmd+Tab) between the slides and the app once.

---

## 6. Tab 1 run sheet — NEO Hazard Monitor (Laurence, 1:05)

| Step | Action | What the audience sees |
|---|---|---|
| 1 | **Scan** sub-tab, keep the default dates (today → today + 7 days), click **Scan** | ~40 asteroids ranked by KHI, colour-coded CRITICAL → NORMAL, counts in the status bar |
| 2 | Click the **first row** | Details panel: size, speed, miss distance, KHI, threat level |
| 3 | Click **Add to Watchlist** | Status bar: `Added (name) to the watchlist.` |
| 4 | Open the **Watchlist** sub-tab | The new asteroid plus the two seeded entries, loaded from `~/.astroplan/watchlist.json` |

**Seeded watchlist** (real NASA NeoWs measurements, saved 2026-12-06 with `JsonWatchlistDataAccessObject`):

| Asteroid | Approach | Threat level | Why it was chosen |
|---|---|---|---|
| (2017 YA7) | 2026-12-11 | WARNING | mid-ranked, never the top row |
| (2019 AN5) | 2026-12-14 | WATCH | NASA-flagged hazardous: shows that a PHA is never shown as NORMAL |

For the window 2026-12-07 → 2026-12-14 the top row is **(2008 JY30)**, CRITICAL, KHI 1.72; it is deliberately *not* seeded.

**If something goes wrong**
- *"Already in the watchlist."*: that asteroid was added during a rehearsal. Say "duplicates are rejected" and open the Watchlist tab; afterwards re-run the setup script.
- *Connect panel instead of the Scan screen*: the NASA key was not found. Paste it and click **Connect**.
- *Network / API failure*: switch back to the slides and explain using the screenshot on slide 5.

---

## 7. Adding demo data for the other tabs

Any `*.json` placed in `demo/seed/astroplan/` or `demo/seed/satellite-tracker/` is installed by the same script. To capture your own state:

1. Run AstroPlan on your computer and create the data you want to show (e.g. the 200 mm Dobsonian profile, a journal entry).
2. Close AstroPlan, then copy the file from your home folder into the matching seed folder:

| Tab | File in your home folder | Copy to |
|---|---|---|
| 2 Mars Research Journal | `~/.astroplan/research-journal.json` | `demo/seed/astroplan/` |
| 3 Session Planner | `~/.astroplan/equipment.json`, `~/.astroplan/sessions.json` | `demo/seed/astroplan/` |
| 4 Satellite Tracker | `~/.satellite-tracker/reminders.json` | `demo/seed/satellite-tracker/` |

3. Commit it on a `feat/` branch and open a PR, as usual.
