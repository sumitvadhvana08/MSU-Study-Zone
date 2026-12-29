# MSU Study Zone — Design Plan

Clean **green & cream** university library theme with **light and dark modes**, using `Source Serif 4` for headings and `IBM Plex Sans` for UI and body text.

## Theme Tokens (`frontend/src/index.css`)
- **Light mode (default):** Cream background `#f8f6f0`, surface `#ffffff`, alternating `#f1eee5`, forest green `#1f5c3a`, warm borders `#dfdbd0`, ink `#1a241f`.
- **Dark mode (`[data-theme="dark"]`):** Deep forest background `#111915`, surface `#18231d`, alternating `#141e19`, primary green `#2d7a4f`, cream text `#f3efe4`, sage links `#86d4a6`.
- Controlled by `ThemeContext.jsx`, persisted in `localStorage` (`msu_theme`), initialized before paint in `frontend/index.html`.

## Landing Page Section Order (Varied Layouts)
1. **Hero:** Full-width banner with `/images/msu-campus.jpg`, dark navy scrim, title, concise description, and `Register` / `Sign In` buttons.
2. **What you'll find:** Split editorial layout with a thin-ruled 4-row list (`Faculty Material`, `Senior Notes`, `Previous Year Papers`, `Timetable`).
3. **How it works:** 3-column numbered step strip (`01`, `02`, `03`) with top hairline rules.
4. **Library preview:** Centered wide screenshot frame loading `/images/library-preview.jpg` (entire section hidden automatically if the file is missing).
5. **Branches:** Compact hairline-ruled multi-column directory loaded live from `GET /api/public/branches` (no large image cards or initials).
6. **FAQ:** Single-column native `<details>`/`<summary>` accordion with verified facts from the codebase only.
7. **Footer:** Brand, faculty name, and navigation links (no unverified pricing or contact email).
