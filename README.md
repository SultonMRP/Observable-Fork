# Observable (unofficial NeoForge 26.1.2 fork)

Unofficial [GitHub fork](https://github.com/SultonMRP/Observable-Fork) of **tasgon**'s Observable for **Minecraft 26.1.2 NeoForge**. This does not replace the original project.

Original author and canonical repo: [tasgon/observable](https://github.com/tasgon/observable)  
This fork: [SultonMRP/Observable-Fork](https://github.com/SultonMRP/Observable-Fork) (forked from tasgon/observable)

This keeps the same mod id (`observable`): TPS profiling for entities, block entities, scheduled blocks and fluids, in-world overlay, profile screen, and `/observable` commands.

**Server-side, client optional.** The dedicated server jar is enough for `/observable run` and the website report. Overlay, in-game report window, and Visit are client extras — players without the client mod only get the website link.

26.1 overlay, mixins, and networking follow Polypheides' open PRs on the original repo. This fork pins **NeoForge 26.1.2.130**, **Architectury API 20.2.19**, and **Kotlin for Forge 6.6.0** (ATM11).

If you are tasgon merging 26.1.2 back upstream, read **[changelog.txt](changelog.txt)** — full code-change notes, API maps, and file list.

## Required mods

- [Architectury API](https://modrinth.com/mod/architectury-api) 20.2.19+
- [Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge) 6.6.0+

## How to use

Bind **Open Profiler Menu** under Controls (default U), or run `/observable` as an operator.

- **Profile TPS** in the menu (scroll the duration, optional sampler).
- Overlay keybind toggles heat boxes and µs/t labels (through walls).
- Cycle cubes / wireframe with the render-mode keybind (unbound by default).

## Slash

`/observable` — help  
`/observable run <seconds>` — start a TPS profile  
`/observable report` — open the in-game report window (client mod required)  
`/observable tp <dim> entity <id>` — teleport to a profiled entity  
`/observable tp <dim> position <x> <y> <z>` — teleport to a profiled position  
`/observable config` — dump server settings  
`/observable allow <player>` / `/observable deny <player>`  
`/observable set <field> <value>`  
`/observable tp <dim> entity <id>` / `/observable tp <dim> position <pos>`  
`/observable reset`

**Minecraft 26.1.2 NeoForge.** Needs Architectury and Kotlin for Forge. Fabric module is in the tree; the ATM11 jar is NeoForge.

## Credits

- **tasgon** — original Observable. Source, issues, and upstream releases: https://github.com/tasgon/observable
- Polypheides — 26.1 overlay, profiler mixins, networking, and i18n PRs on that repo
- Lucko's [spark-mappings](https://github.com/lucko/spark-mappings) for sampler deobfuscation
- SultonMRP, Cursor Grok — this 26.1.2.130 NeoForge fork

## License

**Mozilla Public License 2.0**, same as tasgon's original. Source of this fork: https://github.com/SultonMRP/Observable-Fork  
See `LICENSE` and `NOTICE.txt`. Do not upload this jar to tasgon's CurseForge project (509575).
