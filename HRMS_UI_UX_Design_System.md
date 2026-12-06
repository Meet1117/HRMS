# HRMS – UI/UX Design System

**Project:** HRMS (Human Resource Management System)
**Frontend:** HTML5 · CSS3 · Vanilla JavaScript (ES Modules)
**Design Goal:** *Minimal, consistent, light-weight and delightful – a tool employees actually enjoy opening every day.*
**Status:** Mandatory for every screen. All modules must look and behave like **one product**.

---

## Table of Contents

1. [Design Principles](#1-design-principles)
2. [UI Library Stack](#2-ui-library-stack)
3. [Color System](#3-color-system)
4. [Typography](#4-typography)
5. [Spacing & Sizing System](#5-spacing--sizing-system)
6. [Radius, Borders, Shadows & Layers](#6-radius-borders-shadows--layers)
7. [Iconography](#7-iconography)
8. [App Shell – Sidebar, Header & Content](#8-app-shell--sidebar-header--content)
9. [Page Structure Pattern](#9-page-structure-pattern)
10. [Core Components](#10-core-components)
11. [Data Tables](#11-data-tables)
12. [Forms](#12-forms)
13. [Toast Notifications](#13-toast-notifications)
14. [Bell Notifications](#14-bell-notifications)
15. [Modals, Drawers & Confirm Dialogs](#15-modals-drawers--confirm-dialogs)
16. [Motion & Micro-interactions](#16-motion--micro-interactions)
17. [Feedback States (Loading, Empty, Error)](#17-feedback-states-loading-empty-error)
18. [Module Screen Blueprints](#18-module-screen-blueprints)
19. [Responsive Design](#19-responsive-design)
20. [Dark Mode](#20-dark-mode)
21. [Accessibility](#21-accessibility)
22. [Content & Microcopy](#22-content--microcopy)
23. [CSS Architecture & Design Tokens (Code)](#23-css-architecture--design-tokens-code)
24. [Component Code Snippets](#24-component-code-snippets)
25. [Do's & Don'ts](#25-dos--donts)
26. [Design Review Checklist](#26-design-review-checklist)

---

## 1. Design Principles

| # | Principle | What it means in practice |
|---|---|---|
| 1 | **Clarity over decoration** | White space, one primary action per screen, no visual noise |
| 2 | **Consistency everywhere** | Same shell, same table, same form, same toast in every module. Learn once, use everywhere |
| 3 | **Fast to do common tasks** | Clock-in, apply leave, approve – in **≤ 3 clicks** from anywhere |
| 4 | **Feel alive, not flashy** | Subtle motion (150–300 ms) that confirms actions. Never slows the user down |
| 5 | **Light-weight** | Small libraries, no heavy framework, page interactive in < 2 s |
| 6 | **Human & friendly** | Greet by name, celebrate birthdays and approvals, clear simple language |
| 7 | **Mobile-ready** | Every screen usable at 360 px width – managers approve from phones |
| 8 | **Accessible** | Good contrast, keyboard navigation, reduced-motion support |

> **The 5-second rule:** On opening any page, a user must understand *where they are* and *what they can do* within 5 seconds.

---

## 2. UI Library Stack

All are light-weight, free (MIT/open-source), framework-free and work with plain HTML/JS.

| Purpose | Library | Approx. size (gzip) | Why |
|---|---|---|---|
| Base UI (grid, utilities, modal, dropdown, offcanvas, tooltip) | **Bootstrap 5.3** (CSS + bundle JS) | ~30 KB CSS + ~23 KB JS | Mature, accessible components; customized fully via our theme tokens |
| Icons | **Tabler Icons** (webfont or SVG sprite) | Only icons used (SVG sprite) | 5000+ clean outline icons, consistent stroke, perfect for minimal UI |
| Font | **Inter** (Google Fonts / self-hosted) | ~25 KB per weight | Designed for screens, excellent numbers (tabular figures) |
| Data tables | **Tabulator** | ~90 KB | Remote pagination, sorting, filters, frozen columns, Excel export, responsive collapse |
| Charts | **Chart.js 4** | ~65 KB | Light, smooth built-in animations |
| Date picker | **Flatpickr** | ~15 KB | Clean, range selection (leave dates) |
| Select / multi-select | **Tom Select** | ~16 KB | Searchable dropdowns (employee picker) |
| Calendar | **FullCalendar** (core + daygrid) | ~70 KB | Attendance, leave & holiday calendars |
| Org chart | **d3-org-chart** (+ d3) | ~90 KB | Interactive, zoomable org chart (only on org chart page) |
| List animations | **AutoAnimate** (@formkit/auto-animate) | ~2 KB | Smooth add/remove/reorder of list items with one line of code |
| Top loading bar | **NProgress** | ~2 KB | Thin progress bar on page/API loads |
| Celebration | **canvas-confetti** | ~6 KB | Birthdays, work anniversaries, first clock-in, appraisal completed |
| Toasts, confirm dialogs, skeletons, empty states | **Own components** (`ui.js`) | ~4 KB | Fully consistent with our design |

**Loading rules:**
- Global (every page): Bootstrap CSS/JS, Inter, Tabler icon sprite, `app.css`, core JS.
- **Page-specific** libraries (FullCalendar, d3, Chart.js, Tabulator) load **only** on pages that need them.
- Pin exact versions; store in `static/lib/<name>-<version>/`.

> **How we "theme" Bootstrap without a build tool:** Bootstrap 5.3 exposes CSS variables. Our `theme.css` overrides global variables (`--bs-body-font-family`, `--bs-border-radius`…) and each component's variables (e.g., `.btn-primary { --bs-btn-bg: var(--color-primary-600); }`). No Sass compilation needed.

---

## 3. Color System

### 3.1 Brand – Primary (Indigo)
A calm, trustworthy, modern color for an HR product.

| Token | Hex | Use |
|---|---|---|
| `--color-primary-50` | `#EEF2FF` | Selected row, active menu background |
| `--color-primary-100` | `#E0E7FF` | Hover background, chips |
| `--color-primary-200` | `#C7D2FE` | Focus ring, borders of selected items |
| `--color-primary-300` | `#A5B4FC` | Disabled primary |
| `--color-primary-400` | `#818CF8` | Charts, illustrations |
| `--color-primary-500` | `#6366F1` | Icons, links on dark |
| **`--color-primary-600`** | **`#4F46E5`** | **Main brand: primary buttons, active states, links** |
| `--color-primary-700` | `#4338CA` | Primary button hover |
| `--color-primary-800` | `#3730A3` | Primary button pressed |
| `--color-primary-900` | `#312E81` | Headings on light brand backgrounds |

### 3.2 Neutrals (Slate) – used for 90% of the UI

| Token | Hex | Use |
|---|---|---|
| `--color-gray-0` | `#FFFFFF` | Cards, header, sidebar, inputs |
| `--color-gray-50` | `#F8FAFC` | **App background** |
| `--color-gray-100` | `#F1F5F9` | Table header, hover rows, subtle fills |
| `--color-gray-200` | `#E2E8F0` | **Borders, dividers** |
| `--color-gray-300` | `#CBD5E1` | Input borders (hover), disabled borders |
| `--color-gray-400` | `#94A3B8` | Placeholder text, disabled icons |
| `--color-gray-500` | `#64748B` | **Secondary text**, helper text, icons |
| `--color-gray-600` | `#475569` | Labels |
| `--color-gray-700` | `#334155` | Body text (long content) |
| `--color-gray-800` | `#1E293B` | Sidebar (dark variant), tooltips |
| `--color-gray-900` | `#0F172A` | **Headings, primary text** |

### 3.3 Semantic Colors

| Meaning | Text / Icon | Background (soft) | Border | Use |
|---|---|---|---|---|
| **Success** | `#16A34A` | `#DCFCE7` | `#86EFAC` | Approved, Present, saved |
| **Warning** | `#D97706` | `#FEF3C7` | `#FCD34D` | Pending, Late, expiring soon |
| **Danger** | `#DC2626` | `#FEE2E2` | `#FCA5A5` | Rejected, Absent, delete, errors |
| **Info** | `#0284C7` | `#E0F2FE` | `#7DD3FC` | Information, On Leave, tips |

### 3.4 HR Status Colors (used **everywhere** – badges, calendars, charts)

| Status | Color | Badge preview |
|---|---|---|
| Present | Green `#16A34A` | `🟢 Present` |
| Absent | Red `#DC2626` | `🔴 Absent` |
| On Leave | Blue `#0284C7` | `🔵 On Leave` |
| Half Day | Amber `#D97706` | `🟠 Half Day` |
| Late | Orange `#EA580C` | `🟠 Late` |
| Holiday | Violet `#7C3AED` | `🟣 Holiday` |
| Weekly Off | Gray `#64748B` | `⚪ Week Off` |
| Work From Home | Teal `#0D9488` | `🟢 WFH` |
| Pending | Amber `#D97706` | `🟡 Pending` |
| Approved | Green `#16A34A` | `🟢 Approved` |
| Rejected | Red `#DC2626` | `🔴 Rejected` |
| Cancelled / Draft | Gray `#64748B` | `⚪ Cancelled` |

### 3.5 Chart Palette (in this order)
`#4F46E5` Indigo · `#14B8A6` Teal · `#F59E0B` Amber · `#F43F5E` Rose · `#0EA5E9` Sky · `#8B5CF6` Violet · `#84CC16` Lime · `#64748B` Slate

### 3.6 Color Usage Rules
- **60-30-10 rule:** 60% neutral backgrounds, 30% white cards/surfaces, 10% brand + status colors.
- Primary color only for the **main action** and **active state** – never decorate with it.
- Never use color alone to show meaning – always pair with **text or icon** (color-blind users).
- Text contrast ≥ **4.5:1** (body) and ≥ **3:1** (large text/icons).

---

## 4. Typography

### 4.1 Font Family
```css
--font-sans: 'Inter', system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif;
--font-mono: 'JetBrains Mono', ui-monospace, 'Cascadia Code', monospace; /* IDs, codes */
```
- Weights used: **400** (regular), **500** (medium), **600** (semibold), **700** (bold – rarely).
- Enable tabular numbers for tables, amounts, times: `font-variant-numeric: tabular-nums;`

### 4.2 Type Scale (base 14 px – ideal for data-heavy software)

| Token | Size / Line height | Weight | Use |
|---|---|---|---|
| `--text-display` | 30 px / 38 px | 700 | Dashboard greeting, login headline |
| `--text-h1` | 24 px / 32 px | 600 | Page title |
| `--text-h2` | 20 px / 28 px | 600 | Section / card group title |
| `--text-h3` | 16 px / 24 px | 600 | Card title, modal title |
| `--text-lg` | 16 px / 24 px | 400 | Important body text, stat descriptions |
| **`--text-base`** | **14 px / 20 px** | **400** | **Default body, inputs, table cells, buttons** |
| `--text-sm` | 13 px / 18 px | 400/500 | Labels, helper text, badges, menu items |
| `--text-xs` | 12 px / 16 px | 500 | Captions, timestamps, table headers (uppercase) |
| `--text-stat` | 28 px / 36 px | 600 | Numbers on stat cards |

### 4.3 Typography Rules
- Max **2 font weights per component**.
- Table headers: 12 px, 600, uppercase, letter-spacing `0.04em`, gray-500.
- Body line length max ~ 75 characters (policies, announcements).
- Never use font size below **12 px**.
- Headings: gray-900. Body: gray-700. Secondary: gray-500.
- No ALL CAPS sentences, no underlines except links on hover.

---

## 5. Spacing & Sizing System

### 5.1 Spacing Scale – **4 px grid** (all margins, paddings, gaps use only these)

| Token | Value | Typical use |
|---|---|---|
| `--space-0` | 0 | Reset |
| `--space-1` | 4 px | Icon-to-text gap (tight), badge padding Y |
| `--space-2` | 8 px | Gap between icon and label, small gaps |
| `--space-3` | 12 px | Input padding X, gap between form fields (inline) |
| `--space-4` | 16 px | **Default** card padding (mobile), gap between elements |
| `--space-5` | 20 px | Form field vertical gap |
| `--space-6` | 24 px | **Card padding (desktop)**, gap between cards, page padding |
| `--space-8` | 32 px | Gap between page sections |
| `--space-10` | 40 px | Large section separation |
| `--space-12` | 48 px | Empty-state padding |
| `--space-16` | 64 px | Login page spacing |

> ❌ Never use random values like `13px`, `17px`, `22px`. If it isn't in the scale, it doesn't exist.

### 5.2 Layout Dimensions

| Element | Size |
|---|---|
| Header height | **64 px** |
| Sidebar width (expanded) | **260 px** |
| Sidebar width (collapsed) | **72 px** |
| Page padding | 24 px (desktop) · 16 px (mobile) |
| Content max width | 1440 px (centered on very large screens) |
| Card padding | 24 px (desktop) · 16 px (mobile) |
| Grid gap between cards | 24 px (desktop) · 16 px (mobile) |
| Drawer width | 480 px (form) · 640 px (details) · 100% on mobile |
| Modal width | sm 400 px · md 560 px · lg 800 px · xl 1140 px |

### 5.3 Control Sizes

| Control | Small | **Default** | Large |
|---|---|---|---|
| Button height | 32 px | **40 px** | 48 px |
| Button padding X | 12 px | **16 px** | 20 px |
| Input / Select height | 32 px | **40 px** | 48 px |
| Icon button | 32 × 32 | **40 × 40** | 48 × 48 |
| Table row height | 44 px (compact) | **52 px** | 60 px (with avatar + 2 lines) |
| Checkbox / Radio | – | **16 px** | 20 px |
| Toggle switch | – | **36 × 20 px** | – |
| Minimum touch target (mobile) | – | **44 × 44 px** | – |

### 5.4 Icon & Avatar Sizes

| Token | Size | Use |
|---|---|---|
| `--icon-xs` | 14 px | Inside badges |
| `--icon-sm` | 16 px | Buttons, inputs, table actions |
| `--icon-md` | 20 px | **Sidebar menu, header icons** |
| `--icon-lg` | 24 px | Stat cards, section icons |
| `--icon-xl` | 48 px | Empty states |
| `--avatar-xs` | 24 px | Inline mentions, stacked avatars |
| `--avatar-sm` | 32 px | Tables, notification items, header |
| `--avatar-md` | 40 px | Lists, approval cards |
| `--avatar-lg` | 64 px | Directory cards |
| `--avatar-xl` | 96 px | Profile page header |

Avatar fallback = **initials** on a soft background color generated from the name (consistent per person).

---

## 6. Radius, Borders, Shadows & Layers

### 6.1 Border Radius

| Token | Value | Use |
|---|---|---|
| `--radius-sm` | 6 px | Badges, checkboxes, small buttons, tooltips |
| `--radius-md` | 8 px | **Buttons, inputs, dropdown items** |
| `--radius-lg` | 12 px | **Cards, modals, dropdown panels, toasts** |
| `--radius-xl` | 16 px | Drawers, large feature cards, login card |
| `--radius-full` | 9999 px | Avatars, pills, toggles, notification count |

### 6.2 Borders
- Default: `1px solid var(--color-gray-200)`
- Input: `1px solid var(--color-gray-300)` → hover `gray-400` → focus `primary-600` + focus ring
- Focus ring: `0 0 0 3px rgba(79, 70, 229, 0.20)`

### 6.3 Shadows (soft and minimal)

| Token | Value | Use |
|---|---|---|
| `--shadow-xs` | `0 1px 2px rgba(15,23,42,.05)` | Cards (resting), inputs |
| `--shadow-sm` | `0 1px 3px rgba(15,23,42,.08), 0 1px 2px rgba(15,23,42,.04)` | Header, buttons (hover) |
| `--shadow-md` | `0 4px 12px rgba(15,23,42,.08)` | Card hover lift, dropdowns |
| `--shadow-lg` | `0 12px 24px rgba(15,23,42,.10)` | Popovers, notification panel, toasts |
| `--shadow-xl` | `0 24px 48px rgba(15,23,42,.16)` | Modals, drawers |

### 6.4 Z-Index Scale

| Token | Value | Layer |
|---|---|---|
| `--z-base` | 1 | Content |
| `--z-sticky` | 100 | Sticky table headers, page action bars |
| `--z-sidebar` | 200 | Sidebar |
| `--z-header` | 300 | Header |
| `--z-dropdown` | 1000 | Dropdowns, bell panel |
| `--z-drawer` | 1040 | Drawers / offcanvas |
| `--z-modal` | 1055 | Modals |
| `--z-toast` | 1090 | Toasts |
| `--z-tooltip` | 1100 | Tooltips |

---

## 7. Iconography

- Library: **Tabler Icons – Outline style only** (never mix filled and outline, except active nav icon may use filled variant).
- Stroke width: **1.75** · Color: inherit (`currentColor`).
- Sizes: see §5.4. Icon + text gap: **8 px**.
- Icon-only buttons **must** have a tooltip and `aria-label`.

### 7.1 Module Icon Map (use these everywhere – sidebar, page titles, notifications, search)

| Module | Tabler Icon | Module | Tabler Icon |
|---|---|---|---|
| Dashboard | `ti-layout-dashboard` | Payroll | `ti-cash` |
| Employees | `ti-users` | Payslips | `ti-file-invoice` |
| My Profile | `ti-user-circle` | Performance | `ti-target-arrow` |
| Directory | `ti-address-book` | KPI | `ti-chart-arrows-vertical` |
| Org Chart | `ti-hierarchy-2` | Assets | `ti-device-laptop` |
| Attendance | `ti-fingerprint` | Expenses / Petty Cash | `ti-receipt` |
| Shifts / Roster | `ti-clock-hour-4` | Onboarding | `ti-user-plus` |
| Leave | `ti-beach` | Exit | `ti-door-exit` |
| Holidays | `ti-calendar-event` | Policies | `ti-file-certificate` |
| Approvals | `ti-checkbox` | Announcements | `ti-speakerphone` |
| Reports | `ti-chart-bar` | Chat | `ti-message-circle` |
| Help Desk | `ti-lifebuoy` | HR Bot | `ti-robot` |
| Settings | `ti-settings` | Notifications | `ti-bell` |

### 7.2 Common Action Icons
Add `ti-plus` · Edit `ti-pencil` · Delete `ti-trash` · View `ti-eye` · Download `ti-download` · Upload `ti-upload` · Export Excel `ti-file-spreadsheet` · Filter `ti-filter` · Search `ti-search` · More `ti-dots-vertical` · Approve `ti-check` · Reject `ti-x` · Back `ti-arrow-left` · Calendar `ti-calendar` · Refresh `ti-refresh` · Logout `ti-logout`

---

## 8. App Shell – Sidebar, Header & Content

**The shell is identical for every user and every module.** It is rendered once by `layout.js`. Each page only fills `<main id="page-content">`. Menu items are shown/hidden based on the user's permissions.

### 8.1 Desktop Layout (≥ 1200 px)

```
┌───────────────────────┬──────────────────────────────────────────────────────────────────────────┐
│  ◆ HRMS        [«]    │  ☰  🔍 Search employees, pages…   Ctrl K      [⏱ Clock In]  🔔³  (RS) ▾  │ ← Header 64px
│                       ├──────────────────────────────────────────────────────────────────────────┤
│  ▣ Dashboard          │                                                                          │
│                       │   Home / Leave / Apply Leave                                  ← Breadcrumb│
│  MY SPACE             │   Apply Leave                                  [Cancel] [Submit Request] │
│  ◯ My Profile         │   Plan your time off. Your manager will be notified.                     │
│  ⊙ Attendance         │                                                                          │
│  ☀ Leave           ●  │   ┌──────────────────────────────────┐  ┌──────────────────────────┐    │
│  ▤ Payslips           │   │                                  │  │  Leave Balance           │    │
│  ☑ Approvals     [5]  │   │          PAGE CONTENT            │  │  CL  ████████░░  8 / 12  │    │
│                       │   │       (changes per module)       │  │  SL  ██████░░░░  6 / 10  │    │
│  ORGANIZATION         │   │                                  │  │  EL  ███░░░░░░░  5 / 15  │    │
│  ◎ Directory          │   │                                  │  └──────────────────────────┘    │
│  ⌥ Org Chart          │   └──────────────────────────────────┘                                  │
│  ▦ Holidays           │                                                                          │
│  ▧ Policies           │                                                                          │
│  📢 Announcements     │                                                                          │
│                       │                                                                          │
│  HR MANAGEMENT        │                                                                          │
│  ◉ Employees          │                                                                          │
│  ▥ Reports            │                                                                          │
│  ⚙ Settings           │                                                                          │
│                       │                                                                          │
│ ───────────────────── │                                                                          │
│  ? Help Desk          │                                                                          │
│  ┌─────────────────┐  │                                                                          │
│  │(RS) Rahul S.    │  │                                                                          │
│  │ Sr. Developer ⋮ │  │                                                                          │
│  └─────────────────┘  │                                                                          │
└───────────────────────┴──────────────────────────────────────────────────────────────────────────┘
   Sidebar 260px                         Content area (bg gray-50, padding 24px)
```

### 8.2 Sidebar Specification

| Element | Spec |
|---|---|
| Background | White, right border `gray-200` |
| Logo area | 64 px high (aligned with header), logo + product name, collapse button `«` |
| Group labels | `MY SPACE`, `ORGANIZATION`, `HR MANAGEMENT`, `ADMIN` – 11–12 px, uppercase, gray-400, letter-spacing .06em, margin-top 24 px |
| Menu item | Height **40 px**, padding 0 12 px, radius 8 px, icon 20 px + label 14 px/500, gap 12 px, margin 2 px 12 px |
| Default | Icon gray-500, text gray-600 |
| Hover | Background gray-100, text gray-900 (150 ms) |
| **Active** | Background **primary-50**, text & icon **primary-600**, 3 px left indicator bar (animated slide), font-weight 600 |
| Counters | Small pill on the right (e.g., Approvals `5`) – primary-600 bg, white text |
| Sub-menus | Expand with smooth height animation (200 ms), chevron rotates 90° |
| Bottom | Help Desk link + user mini-card (avatar, name, designation, `⋮` menu) |
| Collapsed (72 px) | Icons only, labels shown as **tooltip** on hover, group labels become a thin divider |
| State | Collapsed/expanded remembered in `localStorage` (UI preference only) |

**Role-based menu groups:**

| Group | Employee | Manager | HR | Management |
|---|---|---|---|---|
| Dashboard | ✅ | ✅ | ✅ | ✅ |
| My Space (Profile, Attendance, Leave, Payslips) | ✅ | ✅ | ✅ | ✅ |
| Approvals | – | ✅ | ✅ | ✅ |
| My Team | – | ✅ | – | ✅ |
| Organization (Directory, Org Chart, Holidays, Policies, Announcements) | ✅ | ✅ | ✅ | ✅ |
| HR Management (Employees, Attendance Admin, Leave Admin, Payroll, Reports) | – | – | ✅ | Reports ✅ |
| Admin (Settings, Roles, Masters) | – | – | Partial | Super Admin |

### 8.3 Header Specification (64 px, white, bottom border gray-200, sticky)

| Position | Element | Behavior |
|---|---|---|
| Left | `☰` Toggle | Collapses sidebar (desktop) / opens sidebar drawer (mobile) |
| Left | **Global search** (width 360 px) | Placeholder "Search employees, pages…", shortcut **Ctrl/⌘ + K** opens **Command Palette** |
| Right | **Clock In / Clock Out** button | Always visible. Shows live timer after clock-in: `⏱ 04:32:10 · Clock Out` |
| Right | **Quick Add** `+` (role-based) | Apply Leave, Regularize Attendance, Raise Ticket, Add Employee (HR) |
| Right | **Bell** 🔔 with unread count | Opens notification panel (§14) |
| Right | **Avatar + name** ▾ | Menu: My Profile, Preferences (theme), Change Password, Help, Logout |

### 8.4 Command Palette (Ctrl + K) – power feature employees love

```
┌──────────────────────────────────────────────────────────────┐
│ 🔍  apply le|                                          esc   │
├──────────────────────────────────────────────────────────────┤
│ ACTIONS                                                      │
│ ▸ ☀  Apply Leave                                        ↵    │
│   ⊙  Regularize Attendance                                   │
│ PAGES                                                        │
│   ☀  Leave Balance                                           │
│ PEOPLE                                                       │
│   (PL) Priya Lal · QA Engineer · Testing                     │
├──────────────────────────────────────────────────────────────┤
│  ↑↓ navigate   ↵ open   esc close                            │
└──────────────────────────────────────────────────────────────┘
```
- Opens with scale + fade (160 ms), results update as you type (debounce 200 ms).
- Searches: actions, pages (filtered by permission), and people (directory).

### 8.5 Shell HTML Skeleton
```html
<body class="app">
  <aside class="app-sidebar" id="app-sidebar"><!-- rendered by layout.js --></aside>
  <div class="app-main">
    <header class="app-header" id="app-header"><!-- rendered by layout.js --></header>
    <main class="app-content" id="page-content">
      <!-- ONLY this part changes per page -->
    </main>
  </div>
  <div class="app-toast-stack" id="toast-stack" aria-live="polite"></div>
</body>
```

---

## 9. Page Structure Pattern

Every page follows the same top-to-bottom structure:

```
┌──────────────────────────────────────────────────────────────────────────┐
│ Home / Employees                                       ← Breadcrumb (13px)│
│                                                                          │
│ Employees  (213)                         [⇩ Export] [+ Add Employee]     │ ← Page header
│ Manage employee records, documents and job details.     ← Subtitle      │
├──────────────────────────────────────────────────────────────────────────┤
│ [ All 213 ] [ Active 198 ] [ Probation 9 ] [ Notice 4 ] [ Exited 2 ]     │ ← Optional tabs
├──────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│                   Main content (cards / table / form)                    │
│                                                                          │
└──────────────────────────────────────────────────────────────────────────┘
```

| Part | Rule |
|---|---|
| Breadcrumb | Always present except Dashboard. gray-500, last item gray-900 |
| Title | `--text-h1`, with optional count badge |
| Subtitle | One line, gray-500, explains the page |
| Actions | Right aligned. **Max 1 primary button** + up to 2 secondary. Extra actions go into `⋯` menu |
| Spacing | Breadcrumb → title 8 px · title → subtitle 4 px · header → content 24 px |

---

## 10. Core Components

### 10.1 Buttons

```
 ┌────────────────┐  ┌────────────────┐  ┌────────────────┐  ┌──────────┐  ┌────────────────┐
 │ + Add Employee │  │    Cancel      │  │  View details  │  │  Delete  │  │  ◌ Saving…     │
 └────────────────┘  └────────────────┘  └────────────────┘  └──────────┘  └────────────────┘
     Primary            Secondary            Ghost/Link        Danger        Loading state
  indigo-600 bg     white bg, gray-300    no bg, primary     red-600 bg     spinner + disabled
  white text        border, gray-700      text               white text
```

| Variant | Use |
|---|---|
| **Primary** | The main action of the page/modal (Save, Submit, Approve) – **only one per view** |
| **Secondary** | Cancel, Back, Export, Filters |
| **Ghost / Tertiary** | Low-emphasis actions, table row actions |
| **Danger** | Delete, Reject, Terminate (always with confirm dialog) |
| **Success (soft)** | Approve in approval lists (soft green bg) |
| **Icon button** | Toolbar actions, with tooltip |

**States:** Default → Hover (darker 1 step, `shadow-sm`) → Active/Pressed (`scale(0.97)`) → Focus (focus ring) → Disabled (opacity .5, no pointer) → **Loading** (spinner replaces icon, text "Saving…", width locked so it doesn't jump).

**Rules:** Text is a **verb** ("Submit Request", not "OK"). Icon on left for actions, right for navigation (`Next →`).

### 10.2 Inputs

```
 Full name *                                    ← label 13px/500 gray-700, * in red
 ┌──────────────────────────────────────────┐
 │ Rahul Sharma                             │   ← 40px height, radius 8, border gray-300
 └──────────────────────────────────────────┘
 As per Aadhaar card.                          ← helper text 12px gray-500

 Email *
 ┌──────────────────────────────────────────┐
 │ rahul@company                         ⚠  │   ← error: border red-600 + red focus ring
 └──────────────────────────────────────────┘
 ⚠ Enter a valid email address.                ← error text 12px red-600, slides down 150ms
```
- Label always **above** the field (never placeholder-only labels).
- Input with icon (search, calendar, ₹): icon 16 px gray-400, inside left, padding-left 36 px.
- Read-only fields: gray-50 background, no border change on hover.

### 10.3 Status Badges / Pills
```
 ( ● Approved )  ( ● Pending )  ( ● Rejected )  ( ● On Leave )  ( ● Holiday )
   green soft     amber soft      red soft        blue soft       violet soft
```
- Height 22 px, padding 2 × 8 px, radius full, 12 px / 500, soft background + strong text + 6 px dot.
- Generated only via one helper: `ui.badge(status)` → guarantees the same color for the same status everywhere.

### 10.4 Cards
```
┌──────────────────────────────────────────────┐
│ Leave Balance                     View all → │  ← header: h3 + optional action
├──────────────────────────────────────────────┤  ← optional divider
│                                              │
│  content (padding 24px)                      │
│                                              │
└──────────────────────────────────────────────┘
  white · radius 12 · border gray-200 · shadow-xs
```
- **Interactive cards** (clickable): on hover `translateY(-2px)` + `shadow-md` (200 ms).

### 10.5 Stat Cards (Dashboard KPIs)
```
┌────────────────────────────┐ ┌────────────────────────────┐ ┌────────────────────────────┐
│ [👥]                        │ │ [⊙]                        │ │ [☀]                        │
│ Total Employees            │ │ Present Today              │ │ On Leave Today             │
│ 213                        │ │ 187  ▲ 4%                  │ │ 12                         │
│ +6 joined this month       │ │ 88% attendance             │ │ 3 returning tomorrow       │
└────────────────────────────┘ └────────────────────────────┘ └────────────────────────────┘
 icon in 40px rounded square (primary-50 bg, primary-600 icon) · number counts up on load
```

### 10.6 Avatars
- Image with radius full; fallback initials (2 letters, 600 weight).
- **Avatar group** for teams: overlapping by 8 px, white 2 px ring, `+5` bubble at the end.
- Optional status dot (bottom-right, 10 px): green = clocked in, gray = not in, blue = on leave.

### 10.7 Tabs
```
  Overview     Job      Documents     Leave     Attendance
  ────────                                                    ← 2px indigo underline slides to active tab (250ms)
```
- Tab text 14 px/500, gray-500 → active gray-900. Content fades in (150 ms). Active tab stored in URL hash (`#documents`).

### 10.8 Progress Bars (leave balance, goals, onboarding)
```
 Casual Leave                         8 / 12 days
 ████████████████████░░░░░░░░░░
```
- 8 px height, radius full, gray-100 track; fills animate from 0 on load (600 ms ease-out).

### 10.9 Approval Timeline (used in leave, expense, regularization, exit)
```
 ●  Submitted by Rahul Sharma               12-Apr-2026, 10:15 AM
 │  "Family function in hometown"
 ●  Approved by Neha Verma (Manager)        12-Apr-2026, 02:40 PM
 │  "Enjoy!"
 ◌  Pending with HR                         ← pulsing amber dot
```

### 10.10 Other Components
| Component | Spec |
|---|---|
| **Tooltip** | gray-800 bg, white 12 px text, radius 6, delay 300 ms, fade 120 ms |
| **Dropdown menu** | White, radius 12, shadow-lg, items 36 px, appears with fade + 4 px slide-down (150 ms) |
| **Toggle switch** | 36×20, knob slides with spring easing (200 ms), on = primary-600 |
| **Chip / filter tag** | 28 px height, gray-100 bg, `×` to remove (shrink-out 150 ms) |
| **Stepper** (onboarding, multi-step forms) | Numbered circles, completed = green check that draws itself |
| **File upload** | Dashed border dropzone; drag-over → primary-50 bg + border primary; progress bar per file |
| **Pagination** | Inside tables (§11) |
| **Skeleton** | gray-100 blocks with shimmer (§17) |

---

## 11. Data Tables

**Library:** Tabulator (remote pagination/sorting/filtering from the API), wrapped by our `table.js` so **every table in the app looks and behaves the same**.

### 11.1 Standard Table Layout
```
┌────────────────────────────────────────────────────────────────────────────────────────────┐
│ 🔍 Search by name, code…      [Department ▾] [Status ▾] [⚲ More filters]   [▥ Columns] [⇩] │ ← Toolbar
│ Filters:  ( Department: Engineering × )  ( Status: Active × )   Clear all                  │ ← Active filter chips
├────────────────────────────────────────────────────────────────────────────────────────────┤
│ ☐ │ EMPLOYEE ▲               │ CODE    │ DEPARTMENT  │ JOINED       │ STATUS      │        │ ← Header 44px sticky
├───┼──────────────────────────┼─────────┼─────────────┼──────────────┼─────────────┼────────┤
│ ☐ │ (RS) Rahul Sharma        │ EMP0012 │ Engineering │ 15-Jan-2024  │ ● Active    │   ⋮    │ ← Row 52px
│   │      Sr. Developer       │         │             │              │             │        │
│ ☑ │ (PL) Priya Lal           │ EMP0045 │ QA          │ 02-Mar-2025  │ ● Probation │   ⋮    │ ← Selected row
│ ☐ │ (AK) Amit Kumar          │ EMP0101 │ Sales       │ 10-Jun-2023  │ ● Notice    │   ⋮    │
├────────────────────────────────────────────────────────────────────────────────────────────┤
│ 1 selected   [Export selected] [Send reminder]                          ← Bulk action bar  │
├────────────────────────────────────────────────────────────────────────────────────────────┤
│ Showing 1–20 of 213          Rows: [20 ▾]                 ‹  1  2  3  …  11  ›             │ ← Footer
└────────────────────────────────────────────────────────────────────────────────────────────┘
```

### 11.2 Table Specification

| Element | Spec |
|---|---|
| Container | Card (white, radius 12, border gray-200), table inside without its own border |
| Toolbar | Padding 16 px, search (debounce 300 ms) left, filters & tools right |
| Header row | 44 px, gray-50 bg, 12 px/600 uppercase gray-500, **sticky** while scrolling, sort arrow on hover |
| Body row | 52 px default, border-bottom gray-100, text 14 px gray-700 |
| Row hover | gray-50 bg (120 ms) – row actions appear more visible |
| Selected row | primary-50 bg + checkbox checked |
| First column | Avatar + name (600, gray-900) + subtitle (13 px, gray-500), clickable → detail page/drawer |
| Numbers / amounts | **Right aligned**, tabular numbers, `₹1,25,000.00` |
| Dates | `DD-MMM-YYYY` (e.g., `15-Jan-2024`) |
| Status | Always a **badge** (§10.3) |
| Row actions | `⋮` menu (View, Edit, Deactivate…) – destructive items red at the bottom; 1–2 frequent actions may be inline icon buttons |
| Bulk actions | When rows selected, a bar slides up from the bottom of the table (200 ms) |
| Pagination | Server-side; sizes 10 / **20** / 50 / 100 |
| Columns | Show/hide columns; preference saved per table in `localStorage` |
| Export | Excel (`.xlsx`) and CSV – exports **current filters**, done by backend for large data |
| Loading | Skeleton rows (5) with shimmer – never a blank table |
| Empty | Empty-state illustration + message + action (§17) |
| No results (filtered) | "No employees match your filters." + **Clear filters** button |
| Mobile (< 768 px) | Table turns into **stacked cards** (name, 2–3 key fields, status, actions) |

### 11.3 When to Use What

| Data | Component |
|---|---|
| Lists with > 10 items, need search/sort/filter (employees, attendance log, leave requests, assets) | **Data Table** |
| People browsing (directory) | **Card grid** with search |
| Items needing action (approvals) | **Action list / inbox cards** |
| Date-based data (attendance month, holidays, team leave) | **Calendar** |
| Small key-value data (profile info) | **Description list** (label : value, 2 columns) |

---

## 12. Forms

### 12.1 Layout
```
┌───────────────────────────────────────────────────────────────────────────┐
│ Personal Information                                                      │ ← Section title h3
│ Basic details used across HR records.                                     │ ← Section helper
│                                                                           │
│  First name *                        Last name *                          │
│  [                            ]      [                            ]       │ ← 2 columns desktop
│                                                                           │
│  Date of birth *                     Gender *                             │
│  [ 📅 DD-MMM-YYYY            ]      ( ) Male  ( ) Female  ( ) Other       │
│                                                                           │
│ ───────────────────────────────────────────────────────────────────────── │
│ Job Details                                                               │
│  ...                                                                      │
└───────────────────────────────────────────────────────────────────────────┘
┌───────────────────────────────────────────────────────────────────────────┐
│ ● Unsaved changes                                 [Cancel]  [Save Changes]│ ← Sticky action bar
└───────────────────────────────────────────────────────────────────────────┘
```

### 12.2 Form Rules
| Rule | Detail |
|---|---|
| Columns | 2 columns on desktop (≥ 992 px), 1 column on mobile. Long fields (address, reason) full width |
| Vertical gap | 20 px between fields, 32 px between sections |
| Grouping | Long forms split into **sections** or **tabs**; very long flows (onboarding) use a **stepper** |
| Required | Red `*` after label. Optional fields can say "(optional)" |
| Validation | On **blur** for each field + on submit; errors shown below field with icon; first error field gets focus and scrolls into view |
| Server errors | Field errors from API mapped to fields; general errors shown in an alert at top of form |
| Submit | Primary button bottom-right (sticky bar for long forms). Button shows loading, form disabled while saving |
| Unsaved changes | Sticky bar shows "Unsaved changes" dot; warn before leaving the page |
| Success | Toast + redirect or close drawer; never leave the user wondering |
| Smart defaults | Pre-fill known data (today's date, logged-in user's manager, default leave type) |
| Short forms (≤ 6 fields) | Open in **drawer or modal**, not a new page |

---

## 13. Toast Notifications

Short, temporary messages confirming an action. Built in `ui.js` → `toast.success()`, `toast.error()`, `toast.warning()`, `toast.info()`.

### 13.1 Visual
```
                                                ┌──────────────────────────────────────────┐
                                                │ ✅  Leave request submitted          ✕   │
                                                │     Neha Verma will review it soon.      │
                                                │     [View request]                       │
                                                │ ▔▔▔▔▔▔▔▔▔▔▔▔▔▔▔▔▔▔▔▔▔▔▔▔░░░░░░░░░░░░░ │ ← auto-dismiss progress
                                                └──────────────────────────────────────────┘
                                                ┌──────────────────────────────────────────┐
                                                │ ⛔  Couldn't save changes            ✕   │
                                                │     Attendance for March is locked.      │
                                                └──────────────────────────────────────────┘
```

### 13.2 Specification

| Property | Value |
|---|---|
| Position | **Top-right**, 24 px from edges (below header: top 80 px). Mobile: top-center, full width − 32 px |
| Width | 360 px |
| Style | White card, radius 12, shadow-lg, 4 px colored left accent, icon in semantic color |
| Content | Title (14 px/600) + optional description (13 px gray-500) + optional action link |
| Types | Success ✅ (green) · Error ⛔ (red) · Warning ⚠️ (amber) · Info ℹ️ (blue) |
| Duration | Success/Info **4 s** · Warning **6 s** · Error **stays until closed** (or 8 s if minor) |
| Pause | Timer **pauses on hover** |
| Stack | Max **3** visible; newest on top; older ones pushed down smoothly |
| Enter animation | Slide in from right 24 px + fade, 250 ms, `--ease-out` |
| Exit animation | Fade + slide right + height collapse, 200 ms |
| Accessibility | Container `aria-live="polite"` (errors use `role="alert"`) |

### 13.3 When to Use Toast vs Other Feedback
| Situation | Use |
|---|---|
| Action succeeded (saved, submitted, approved) | **Toast** |
| Form validation errors | **Inline field errors** (not toast) |
| Server/network error on action | **Error toast** |
| Something important needs a decision | **Confirm dialog** |
| Persistent page-level info ("Attendance month is locked") | **Inline alert banner** at top of page |
| Something happened that the user should know later | **Bell notification** |

---

## 14. Bell Notifications

### 14.1 Bell Icon States
```
   🔔         🔔⁵        🔔⁹⁺
 no unread   unread=5   unread>9   → count bubble: red-600, white 11px/600, min 18px, radius full
```
- **New notification arrives:** bell does a gentle **shake** (600 ms) and count bubble **pops** (scale 0 → 1.15 → 1).
- Polling every **60 s** (Phase 1) → replaced by WebSocket push later. Pause polling when tab is hidden.
- Browser tab title shows count: `(5) Dashboard | HRMS`.

### 14.2 Notification Panel (dropdown, 400 × max 520 px)
```
┌───────────────────────────────────────────────────────┐
│ Notifications                     Mark all as read  ⚙ │
│  All   Unread (5)   Approvals (2)                     │ ← Tabs
├───────────────────────────────────────────────────────┤
│ TODAY                                                 │
│ ● [☀] Your leave was approved                  2m ago │ ← unread: primary-50 bg + dot
│       Neha Verma approved CL for 15–16 Apr.           │
│                                                       │
│ ● (AK) Amit Kumar requested leave             1h ago │
│       Sick Leave · 1 day · 14-Apr-2026                │
│       [✓ Approve]  [✕ Reject]                         │ ← inline quick actions
│                                                       │
│ YESTERDAY                                             │
│   [📢] New announcement: Diwali celebrations   1d ago │
│   [🎂] It's Priya Lal's birthday today 🎉       1d ago │
├───────────────────────────────────────────────────────┤
│                 View all notifications →              │
└───────────────────────────────────────────────────────┘
```

| Element | Spec |
|---|---|
| Open animation | Fade + scale from 0.96 + 8 px slide-down, origin top-right, 180 ms |
| Item | Padding 12 × 16, icon/avatar 32 px, title 14 px/500, description 13 px gray-500 (2 lines max), time 12 px gray-400 relative ("2m ago") |
| Unread | primary-50 background + 8 px primary dot; becomes read on click (bg fades 300 ms) |
| Grouping | Today · Yesterday · Earlier |
| Click | Marks read and navigates to the related record (deep link) |
| Quick actions | Approvals can be approved/rejected inline → item collapses with animation + success toast |
| Empty | Illustration + "You're all caught up 🎉" |
| Full page | `/notifications` with filters by module and date, pagination |
| Mobile | Opens as full-screen sheet sliding up |

### 14.3 Notification Types & Icons
| Type | Icon | Color |
|---|---|---|
| Approval request | Avatar of requester | Primary |
| Approved / completed | `ti-circle-check` | Success |
| Rejected | `ti-circle-x` | Danger |
| Reminder (policy ack, probation, documents) | `ti-alarm` | Warning |
| Announcement | `ti-speakerphone` | Info |
| Celebration (birthday, anniversary) | `ti-cake` / `ti-confetti` | Violet |
| System | `ti-info-circle` | Gray |

---

## 15. Modals, Drawers & Confirm Dialogs

### 15.1 When to Use

| Component | Use for | Example |
|---|---|---|
| **Drawer (right side panel)** | Quick view or short forms **without losing context** | View leave request, Add holiday, Regularize attendance, Employee quick view |
| **Modal (center)** | Focused short task or important info | Change password, Upload document, Policy acknowledgement |
| **Confirm dialog** | Confirm risky/irreversible actions | Reject leave, Delete holiday, Lock attendance, Deactivate employee |
| **Full page** | Long or complex work | Add employee, Payroll run, Appraisal form |

### 15.2 Drawer
```
                                      ┌──────────────────────────────────────┐
     (page dims: black 40% +          │ Leave Request                    ✕   │
      2px backdrop blur)              │ ( ● Pending )                        │
                                      ├──────────────────────────────────────┤
                                      │ (RS) Rahul Sharma · Sr. Developer    │
                                      │ Casual Leave                         │
                                      │ 15-Apr-2026 → 16-Apr-2026 · 2 days   │
                                      │ Reason: Family function              │
                                      │                                      │
                                      │ Timeline                             │
                                      │ ● Submitted …                        │
                                      │ ◌ Pending with you                   │
                                      ├──────────────────────────────────────┤
                                      │          [Reject]   [✓ Approve]      │ ← sticky footer
                                      └──────────────────────────────────────┘
```
- Slides in from right (280 ms, `--ease-out`), width 480/640 px, radius 16 px on left corners, `Esc` closes.

### 15.3 Modal
- Fade backdrop + dialog scales 0.96 → 1 with fade (200 ms). Header (title + ✕), body, footer (actions right).
- Focus trapped inside; `Esc` closes (unless form is dirty → confirm "Discard changes?").

### 15.4 Confirm Dialog
```
┌─────────────────────────────────────────────┐
│  [⚠]  Reject this leave request?            │
│                                             │
│  Rahul will be notified. You can add a      │
│  reason below.                              │
│  [ Reason (optional)                     ]  │
│                                             │
│                   [Cancel]  [Reject Leave]  │
└─────────────────────────────────────────────┘
```
- Built once: `await ui.confirm({ title, message, confirmText, variant: 'danger', withReason: true })`.
- Confirm button text repeats the action ("Reject Leave", "Delete Holiday") – never just "Yes".
- Very destructive actions (Lock Payroll, Terminate) require typing a word to confirm.

---

## 16. Motion & Micro-interactions

> **Motion rule:** Animation must **explain** something (where it came from, what changed, that it worked). If it doesn't, remove it.

### 16.1 Motion Tokens

| Token | Value | Use |
|---|---|---|
| `--duration-instant` | 100 ms | Hover color changes, press |
| `--duration-fast` | 150 ms | Tooltips, dropdowns, small elements |
| `--duration-base` | 200 ms | **Default** – buttons, toggles, tabs, inputs |
| `--duration-slow` | 300 ms | Drawers, modals, page enter |
| `--duration-slower` | 600 ms | Progress bars, count-up numbers, celebrations |
| `--ease-out` | `cubic-bezier(0.16, 1, 0.3, 1)` | **Entering elements** (smooth, natural stop) |
| `--ease-in` | `cubic-bezier(0.7, 0, 0.84, 0)` | Exiting elements |
| `--ease-in-out` | `cubic-bezier(0.65, 0, 0.35, 1)` | Moving between states |
| `--ease-spring` | `cubic-bezier(0.34, 1.56, 0.64, 1)` | Playful pops (badges, toggles, checkmarks) |

### 16.2 Micro-interaction Catalogue

| Where | Interaction | Detail |
|---|---|---|
| **Buttons** | Press feedback | Hover: darken + `shadow-sm` · Press: `scale(0.97)` · Loading: spinner fades in |
| **Sidebar** | Active indicator | 3 px indigo bar **slides** to the new active item; collapse animates width 260 → 72 px (250 ms) with labels fading out first |
| **Page load** | Content enter | Main content fades in + rises 8 px (250 ms). Cards appear **staggered** (40 ms apart) |
| **Page navigation** | Top loading bar | NProgress thin indigo bar at the very top |
| **Cards** | Hover lift | Clickable cards: `translateY(-2px)` + `shadow-md` |
| **Stat numbers** | Count-up | Dashboard numbers count from 0 to value (600 ms, ease-out) |
| **Progress bars** | Fill | Animate from 0 → value on load (600 ms) |
| **Clock In button** | Signature interaction ⭐ | Idle: soft indigo **pulse ring** (every 2.5 s, only before clock-in). On click: button morphs into a ✓ with ripple → toast "Good morning, Rahul! Clocked in at 09:02 AM" → becomes live timer `⏱ 00:00:01` |
| **Inputs** | Focus | Border color + focus ring fade in (150 ms); floating error text slides down |
| **Toggle switch** | Spring | Knob slides with `--ease-spring` |
| **Checkbox** | Check draw | Checkmark draws in with stroke animation (150 ms) |
| **Tabs** | Underline slide | Underline moves & resizes to the active tab (250 ms) |
| **Dropdowns / bell panel** | Pop | Scale 0.96 → 1 + fade (180 ms), from the trigger's corner |
| **Bell** | New notification | Bell **shakes** (rotate ±12°, 600 ms) + count bubble pops |
| **Lists** | Add / remove | AutoAnimate: approved request **collapses and slides out**, new items slide in |
| **Approve / Reject** | Result | Row flashes soft green/red (400 ms) then collapses out of the list |
| **Toasts** | Slide | Slide-in from right, auto-dismiss progress line |
| **Skeletons** | Shimmer | Light gradient sweep (1.2 s loop) |
| **Empty → data** | Cross-fade | Skeleton fades to real content (200 ms) – no jump |
| **Leave apply** | Live calculation | As dates are picked: "**2 working days** · Balance after: **6 CL**" number animates |
| **Success moments** 🎉 | Celebration | **canvas-confetti** burst on: birthday (on dashboard greeting), work anniversary, first clock-in of a new joiner, appraisal submitted, onboarding completed. Max once per event, small & short (1.5 s) |
| **Copy** (employee code, email) | Feedback | Icon morphs to ✓ for 1.5 s + tooltip "Copied" |
| **Org chart** | Expand | Nodes expand with smooth tree animation; zoom/pan eased |
| **Drag & drop upload** | Hover | Dropzone border becomes indigo, background primary-50, icon bounces once |

### 16.3 Motion Performance & Accessibility Rules
- Animate **only `transform` and `opacity`** (GPU-friendly). Never animate `width/height/top/left` (except the sidebar width, which is done once and small).
- No animation longer than **600 ms** for UI (celebrations ≤ 1.5 s).
- Never block the user – they can click while animations run.
- **Respect reduced motion:**
```css
@media (prefers-reduced-motion: reduce) {
  *, *::before, *::after {
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    transition-duration: 0.01ms !important;
    scroll-behavior: auto !important;
  }
}
```
(and `canvas-confetti` is skipped when reduced motion is on).

---

## 17. Feedback States (Loading, Empty, Error)

Every data area must design **all 5 states**: Loading · Empty · Error · Partial · Ideal.

### 17.1 Loading – Skeletons (not spinners)
```
┌──────────────────────────────────────────────┐
│ ▓▓▓▓▓▓▓▓▓▓▓▓░░░░                             │
│ ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓░░░░░░              │  ← gray-100 blocks with shimmer
│ ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓░░░░                        │
└──────────────────────────────────────────────┘
```
- Skeleton shape matches the real content (table rows, cards, profile header).
- Show skeleton only if loading > **300 ms** (avoid flicker on fast responses).
- Spinners only inside buttons and small inline areas.

### 17.2 Empty States
```
                 ┌──────────────┐
                 │   🏖️ (48px)  │   ← soft illustration / large icon in primary-50 circle
                 └──────────────┘
              No leave requests yet
     When you apply for leave, it will appear here.
                 [ + Apply Leave ]
```
- Friendly title + one-line explanation + **one action** (if user can act).
- Different copy for "no data yet" vs "no results for filters" (with **Clear filters**).

### 17.3 Error States
| Error | Display |
|---|---|
| Field validation | Inline under field |
| Action failed | Error toast with retry where possible |
| Section failed to load | Inline card: "Couldn't load attendance. [Try again]" |
| No permission (403) | Full content-area page: lock illustration, "You don't have access to this page", [Go to Dashboard] |
| Not found (404) | "This page doesn't exist or was moved." [Go to Dashboard] |
| Server error (500) | "Something went wrong on our side." + Trace ID (small, copyable) + [Try again] |
| Offline | Top banner (amber): "You're offline. Changes will not be saved." – disappears when back online |
| Session expired | Modal: "Your session expired. Please log in again." → login → return to same page |

---

## 18. Module Screen Blueprints

### 18.1 Login
```
┌──────────────────────────────────────┬───────────────────────────────────────────────┐
│                                      │                                               │
│     ◆ Company HRMS                   │                                               │
│                                      │       Soft indigo gradient panel with          │
│     Welcome back 👋                  │       a friendly illustration and rotating     │
│     Sign in to continue              │       tips / company values / upcoming         │
│                                      │       holiday                                  │
│     Email or Employee Code           │                                               │
│     [                          ]     │       "Great teams are built on                │
│     Password                         │        great people."                          │
│     [                      👁 ]     │                                               │
│     ☐ Remember me   Forgot password? │                                               │
│                                      │                                               │
│     [        Sign in          ]      │                                               │
│                                      │                                               │
└──────────────────────────────────────┴───────────────────────────────────────────────┘
   Mobile: only left side, centered card
```
- Wrong password → field shakes gently (300 ms) + inline error. Button shows loading.

### 18.2 Employee Dashboard
```
┌──────────────────────────────────────────────────────────────────────────────────────┐
│ Good morning, Rahul ☀                                    Thursday, 02-Apr-2026      │
│ You have 2 pending tasks today.                                                      │
├──────────────────────────────────┬───────────────────────────────────────────────────┤
│ TODAY'S ATTENDANCE               │ QUICK ACTIONS                                     │
│ Day Shift · 09:30 AM – 06:30 PM  │ [☀ Apply Leave] [⊙ Regularize] [▤ Payslip]       │
│                                  │ [? Raise Ticket]                                  │
│   ⏱ 04:32:10                     ├───────────────────────────────────────────────────┤
│   Clocked in at 09:02 AM         │ LEAVE BALANCE                                     │
│   [ Clock Out ]                  │ CL  ████████░░░░  8 / 12                          │
│                                  │ SL  ██████░░░░░░  6 / 10                          │
│ This week  M T W T F             │ EL  ███░░░░░░░░░  5 / 15                          │
│            ● ● ● ◐ ○             │                                                   │
├──────────────────────────────────┼───────────────────────────────────────────────────┤
│ ANNOUNCEMENTS                    │ UPCOMING                                          │
│ 📌 Diwali celebration – Fri 4 PM │ 🎉 Holiday: Good Friday · 03-Apr                  │
│ 📢 New travel policy v2          │ 🎂 Priya Lal's birthday · Today  [Wish 🎉]        │
│                                  │ 🏆 Amit Kumar · 3 years at company                │
├──────────────────────────────────┴───────────────────────────────────────────────────┤
│ WHO'S OUT TODAY  (AK)(SM)(PV)(+4)                     PENDING: Acknowledge IT Policy │
└──────────────────────────────────────────────────────────────────────────────────────┘
```

### 18.3 Manager additions
- "**Pending Approvals (5)**" card at the top with inline Approve/Reject.
- "**My Team Today**": present / late / on leave / not clocked-in counts with avatars.

### 18.4 HR / Management Dashboard
```
┌────────────────┐┌────────────────┐┌────────────────┐┌────────────────┐
│ Headcount 213  ││ Present 187    ││ On Leave 12    ││ Attrition 1.4% │   ← Stat cards
│ +6 this month  ││ 88% ▲ 2%       ││ 3 pending      ││ ▼ 0.3%         │
└────────────────┘└────────────────┘└────────────────┘└────────────────┘
┌──────────────────────────────────────┐┌──────────────────────────────┐
│ Attendance trend (30 days) – line    ││ Headcount by department –    │
│                                      ││ doughnut                     │
└──────────────────────────────────────┘└──────────────────────────────┘
┌──────────────────────────────────────┐┌──────────────────────────────┐
│ Joiners & Leavers (12 months) – bars ││ Action needed: probation due,│
│                                      ││ documents expiring, pending  │
└──────────────────────────────────────┘└──────────────────────────────┘
```

### 18.5 Employee Profile
```
┌──────────────────────────────────────────────────────────────────────────────────┐
│ ░░░░░░░░░░░░░░░░░░ soft indigo gradient cover (96px) ░░░░░░░░░░░░░░░░░░░░░░░░░░░ │
│  ( RS )  Rahul Sharma                      ( ● Active )        [✎ Edit] [⋯]      │
│  96px    Sr. Developer · Engineering · EMP0012 ⧉                                 │
│          ✉ rahul@company.com   ☎ +91 98xxxxxx21   📍 Pune   👤 Reports to Neha V. │
├──────────────────────────────────────────────────────────────────────────────────┤
│  Overview   Job   Documents   Attendance   Leave   Assets   Timeline             │
├──────────────────────────────────────────────────────────────────────────────────┤
│ ┌───────────────────────────────┐ ┌───────────────────────────────┐              │
│ │ Personal Details              │ │ Job Details                   │              │
│ │ Date of birth   12-Aug-1994   │ │ Joining date   15-Jan-2024    │              │
│ │ Gender          Male          │ │ Employment     Permanent      │              │
│ │ Blood group     B+            │ │ Shift          Day Shift      │              │
│ └───────────────────────────────┘ └───────────────────────────────┘              │
└──────────────────────────────────────────────────────────────────────────────────┘
```
- Sensitive data masked: `PAN: XXXXX1234F` with 👁 "Show" (permission-based, audit-logged).

### 18.6 Apply Leave (drawer or page)
```
┌───────────────────────────────────────────────┬────────────────────────────────┐
│ Leave type *                                  │ Your balance                   │
│ [ Casual Leave                          ▾ ]   │ CL 8 · SL 6 · EL 5             │
│                                               │                                │
│ Dates *                                       │ Team on leave these days       │
│ [ 📅 15-Apr-2026 → 16-Apr-2026          ]     │ (AK) Amit · 15-Apr             │
│ ( ) Full day  ( ) First half  ( ) Second half │                                │
│                                               │ Holidays in range              │
│ ┌───────────────────────────────────────────┐ │ None                           │
│ │ 2 working days · Balance after: 6 CL     │ │                                │
│ └───────────────────────────────────────────┘ │                                │
│ Reason *                                      │                                │
│ [                                          ]  │                                │
│ Attachment (optional)  [ ⇪ Drop file here ]   │                                │
│                               [Cancel] [Submit Request] │                      │
└───────────────────────────────────────────────┴────────────────────────────────┘
```

### 18.7 Attendance – My Month
```
┌────────────────────────────────────────────────────────────────────────────────┐
│ ‹  April 2026  ›                         Present 18 · Late 2 · Leave 2 · LOP 0 │
├────────────────────────────────────────────────────────────────────────────────┤
│  Mon      Tue      Wed      Thu      Fri      Sat      Sun                      │
│ ┌──────┐┌──────┐┌──────┐┌──────┐┌──────┐┌──────┐┌──────┐                       │
│ │ 1    ││ 2    ││ 3    ││ 4    ││ 5    ││ 6    ││ 7    │                       │
│ │●Pres.││●Late ││●Holi.││●Leave││◐Half ││ Off  ││ Off  │                       │
│ │9:02  ││9:48  ││Good  ││CL    ││      ││      ││      │                       │
│ │8h 40m││8h 05m││Friday││      ││      ││      ││      │                       │
│ └──────┘└──────┘└──────┘└──────┘└──────┘└──────┘└──────┘                       │
│ Legend: ● Present ● Late ● Leave ● Holiday ◐ Half day ○ Absent  Off            │
└────────────────────────────────────────────────────────────────────────────────┘
```
- Click a day → drawer with punches, worked hours, shift, **[Regularize]** button.
- Night shift days show `21:00 → 06:05 (+1)`.

### 18.8 Approvals Inbox
```
┌───────────────────────────────────────────────────────────────────────────────┐
│ Approvals   Pending (5)   Approved   Rejected       [Type: All ▾]  [☐ Select] │
├───────────────────────────────────────────────────────────────────────────────┤
│ (AK) Amit Kumar · Sick Leave · 1 day                          ( ● Pending )   │
│      14-Apr-2026 · "Fever"                         [✕ Reject] [✓ Approve]     │
├───────────────────────────────────────────────────────────────────────────────┤
│ (SM) Sneha M. · Regularization · 10-Apr                       ( ● Pending )   │
│      Missed punch-out · 06:30 PM                   [✕ Reject] [✓ Approve]     │
└───────────────────────────────────────────────────────────────────────────────┘
```
- Approve → card flashes green → collapses → toast "Approved Amit's leave" with **[Undo]** for 5 s.

### 18.9 Employee Directory
```
 🔍 Search people…   [Department ▾] [Location ▾]                     [▦ Grid] [☰ List]
┌──────────────────┐┌──────────────────┐┌──────────────────┐┌──────────────────┐
│      ( RS )      ││      ( PL )      ││      ( AK )      ││      ( NV )      │
│  Rahul Sharma    ││  Priya Lal       ││  Amit Kumar      ││  Neha Verma      │
│  Sr. Developer   ││  QA Engineer     ││  Sales Exec.     ││  Eng. Manager    │
│  Engineering     ││  Testing         ││  Sales           ││  Engineering     │
│   ✉   ☎   ⌥      ││   ✉   ☎   ⌥      ││   ✉   ☎   ⌥      ││   ✉   ☎   ⌥      │
└──────────────────┘└──────────────────┘└──────────────────┘└──────────────────┘
   hover: lift + shadow · ⌥ = show in org chart
```

### 18.10 Org Chart
- Node card: avatar 40 px, name, designation, team count chip `👥 8`.
- Controls (bottom-right floating): zoom in/out, fit, expand all, export, search person (centers & highlights node with pulse).

---

## 19. Responsive Design

| Breakpoint | Width | Layout |
|---|---|---|
| `xs` | < 576 px | Mobile: sidebar hidden (drawer), header compact (logo, clock-in icon, bell, avatar), 1 column, tables → cards, drawers full screen |
| `sm` | ≥ 576 px | Large phones |
| `md` | ≥ 768 px | Tablets: sidebar drawer, 2-column cards |
| `lg` | ≥ 992 px | Small laptops: sidebar **collapsed (72 px)** by default, 2-column forms |
| `xl` | ≥ 1200 px | Desktop: sidebar **expanded (260 px)** |
| `xxl` | ≥ 1400 px | Large: content max-width 1440 px centered |

**Mobile extras:**
- **Bottom navigation bar** (56 px) for employees: Home · Attendance · Leave · Approvals · More.
- Global search becomes a search icon → full-screen search.
- Touch targets ≥ 44 px; important buttons full-width in forms.

---

## 20. Dark Mode

Phase 1: Light mode (default). Dark mode prepared via tokens and enabled later through **Preferences → Theme: Light / Dark / System**.

| Token | Light | Dark |
|---|---|---|
| App background | `#F8FAFC` | `#0B1120` |
| Surface (cards, sidebar, header) | `#FFFFFF` | `#111827` |
| Surface raised (dropdowns, modals) | `#FFFFFF` | `#1F2937` |
| Border | `#E2E8F0` | `#1F2937` / `#334155` |
| Text primary | `#0F172A` | `#F1F5F9` |
| Text secondary | `#64748B` | `#94A3B8` |
| Primary | `#4F46E5` | `#818CF8` |
| Primary soft bg | `#EEF2FF` | `rgba(99,102,241,.15)` |

- Implemented with `data-theme="dark"` on `<html>` + Bootstrap's `data-bs-theme="dark"`.
- **Built (Dec 2026):** sun/moon toggle in the header (app pages) and in the brand row (sign-in pages). Choice saved in `localStorage` (`hrms.theme`), applied before first paint by `js/core/theme-init.js`; `js/core/theme.js` switches it with a circular View-Transition reveal from the button (instant when reduced motion is on). Dark values live in the `[data-theme="dark"]` block of `tokens.css` – the gray and primary ramps are re-mapped there, so components need no dark-specific CSS. Text on solid primary/danger fills uses `--text-on-accent`; overlays use `--bg-raised`.
- **Never hard-code colors** – only tokens – so dark mode works automatically.

---

## 21. Accessibility

- Contrast: text ≥ 4.5:1, UI elements ≥ 3:1.
- Full **keyboard navigation**: Tab order logical, visible focus ring everywhere, `Esc` closes overlays, `Enter` submits.
- Focus trap in modals/drawers; return focus to the trigger on close.
- All icon buttons: `aria-label` + tooltip.
- Form inputs linked to labels; errors linked with `aria-describedby`.
- Status not by color alone (badge has text).
- `aria-live` regions for toasts and live counters.
- Skip link "Skip to content" as first focusable element.
- Respect `prefers-reduced-motion`.
- Test with keyboard only and browser zoom at 200%.

---

## 22. Content & Microcopy

| Rule | ✅ Do | ❌ Don't |
|---|---|---|
| Simple, friendly words | "Your leave was approved" | "Leave request status updated to APPROVED" |
| Buttons say the action | "Submit Request", "Approve Leave" | "OK", "Yes", "Submit" (on dangerous actions) |
| Errors explain + guide | "Attendance for March is locked. Contact HR to make changes." | "Error 422" |
| Use "you" / user's name | "Good morning, Rahul" | "Welcome user" |
| Sentence case | "Apply leave" | "APPLY LEAVE", "Apply Leave Request Form" |
| Celebrate | "🎉 Happy work anniversary, Amit!" | — |

**Formats (everywhere):**
| Data | Format | Example |
|---|---|---|
| Date | `DD-MMM-YYYY` | `15-Apr-2026` |
| Date range | `15–16 Apr 2026` | |
| Time | 12-hour | `09:02 AM` |
| Duration | `8h 40m` | |
| Relative time (feeds, notifications) | `2m ago`, `Yesterday` | |
| Money | Indian format | `₹1,25,000.00` |
| Large numbers | Indian grouping | `12,50,000` |
| Phone | `+91 98765 43210` | |
| Empty value | `—` (em dash) | never "null" / "undefined" |

---

## 23. CSS Architecture & Design Tokens (Code)

### 23.1 File Structure
```
static/
├── css/
│   ├── tokens.css        # ALL design tokens (colors, type, spacing, radius, shadow, motion)
│   ├── theme.css         # Bootstrap variable overrides (maps Bootstrap → our tokens)
│   ├── base.css          # reset, body, typography, scrollbar, focus, reduced-motion
│   ├── layout.css        # app shell: sidebar, header, content, page header, grid
│   ├── components.css    # buttons, badges, cards, stat cards, avatar, tabs, toasts, bell, drawer…
│   ├── tables.css        # Tabulator theme to match our design
│   ├── animations.css    # keyframes + animation utility classes
│   ├── utilities.css     # small helpers (text-muted, truncate, tabular-nums…)
│   └── app.css           # @import order of all files above (or bundled in production)
├── js/core/
│   ├── layout.js         # renders sidebar + header, menu by permission, active state
│   ├── ui.js             # toast, confirm, drawer, modal, skeleton, badge, emptyState, countUp
│   ├── notifications.js  # bell polling, panel, mark-read
│   ├── table.js          # Tabulator wrapper (our standard table)
│   ├── command-palette.js
│   └── format.js         # date, time, currency, relative time formatters
└── icons/
    └── tabler-sprite.svg # only the icons we use
```
**Class naming:** BEM with `app-` prefix for our own components (`.app-sidebar__item--active`). Bootstrap utility classes (`d-flex`, `gap-2`, `mb-4`) may be used for layout spacing – they map to our spacing scale via `theme.css`.

### 23.2 `tokens.css`
```css
:root {
  /* ---------- Brand ---------- */
  --color-primary-50:  #EEF2FF;
  --color-primary-100: #E0E7FF;
  --color-primary-200: #C7D2FE;
  --color-primary-300: #A5B4FC;
  --color-primary-400: #818CF8;
  --color-primary-500: #6366F1;
  --color-primary-600: #4F46E5;
  --color-primary-700: #4338CA;
  --color-primary-800: #3730A3;
  --color-primary-900: #312E81;

  /* ---------- Neutrals ---------- */
  --color-gray-0:   #FFFFFF;
  --color-gray-50:  #F8FAFC;
  --color-gray-100: #F1F5F9;
  --color-gray-200: #E2E8F0;
  --color-gray-300: #CBD5E1;
  --color-gray-400: #94A3B8;
  --color-gray-500: #64748B;
  --color-gray-600: #475569;
  --color-gray-700: #334155;
  --color-gray-800: #1E293B;
  --color-gray-900: #0F172A;

  /* ---------- Semantic ---------- */
  --color-success: #16A34A;  --color-success-soft: #DCFCE7;
  --color-warning: #D97706;  --color-warning-soft: #FEF3C7;
  --color-danger:  #DC2626;  --color-danger-soft:  #FEE2E2;
  --color-info:    #0284C7;  --color-info-soft:    #E0F2FE;

  /* ---------- HR status ---------- */
  --status-present: #16A34A;
  --status-absent:  #DC2626;
  --status-leave:   #0284C7;
  --status-halfday: #D97706;
  --status-late:    #EA580C;
  --status-holiday: #7C3AED;
  --status-weekoff: #64748B;
  --status-wfh:     #0D9488;

  /* ---------- Surfaces (semantic aliases – use these in components) ---------- */
  --bg-app:        var(--color-gray-50);
  --bg-surface:    var(--color-gray-0);
  --bg-subtle:     var(--color-gray-100);
  --border-color:  var(--color-gray-200);
  --text-primary:  var(--color-gray-900);
  --text-body:     var(--color-gray-700);
  --text-secondary:var(--color-gray-500);
  --text-disabled: var(--color-gray-400);

  /* ---------- Typography ---------- */
  --font-sans: 'Inter', system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif;
  --font-mono: 'JetBrains Mono', ui-monospace, monospace;
  --text-xs: 0.75rem;     /* 12px */
  --text-sm: 0.8125rem;   /* 13px */
  --text-base: 0.875rem;  /* 14px */
  --text-lg: 1rem;        /* 16px */
  --text-h3: 1rem;        /* 16px */
  --text-h2: 1.25rem;     /* 20px */
  --text-h1: 1.5rem;      /* 24px */
  --text-stat: 1.75rem;   /* 28px */
  --text-display: 1.875rem; /* 30px */
  --weight-regular: 400;
  --weight-medium: 500;
  --weight-semibold: 600;
  --weight-bold: 700;

  /* ---------- Spacing (4px grid) ---------- */
  --space-0: 0;
  --space-1: 4px;
  --space-2: 8px;
  --space-3: 12px;
  --space-4: 16px;
  --space-5: 20px;
  --space-6: 24px;
  --space-8: 32px;
  --space-10: 40px;
  --space-12: 48px;
  --space-16: 64px;

  /* ---------- Sizes ---------- */
  --header-height: 64px;
  --sidebar-width: 260px;
  --sidebar-width-collapsed: 72px;
  --content-max-width: 1440px;
  --control-height-sm: 32px;
  --control-height: 40px;
  --control-height-lg: 48px;
  --row-height: 52px;
  --icon-sm: 16px;
  --icon-md: 20px;
  --icon-lg: 24px;

  /* ---------- Radius ---------- */
  --radius-sm: 6px;
  --radius-md: 8px;
  --radius-lg: 12px;
  --radius-xl: 16px;
  --radius-full: 9999px;

  /* ---------- Shadows ---------- */
  --shadow-xs: 0 1px 2px rgba(15, 23, 42, .05);
  --shadow-sm: 0 1px 3px rgba(15, 23, 42, .08), 0 1px 2px rgba(15, 23, 42, .04);
  --shadow-md: 0 4px 12px rgba(15, 23, 42, .08);
  --shadow-lg: 0 12px 24px rgba(15, 23, 42, .10);
  --shadow-xl: 0 24px 48px rgba(15, 23, 42, .16);
  --focus-ring: 0 0 0 3px rgba(79, 70, 229, .20);

  /* ---------- Motion ---------- */
  --duration-instant: 100ms;
  --duration-fast: 150ms;
  --duration-base: 200ms;
  --duration-slow: 300ms;
  --duration-slower: 600ms;
  --ease-out: cubic-bezier(0.16, 1, 0.3, 1);
  --ease-in: cubic-bezier(0.7, 0, 0.84, 0);
  --ease-in-out: cubic-bezier(0.65, 0, 0.35, 1);
  --ease-spring: cubic-bezier(0.34, 1.56, 0.64, 1);

  /* ---------- Z-index ---------- */
  --z-sticky: 100;
  --z-sidebar: 200;
  --z-header: 300;
  --z-dropdown: 1000;
  --z-drawer: 1040;
  --z-modal: 1055;
  --z-toast: 1090;
  --z-tooltip: 1100;
}

/* ---------- Dark theme (Phase 2+) ---------- */
[data-theme="dark"] {
  --bg-app:         #0B1120;
  --bg-surface:     #111827;
  --bg-subtle:      #1F2937;
  --border-color:   #1F2937;
  --text-primary:   #F1F5F9;
  --text-body:      #CBD5E1;
  --text-secondary: #94A3B8;
  --text-disabled:  #64748B;
  --color-primary-600: #818CF8;
  --color-primary-50:  rgba(99, 102, 241, .15);
}
```

### 23.3 `theme.css` (Bootstrap → our tokens)
```css
:root {
  --bs-body-font-family: var(--font-sans);
  --bs-body-font-size: var(--text-base);
  --bs-body-color: var(--text-body);
  --bs-body-bg: var(--bg-app);
  --bs-border-color: var(--border-color);
  --bs-border-radius: var(--radius-md);
  --bs-border-radius-lg: var(--radius-lg);
  --bs-primary: var(--color-primary-600);
  --bs-primary-rgb: 79, 70, 229;
  --bs-link-color: var(--color-primary-600);
  --bs-link-hover-color: var(--color-primary-700);
  --bs-focus-ring-color: rgba(79, 70, 229, .20);
}

.btn {
  --bs-btn-padding-x: var(--space-4);
  --bs-btn-padding-y: 0;
  --bs-btn-font-size: var(--text-base);
  --bs-btn-font-weight: var(--weight-medium);
  --bs-btn-border-radius: var(--radius-md);
  height: var(--control-height);
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  transition: background-color var(--duration-fast) var(--ease-out),
              box-shadow var(--duration-fast) var(--ease-out),
              transform var(--duration-instant) var(--ease-out);
}
.btn:active { transform: scale(0.97); }
.btn-sm { height: var(--control-height-sm); --bs-btn-padding-x: var(--space-3); }
.btn-lg { height: var(--control-height-lg); --bs-btn-padding-x: var(--space-5); }

.btn-primary {
  --bs-btn-bg: var(--color-primary-600);
  --bs-btn-border-color: var(--color-primary-600);
  --bs-btn-hover-bg: var(--color-primary-700);
  --bs-btn-hover-border-color: var(--color-primary-700);
  --bs-btn-active-bg: var(--color-primary-800);
  --bs-btn-active-border-color: var(--color-primary-800);
  --bs-btn-disabled-bg: var(--color-primary-300);
  --bs-btn-disabled-border-color: var(--color-primary-300);
}
.btn-secondary {
  --bs-btn-color: var(--color-gray-700);
  --bs-btn-bg: var(--bg-surface);
  --bs-btn-border-color: var(--color-gray-300);
  --bs-btn-hover-color: var(--color-gray-900);
  --bs-btn-hover-bg: var(--color-gray-50);
  --bs-btn-hover-border-color: var(--color-gray-400);
  --bs-btn-active-color: var(--color-gray-900);
  --bs-btn-active-bg: var(--color-gray-100);
  --bs-btn-active-border-color: var(--color-gray-400);
}

.form-control, .form-select {
  height: var(--control-height);
  font-size: var(--text-base);
  border-color: var(--color-gray-300);
  border-radius: var(--radius-md);
  transition: border-color var(--duration-fast), box-shadow var(--duration-fast);
}
.form-control:focus, .form-select:focus {
  border-color: var(--color-primary-600);
  box-shadow: var(--focus-ring);
}
textarea.form-control { height: auto; min-height: 96px; }
```

### 23.4 `animations.css` (core keyframes)
```css
@keyframes fade-up      { from { opacity: 0; transform: translateY(8px); }  to { opacity: 1; transform: none; } }
@keyframes scale-in     { from { opacity: 0; transform: scale(.96); }       to { opacity: 1; transform: none; } }
@keyframes slide-in-right { from { opacity: 0; transform: translateX(24px); } to { opacity: 1; transform: none; } }
@keyframes pop          { 0% { transform: scale(0); } 70% { transform: scale(1.15); } 100% { transform: scale(1); } }
@keyframes bell-shake   { 0%,100% { transform: rotate(0); } 20% { transform: rotate(12deg); } 40% { transform: rotate(-10deg); }
                          60% { transform: rotate(6deg); } 80% { transform: rotate(-4deg); } }
@keyframes pulse-ring   { 0% { box-shadow: 0 0 0 0 rgba(79,70,229,.45); } 100% { box-shadow: 0 0 0 12px rgba(79,70,229,0); } }
@keyframes shimmer      { from { background-position: -400px 0; } to { background-position: 400px 0; } }
@keyframes shake-x      { 0%,100% { transform: translateX(0); } 25% { transform: translateX(-6px); } 75% { transform: translateX(6px); } }

.anim-fade-up  { animation: fade-up var(--duration-slow) var(--ease-out) both; }
.anim-scale-in { animation: scale-in var(--duration-base) var(--ease-out) both; }
.anim-shake    { animation: shake-x 300ms var(--ease-in-out); }

/* Staggered cards on page load */
.stagger > * { animation: fade-up var(--duration-slow) var(--ease-out) both; }
.stagger > *:nth-child(2) { animation-delay: 40ms; }
.stagger > *:nth-child(3) { animation-delay: 80ms; }
.stagger > *:nth-child(4) { animation-delay: 120ms; }
.stagger > *:nth-child(5) { animation-delay: 160ms; }
.stagger > *:nth-child(n+6) { animation-delay: 200ms; }

.skeleton {
  background: linear-gradient(90deg, var(--bg-subtle) 0%, var(--color-gray-200) 50%, var(--bg-subtle) 100%);
  background-size: 800px 100%;
  animation: shimmer 1.2s linear infinite;
  border-radius: var(--radius-sm);
}
```

---

## 24. Component Code Snippets

### 24.1 Page Template
```html
<main class="app-content" id="page-content">
  <nav class="app-breadcrumb" aria-label="Breadcrumb">
    <a th:href="@{/dashboard}">Home</a><span>/</span><a th:href="@{/leave}">Leave</a><span>/</span>
    <span aria-current="page">Apply Leave</span>
  </nav>

  <header class="app-page-header">
    <div>
      <h1 class="app-page-header__title">Apply Leave</h1>
      <p class="app-page-header__subtitle">Plan your time off. Your manager will be notified.</p>
    </div>
    <div class="app-page-header__actions">
      <a href="/pages/leave/" class="btn btn-secondary">Cancel</a>
      <button type="submit" form="leave-form" class="btn btn-primary">
        <svg class="app-icon"><use href="/icons/tabler-sprite.svg#send"></use></svg>
        Submit Request
      </button>
    </div>
  </header>

  <section class="app-grid app-grid--2-1 stagger">
    <div class="app-card"> … form … </div>
    <aside class="app-card"> … balance … </aside>
  </section>
</main>
```

### 24.2 Status Badge
```html
<span class="app-badge app-badge--success">Approved</span>
<span class="app-badge app-badge--warning">Pending</span>
<span class="app-badge app-badge--danger">Rejected</span>
```
```css
.app-badge {
  display: inline-flex; align-items: center; gap: 6px;
  height: 22px; padding: 0 var(--space-2);
  border-radius: var(--radius-full);
  font-size: var(--text-xs); font-weight: var(--weight-medium);
}
.app-badge::before { content: ''; width: 6px; height: 6px; border-radius: 50%; background: currentColor; }
.app-badge--success { color: var(--color-success); background: var(--color-success-soft); }
.app-badge--warning { color: var(--color-warning); background: var(--color-warning-soft); }
.app-badge--danger  { color: var(--color-danger);  background: var(--color-danger-soft); }
.app-badge--info    { color: var(--color-info);    background: var(--color-info-soft); }
```

### 24.3 Stat Card
```html
<div class="app-stat-card">
  <div class="app-stat-card__icon"><svg class="app-icon"><use href="/icons/tabler-sprite.svg#users"></use></svg></div>
  <p class="app-stat-card__label">Total Employees</p>
  <p class="app-stat-card__value" data-count-up="213">0</p>
  <p class="app-stat-card__meta"><span class="text-success">+6</span> joined this month</p>
</div>
```

### 24.4 Toast API (`ui.js`)
```javascript
import { toast } from '/js/core/ui.js';

toast.success('Leave request submitted', {
  description: 'Neha Verma will review it soon.',
  action: { label: 'View request', href: '/leave/requests#123' }
});

toast.error("Couldn't save changes", { description: 'Attendance for March is locked.' });
```
```javascript
// Core of the toast implementation (simplified) – uses textContent only (XSS-safe)
const ICONS = { success: 'circle-check', error: 'circle-x', warning: 'alert-triangle', info: 'info-circle' };
const DURATION = { success: 4000, info: 4000, warning: 6000, error: 0 }; // 0 = stay until closed
const MAX_TOASTS = 3;

function show(type, title, { description, action } = {}) {
  const stack = document.getElementById('toast-stack');
  const el = document.createElement('div');
  el.className = `app-toast app-toast--${type}`;
  el.setAttribute('role', type === 'error' ? 'alert' : 'status');

  el.innerHTML = `
    <svg class="app-toast__icon"><use href="/icons/tabler-sprite.svg#${ICONS[type]}"></use></svg>
    <div class="app-toast__body"><p class="app-toast__title"></p><p class="app-toast__desc"></p></div>
    <button class="app-toast__close" aria-label="Close notification">×</button>`; // static markup only
  el.querySelector('.app-toast__title').textContent = title;
  el.querySelector('.app-toast__desc').textContent = description ?? '';
  if (action) {
    const link = document.createElement('a');
    link.className = 'app-toast__action';
    link.href = action.href;
    link.textContent = action.label;
    el.querySelector('.app-toast__body').append(link);
  }

  stack.prepend(el);
  while (stack.children.length > MAX_TOASTS) stack.lastElementChild.remove();

  const close = () => { el.classList.add('is-leaving'); el.addEventListener('animationend', () => el.remove(), { once: true }); };
  el.querySelector('.app-toast__close').addEventListener('click', close);

  const duration = DURATION[type];
  if (duration) {
    let timer = setTimeout(close, duration);
    el.addEventListener('mouseenter', () => clearTimeout(timer));
    el.addEventListener('mouseleave', () => { timer = setTimeout(close, 2000); });
  }
}

export const toast = {
  success: (t, o) => show('success', t, o),
  error:   (t, o) => show('error', t, o),
  warning: (t, o) => show('warning', t, o),
  info:    (t, o) => show('info', t, o),
};
```

### 24.5 Bell Notification (structure)
```html
<div class="app-bell dropdown">
  <button class="app-icon-btn" data-bs-toggle="dropdown" aria-label="Notifications" aria-expanded="false">
    <svg class="app-icon"><use href="/icons/tabler-sprite.svg#bell"></use></svg>
    <span class="app-bell__count" hidden>0</span>
  </button>
  <div class="dropdown-menu dropdown-menu-end app-bell__panel">
    <div class="app-bell__header">
      <h3>Notifications</h3>
      <button class="btn btn-link btn-sm" data-action="mark-all-read">Mark all as read</button>
    </div>
    <div class="app-bell__tabs" role="tablist">…</div>
    <ul class="app-bell__list" id="notification-list"></ul>
    <a class="app-bell__footer" th:href="@{/notifications}">View all notifications →</a>
  </div>
</div>
```
```javascript
// notifications.js – polling + animation when count increases
let lastCount = 0;
async function refreshCount() {
  if (document.hidden) return;                       // don't poll in background tabs
  const { unread } = await api.get('/notifications/unread-count');
  const badge = document.querySelector('.app-bell__count');
  badge.hidden = unread === 0;
  badge.textContent = unread > 9 ? '9+' : String(unread);
  if (unread > lastCount) {
    const bell = document.querySelector('.app-bell .app-icon');
    bell.classList.remove('is-shaking'); void bell.offsetWidth; bell.classList.add('is-shaking');
  }
  document.title = (unread ? `(${unread}) ` : '') + document.title.replace(/^\(\d+\+?\)\s/, '');
  lastCount = unread;
}
setInterval(refreshCount, 60_000);
document.addEventListener('visibilitychange', refreshCount);
refreshCount();
```

### 24.6 Standard Table (`table.js` wrapper usage)
```javascript
import { createTable } from '/js/core/table.js';
import { ui } from '/js/core/ui.js';

createTable('#employee-table', {
  endpoint: '/employees',
  searchPlaceholder: 'Search by name, code…',
  filters: ['departmentId', 'status'],
  exportable: true,
  selectable: true,
  columns: [
    { title: 'Employee',   field: 'name',        formatter: 'person' },   // avatar + name + designation
    { title: 'Code',       field: 'employeeCode', formatter: 'mono' },
    { title: 'Department', field: 'department' },
    { title: 'Joined',     field: 'joiningDate', formatter: 'date' },
    { title: 'Status',     field: 'status',      formatter: 'badge' },
    { title: '',           field: 'actions',     formatter: 'rowMenu', width: 56,
      actions: ['view', 'edit', 'deactivate'] },
  ],
  emptyState: { icon: 'users', title: 'No employees yet', action: { label: 'Add Employee', href: '/employees/new' } },
});
```

---

## 25. Do's & Don'ts

| ✅ Do | ❌ Don't |
|---|---|
| Use tokens (`var(--space-4)`, `var(--color-primary-600)`) | Hard-code `#4f46e5`, `13px`, `margin: 7px` |
| One primary button per view | Three blue buttons fighting for attention |
| Use the shared `ui.js` toast / confirm / badge | Use `alert()`, `confirm()` or create custom popups per page |
| Skeleton loaders | Blank screen or full-page spinner |
| Drawer for quick view/forms | Navigate to a new page for every small action |
| Same table component everywhere | Different table styles per module |
| Subtle motion (150–300 ms) on transform/opacity | Long, bouncy animations that delay work |
| Friendly empty states with an action | "No data found" |
| Status badge with text + color | Color-only indicators |
| Indian formats (₹1,25,000, 15-Apr-2026) | `125000`, `2026-04-15T00:00:00` |
| Outline Tabler icons, 1.75 stroke | Mixing icon libraries/styles |
| Test at 360 px width | Desktop-only layouts |

---

## 26. Design Review Checklist

Before marking any screen "done":

**Consistency**
- [ ] Uses app shell; only `#page-content` changed
- [ ] Page header pattern: breadcrumb, title, subtitle, actions
- [ ] Only tokens used (no hard-coded colors/sizes)
- [ ] Fonts, sizes and spacing follow the scales
- [ ] Icons from Tabler (outline), correct sizes
- [ ] Shared components used (table, badge, toast, confirm, drawer)

**States**
- [ ] Loading (skeleton), empty, error, no-results, no-permission handled
- [ ] Button loading + disabled while saving
- [ ] Success feedback (toast) after every action

**Interaction**
- [ ] Hover, focus, active states on all interactive elements
- [ ] Micro-interactions per §16; nothing > 600 ms
- [ ] `prefers-reduced-motion` respected
- [ ] Destructive actions use confirm dialog

**Responsive & Accessibility**
- [ ] Works at 360 px, 768 px, 1280 px, 1920 px
- [ ] Table becomes cards on mobile
- [ ] Keyboard navigable, visible focus, labels on inputs, `aria-label` on icon buttons
- [ ] Contrast ≥ 4.5:1

**Content**
- [ ] Simple friendly copy, action-based button labels
- [ ] Dates, times, money in standard Indian formats
- [ ] No "null", "undefined", raw codes or stack traces visible

---

*This design system is a living document. Any new component must be added here first, then built once in `ui.js` / `components.css`, and reused everywhere.*
