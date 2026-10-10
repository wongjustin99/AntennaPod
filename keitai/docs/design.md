# Keitai design language (working doc)

The current `:keitai` UI is an **interaction skeleton** being migrated to Keitai Dev Kit. The home screen now uses the shared Silver Blue theme and evenly divided menu rows; the remaining screens still use plain `ListView`s.
This doc is where the **hand-designed** keitai visual style gets defined. You
drive the visual design; the sections below are the shared framework, the hard
constraints (so designs stay buildable), keitai conventions to draw from, and a
per-screen baseline + space for your mockups.

> Status: **scaffold.** "TO DESIGN" marks decisions that are yours to make.

---

## 1. Hard constraints (design within these)
- **Screen:** Kyocera KYF42 is **480×854 px at 240dpi, about 320dp wide**. Small.
  Row capacity changes with the selected text preset; never show partial rows.
- **Input:** D-pad (up/down = move, OK/center = select, left/right currently
  ±30s on now-playing) + **numeric keypad** + the phone's soft keys. **No touch**
  (the on-screen pointer is off; toggled by long-press F3).
- **One vertical list per screen.** OK selects the focused row, Back goes up a
  level. Actions are list rows, not buttons/menus/drawers.
- **Buildable with Android views:** custom row layouts, custom `selector`
  drawables for focus, a bundled font (`res/font`), a fixed header/footer. Keep
  designs to what these can express.

## 2. Keitai conventions to draw from (inspiration, not mandate)
Classic Japanese feature-phone / garake UI patterns worth stealing:
- **Title bar** at top (screen name) + the system status row (signal/battery).
- **Soft-key label bar** pinned at the **bottom** showing what the left / center
  / right keys do right now (e.g. `Back | Select | Menu`).
- **Number-prefixed menu items** (`1 Now playing`, `2 Add podcast`, …) so the
  numeric keypad jumps straight to a row. Ties styling to the keypad.
- **Dense, high-contrast rows** with a **bold selection bar** (inverted or
  accent-filled) — unmistakable which row is focused on a small screen.
- **Large, legible type**; **tabular/monospace numerals** for times
  (`1:23 / 45:06`).
- Minimal chrome, information-dense but calm.

## 3. Visual system — TO DESIGN
- **Palette:** ___ (high contrast for a small/sunlit screen; consider a dark
  scheme; define focus/selection color)
- **Typography:** ___ (font family — pixel/mono/clean sans; sizes; weights;
  tabular numerals for time)
- **Focus/selection style:** ___ (inverted bar? accent fill? left edge marker?)
- **Row anatomy:** ___ (number prefix · title · optional secondary line · status
  glyphs e.g. ▸ played / ⬇ downloaded / ‖ in-progress)
- **Header & footer:** ___ (title bar contents; soft-key label bar contents per
  screen)
- **Icons/glyphs:** ___ (use unicode glyphs, a bundled icon font, or none)

## 4. Screens — current baseline → your redesign
Each screen shows roughly what's on it today. Replace the "Redesign" block with
your mockup (ASCII is fine; or link a sketch).

### 4.1 Home (`MainActivity`)
Current (migrated to Keitai Dev Kit):
```
N subscriptions
  ▶ Now playing
  ＋ Add podcast
  ⚙ Settings
  Accidental Tech Podcast
  Planet Money
```
Redesign: _TO DESIGN_ (e.g. number-prefixed rows, header "Keitai Cast", soft-key
footer, status glyphs per subscription like unplayed count)

### 4.2 Add podcast (`AddPodcastActivity`)
Current: a text field ("Podcast name or RSS URL") + rows
`🔍 Search by name`, `🔗 Subscribe to RSS URL`, then `• <result>` rows.
Redesign: _TO DESIGN_

### 4.3 Episode list (`EpisodeListActivity`)
Current: header = feed title; row 0 = `↻ Get new episodes`; then episode titles.
Redesign: _TO DESIGN_ (e.g. date · duration · played/in-progress glyph per row)

### 4.4 Now playing (`NowPlayingActivity`)
Current: status text = `<title>\n m:ss / m:ss · Playing/Paused`; control rows
`⏯ Play / Pause`, `⏪ Back 30s`, `⏩ Forward 30s`, `⏾ Sleep timer · auto on/off`.
Redesign: _TO DESIGN_ (this screen most wants a real layout — cover/title block,
progress bar, big tabular time, controls)

### 4.5 Settings (`SettingsActivity`)
Current rows: `Sleep timer`, `Playback speed: 1.0×`, `Skip silence: On/Off`.
Redesign: _TO DESIGN_

### 4.6 Sleep timer (`SleepTimerActivity`)
Current rows: `Start 15/30/45/60 min`, `Stop timer`,
`Auto-start on playback: On (30 min)/Off`.
Redesign: _TO DESIGN_

## 5. Number-key shortcut scheme — TO DESIGN
The keypad's superpower. Decide a global mapping, e.g. `1`=Home, `2`=Now
playing, `5`=play/pause, `*`/`#`=prev/next. Document it here once chosen; it
informs the number-prefix styling in rows.

## 6. Implementation notes (design → code)
When a screen is designed, building it means:
- Replace `simple_list_item_1` with a **custom row layout** (`res/layout/row_*.xml`)
  and a small adapter that binds title/secondary/glyphs.
- A **focus highlight** = a `selector` drawable on the row root keyed on
  `state_focused`/`state_selected` (we already proved native focus works).
- A **bundled font** via `res/font/` + a base theme/style.
- **Header/footer** = fixed views around the `ListView` in each activity layout
  (we currently reuse `activity_main.xml`; per-screen layouts can be split out).
- Keep rows `focusable` and the screen a single vertical list so D-pad nav and
  the non-touch behavior keep working.
