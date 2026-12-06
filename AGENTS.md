# AstatIRC Workspace Agent Guidelines

## Mandatory Stitch-First UI Workflow

**All UI updates in this workspace MUST go through Stitch first.**

Before writing or modifying any Jetpack Compose UI, layout, visual styling, component interaction, theme token, or new screen:

1. **Design in Stitch first**: Use the `stitch` MCP server (`generate_screen_from_text`, `edit_screens`, `generate_variants`, or design-system tools) to produce or update the screen design against the existing workspace Stitch project and design system:
   - **Project ID**: `6704289664276469105` (`AstatIRC`)
   - **Design System**: `AstatIRC Spatial Console` (Asset ID: `a8b51b771ec0462bb9b2161ea2708333`)
   - **Local Reference Files**: `.stitch/DESIGN.md`, `.stitch/metadata.json`, and `.stitch/designs/`
2. **Sync & Inspect Design Assets**:
   - Download the generated/updated screen screenshot (`.png`) and markup (`.html`) into `.stitch/designs/<slug>.{png,html}`.
   - Register or update the screen entry in `.stitch/metadata.json`.
   - Visually inspect the downloaded screenshot before coding to confirm layout hierarchy, spacing, contrast, and alignment with `.stitch/DESIGN.md`.
3. **Implement Faithful Compose UI**:
   - Only after the Stitch design is created/updated and reviewed, implement the matching Android Jetpack Compose code using tokens and shared components from `core:designsystem`.
   - Do **not** improvise new screens or visual redesigns directly in Compose without a Stitch design pass.

> **Scope Exception**: Pure non-visual changes (e.g., IRC protocol parsing, Room database migrations, background services, repository/network logic, or unit tests with no UI surface changes) do not require Stitch.

## Workspace Conventions

- **Bilingual String Parity**: Keep `values/strings.xml` and `values-zh-rCN/strings.xml` strictly in sync across modified feature/app modules.
- **Verification**: Validate Kotlin/XML statically before pushing and verify unit tests, Android Lint, and APK builds via GitHub Actions CI.
