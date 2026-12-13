# My TV — Pure Ambient / design direction
13.12.2026. Target: Apple TV/tvOS quality of focus, hierarchy and motion, not a literal clone or Apple branding. Classic/Cinematic Glass remains available. Pure Ambient is opt-in during validation.
## First implementation
Centered clock and date, compact top status row, optional primary Tricolor action (off by default; enable in Home design settings, requires configured HDMI input), existing bottom app dock, restrained backgrounds/focus; no new dependencies. Preserve app order, VPN/HDMI settings and backup. Existing RTL header falls back to Classic until specifically tested. Watch Next remains available if enabled.
## Future work
- Refine spacing, contrast, responsive TV dimensions, focus restoration and reduced motion; verify actual TCL screenshots at 720p/1080p/4K and 12/24h.
- Consistent typography and rounded focus surfaces, restrained 4–6% motion, short transitions without expensive realtime blur; Eco fallback.
- Ambient gallery with licensed media and preview; cameras, remote editor, VPN Guard, Connect, performance screens share design tokens. No placeholder tiles for unimplemented features.
- Group settings by module; preserve existing actions and provide preview and reset. Optional colors from wallpaper, accessible contrast, adjustable interface scale.
- Do not copy Apple artwork, fonts or logos. No changes to HDMI switching, accessibility intercept or signing.
## Acceptance
Compare Classic vs Pure Ambient, D-pad paths status→primary TV→dock and back, no configured HDMI, missing port, resume after HDMI, clock invalid at boot, large text, narrow/short displays, fallback RTL, backup and old settings migration. Existing tests plus lint and build; hardware verification required before making it default.

The Pure Ambient shortcut preference affects appearance only; existing HDMI startup, remote assignments, source menu and Quick Control remain independent. Export/import includes the shortcut flag. Test both enabled and hidden states and verify D-pad navigation without the shortcut.
