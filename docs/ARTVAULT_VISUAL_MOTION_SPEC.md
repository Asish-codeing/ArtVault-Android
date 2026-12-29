# ArtVault visual system and motion specification

## Brand direction
Use a cinematic dark interface with **no purple or violet accents**.

### Color tokens
| Token | Hex | Usage |
|---|---|---|
| Obsidian | `#08080C` | App background |
| Cinematic charcoal | `#14141E` | Main surfaces and panels |
| Surface | `#1C1C28` | Cards and elevated controls |
| Border | `#2A2A38` | Subtle outlines and dividers |
| Cyber cyan | `#00F0FF` | Primary actions, Explore, XP and active states |
| Electric violet | Removed | Do not use |
| Sunset amber | `#FF5E3A` | Challenges, rewards and achievement emphasis |
| Soft white | `#F4F4F5` | Primary text |
| Muted grey | `#9999A2` | Secondary text |

Premium and AI surfaces should use restrained cyan highlights and charcoal glass surfaces, not purple.

## Motion language
- Default transition: 350 ms, cubic-bezier(0.25, 1, 0.5, 1).
- Spring feedback: cubic-bezier(0.3, 1.2, 0.4, 1), used sparingly for taps and small cards.
- Staggered entrances: 40 ms between sibling items.
- Like interaction: brief scale-up, then settle; optional small cyan particle burst.
- XP claim: amber spark/particle burst, then a clear progress update.
- Manga Studio expansion: smooth spring panel transition; drawing input must never wait for decorative animation.
- Team Chat: channel indicator slides/fades smoothly; message arrival uses a short fade/vertical movement.
- Splash: ink-stroke reveal into the ArtVault crest with a subtle smoke/blur finish.

## Performance and accessibility
- Keep drawing canvas gestures and pointer input at the highest interaction priority.
- Avoid continuous expensive blur, large particle systems, and long-running animations.
- Respect Android animator duration scale and reduced-motion preferences where practical.
- Maintain readable contrast and do not communicate state by color alone.
