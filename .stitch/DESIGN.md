# Design System: AstatIRC Spatial Console

## 1. Visual Theme & Atmosphere
A restrained, dark-slate technical messaging environment inspired by modern spatial glass consoles. Built for multi-network IRC and IRCv3 communities, the interface balances calm readability with crisp protocol telemetry: full-bleed scrollable conversation and channel streams sit behind two unified floating translucent glass islands (top header/network switcher and bottom navigation or composer). Density is Daily-App Balanced (5/10), avoiding heavy nested box clutter while maintaining clear visual hierarchy on compact mobile viewports.

## 2. Color Palette & Roles
- **Obsidian Slate Canvas** (`#0B121B`) — Primary full-bleed viewport background canvas (never pure `#000000`).
- **Midnight Harbor Surface** (`#131D2A`) — Secondary list backdrop and subtle grouped settings surface.
- **Elevated Slate Glass** (`#182434`) — Translucent floating top/bottom glass island fill (`rgba(24, 36, 52, 0.80)`) with a crisp hairline top specular highlight (`rgba(255, 255, 255, 0.22)`).
- **Incoming Bubble Slate** (`#162230`) — Incoming IRC message bubble background with whisper `0.5px` slate rim border (`#223346`).
- **Cobalt Signal Blue** (`#2F6FED`) — Single primary accent (<80% saturation) for outgoing message bubbles, active navigation indicator pill, unread badges, and primary CTAs.
- **Cobalt Highlight Text** (`#EBF2FF`) — Secondary timestamp and reply preview tint inside outgoing `#2F6FED` bubbles (never muddy gray alpha).
- **Crisp Frost Ink** (`#F2F6FC`) — Primary headlines, sender names, and message body text.
- **Steel Slate Muted** (`#8BA0B8`) — Secondary metadata, inactive tab icons, channel topics, and subtle preview text.
- **Whisper Divider** (`#1D2B3B`) — `0.5px` indented hairline separators replacing boxed row containers.
- **Signal Emerald** (`#22C55E`) — Connected server dot and online presence indicator.
- **Mention Amber** (`#F59E0B`) — `@mention` highlight pill (`#1A1100` dark ink label) and left mention accent bar.
- **Alert Crimson** (`#EF4444`) — Connection errors, disconnect warnings, and destructive actions.

## 3. Typography Rules
- **Display & Headings:** `Space Grotesk` — Crisp geometric character, tight tracking (`-0.02em`), SemiBold/Bold hierarchy for screen titles and active `#channel` headers.
- **Body & Chat Streams:** `Plus Jakarta Sans` — Open apertures and relaxed leading (`1.45`) for comfortable multi-line chat reading; sender names highlighted in Bold accent tones.
- **Protocol Labels & Telemetry:** `JetBrains Mono` with tabular numerals (`tnum`) — Used for timestamps (`HH:mm`), channel prefixes (`#`), unread counters, IRC slash commands (`/join`, `/whois`), code blocks, and server latency.
- **Banned:** Never use `Inter` or generic serif fonts.

## 4. Component Stylings
* **Floating Glass Islands:** Pill-to-stadium containers with generously rounded corners (`26px–28px`), diffused dark ambient drop shadow, subtle `0.85px` vertical gradient border, and integrated internal `0.5px` horizontal divider separating primary controls from contextual strips (server filter tabs, pinned topic banner, or active reply preview).
* **Full-Bleed List Rows:** Zero detached cards on primary lists (`Chats`, `Mentions`, `Explore Directory`). Clean `52px` circular DM avatars and softly rounded (`16px`) channel badges on the left, separated by hairline dividers indented cleanly under the text column.
* **Chat Bubbles:** Softly rounded (`18px`) directional speech bubbles tightening to `5px` on grouped consecutive turns and `6px` on the final tail corner. Compact bottom-right timestamp paired with subtle single checkmark icon on outgoing messages.
* **Action Pills & Inputs:** Circular `44px+` minimum tap targets. Leading monospace `/` button inside composer bar for instant slash-command expansion. Flat primary fills without neon outer glows.

## 5. Layout Principles
* **Mobile-First Two-Plane Hierarchy:** Background content plane scrolls edge-to-edge vertically underneath top and bottom floating glass islands with safe viewport padding.
* **Generous Spatial Rhythm:** Outer screen horizontal margin `16px`; group separation (`12px` between speaker turns) clearly exceeds intra-group spacing (`3px`). Zero overlapping labels or truncated touch controls.

## 6. Anti-Patterns (Banned)
- Strictly NO AI purple/pink neon button glows or oversaturated multi-hue gradients.
- Strictly NO stacked box-inside-box cards for individual channel/chat rows.
- Strictly NO pure black `#000000`, emojis in chrome UI, fabricated server uptime metrics, or generic `Inter` typography.
