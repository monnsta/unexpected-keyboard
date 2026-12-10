# Theme packs

Unexpected Keyboard theme packs change the keyboard's appearance without changing its layout. Layouts remain in the existing layout system; theme packs control colors, shape, typography, icons, and optional textures.

## Import and manage packs

Open Settings and use the **Custom themes** section.

- **Appearance pack** selects an imported theme or returns to the built-in theme.
- **Import a theme pack** accepts a `.ukt` archive or a standalone `theme.json`.
- **Export selected theme** creates a portable `.ukt` archive containing the manifest and its referenced assets.
- **Remove selected theme** deletes the imported pack from this device.

A theme is applied after selecting it. The keyboard service reloads its view when the selected pack changes.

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
| `fonts` | Optional paths for custom typefaces. |
| `images` | Optional paths for keyboard and key textures. |
| `icons` | Optional mapping from the key's existing label to a glyph in the icon font. |
| `lightNavigationBar` | Optional boolean controlling dark navigation-bar icons. |

### Color properties

All colors are optional. Missing values fall back to the selected built-in theme.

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

### Shape properties

Values are dp and must be between 0 and 32:

- `borderRadiusDp`
- `borderWidthDp`
- `pressedBorderWidthDp`
- `actionBorderWidthDp`
- `spacebarBorderWidthDp`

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
