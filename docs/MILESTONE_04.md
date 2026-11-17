# Milestone 04 — Third-person world foundation

Implemented:
- Main menu with a start action.
- Third-person perspective camera with drag-to-orbit and scroll/pinch-style zoom input.
- Deterministic procedural terrain chunks around the player.
- Chunk retention limited to the configured view radius; distant chunks are removed.
- Shared primitive models per world to reduce allocations and draw-call setup.
- Android back / Escape returns to the menu.

Scope note:
- Character locomotion, collision response, interaction prompts, and touch movement controls belong to milestone 05.
- The current character and environment are placeholder geometry. Production art assets are not yet included.

The world is generated locally and does not require a network connection.
