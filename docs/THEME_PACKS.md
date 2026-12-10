# Theme packs

Unexpected Keyboard ships with **31 built-in theme packs**. This includes every appearance that was previously available in the legacy Theme selector, plus additional palettes. Built-in packs appear in the same selector as imported packs. They can be selected and exported, but cannot be removed.

**Default** is selected on a new installation. It follows the device's light or dark appearance and is intended as a starting point for customization. Export it from Settings as a `.ukt` file, edit its `theme.json` and assets, then import the edited pack. Its manifest contains separate `light` and `dark` variants.

The Monet packs use Android's dynamic wallpaper palette on supported Android versions. On older versions they use the bundled fallback palette.

## Import and manage packs

Open Settings and use the **Theme packs** section.

- **Theme pack** selects any bundled or imported appearance.
- **Import a theme pack** accepts a `.ukt` archive or a standalone `theme.json`.
- **Export selected theme pack** creates a portable `.ukt` archive containing the manifest and referenced assets.
- **Remove selected theme pack** deletes an imported pack from this device. Built-in packs are protected.

Layouts remain in the existing layout system; theme packs control colors, shape, typography, icons, and optional textures. The authoring format remains JSON for this PR.

## Pack structure

A `.ukt` file is a ZIP archive. Its root must contain `theme.json`.

```text
my-theme.ukt
├── theme.json
├── fonts/
│   ├── label.ttf
│   ├── special.otf
│   └── icons.ttf
└── images/
    ├── keyboard.webp
    └── key.webp
```

The manifest format version is currently `1`. Asset paths are relative to the archive root. Supported font assets are TTF and OTF. Supported images are PNG, JPEG, and WebP.

## Manifest

See [examples/themes/aurora/theme.json](../examples/themes/aurora/theme.json) for a complete color-and-shape example.

Top-level properties:

| Property | Description |
| --- | --- |
| `formatVersion` | Required. Set to `1`. |
| `id` | Required lowercase identifier using letters, digits, `-`, and `_`. |
| `name` | Required display name, up to 80 characters. |
| `description` | Optional description, up to 500 characters. |
| `colors` | Optional color overrides. Use Android color strings such as `#RRGGBB` or `#AARRGGBB`. |
| `shape` | Optional key corner radius and border widths in dp. |
| `text` | Optional label dimming values from 0 to 1. |
| `variants` | Optional `light` and `dark` objects with colors, shape, text, and `lightNavigationBar`. |
| `systemPalette` | Optional `monet`, `monet-light`, or `monet-dark` Android dynamic color palette. |
| `fonts` | Optional paths for custom typefaces. |
| `images` | Optional paths for keyboard and key textures. |
| `icons` | Optional mapping from the key's existing label to a glyph in the icon font. |
| `lightNavigationBar` | Optional boolean controlling dark navigation-bar icons. |

Values in an active variant override the matching top-level value. If a pack omits a color or shape value, the Default pack supplies it.

### Color properties

All colors are optional.

| Property | Controls |
| --- | --- |
| `keyboardBackground` | Keyboard canvas background |
| `keyboardGradientStart`, `keyboardGradientEnd` | Keyboard background gradient |
| `keyBackground` | Normal keys |
| `keyPressedBackground` | Pressed keys |
| `actionKeyBackground` | Action keys |
| `spacebarBackground` | Spacebar |
| `label` | Main key labels |
| `pressedLabel` | Labels on pressed keys |
| `activatedLabel` | Activated key labels |
| `lockedLabel` | Locked key labels |
| `subLabel` | Secondary key labels |
| `secondaryLabel`, `greyedLabel` | Dimmed label states |
| `borderLeft`, `borderTop`, `borderRight`, `borderBottom` | Individual key border edges |
| `navigationBar` | Android navigation bar |
| `suggestionsBackground` | Candidate strip background |
| `suggestionsLabel`, `suggestionsSecondaryLabel` | Candidate strip text |
| `keyGradientStart`, `keyGradientEnd` | Gradient fill for keys |
| `emojiButtonBackground`, `emojiButtonText` | Emoji group buttons |
| `emojiGridText` | Emoji grid text |
| `clipboardDivider` | Clipboard list dividers |

### Shape properties

Values are dp and must be between 0 and 32:

- `borderRadiusDp`
- `borderWidthDp`
- `pressedBorderWidthDp`
- `actionBorderWidthDp`
- `spacebarBorderWidthDp`
- `clipboardDividerHeightDp`

### Text properties

Values must be between 0 and 1:

- `secondaryDimming`
- `greyedDimming`

### Font properties

Each path is optional and points to a file in the pack:

- `label`: normal key labels
- `sublabel`: secondary key labels
- `special`: keys marked as special-font keys
- `icons`: glyphs substituted through the `icons` mapping

### Image properties

- `keyboardBackground`: stretches to fill the keyboard canvas.
- `keyBackground`: stretches into each key's rounded shape.

Images are downsampled when loaded to limit memory use.

### Icon mapping

The keys in `icons` are the exact labels already present in the selected keyboard layout. Values are glyphs from the font specified by `fonts.icons`. For example:

```json
{
  "icons": {
    "BackSpace": "\\uE000",
    "Enter": "\\uE001"
  }
}
```

Use the actual key labels from your layout. This changes only how the label is drawn; it does not change key actions or layout behavior.

## Example

The example manifest in `examples/themes/aurora` can be imported directly as JSON. To add fonts or images, place them in the pack folders, add their relative paths to the manifest, zip the contents (not the parent folder), and import the resulting `.ukt`.

Theme archives are limited to 64 files and 25 MiB total uncompressed data. Individual files are limited to 10 MiB. Only the manifest, TTF/OTF fonts, and supported image files are accepted.
