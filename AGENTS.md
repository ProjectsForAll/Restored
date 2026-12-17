> **Note:** This file was written specifically for Claude (Claude Code), so
> some wording may not fit other agents exactly — e.g. Claude-specific tool
> names, skills, or features. Interpret those in terms of your own equivalents.
>
> The master copy of the global rules these instructions build on lives at
> `{USER HOME}/.claude/CLAUDE.md` (e.g. `C:\Users\<user>\.claude\CLAUDE.md`).
> Read it as well; rules there apply unless this file overrides them.
# AGENTS.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Restored is a Minecraft Bukkit/Paper plugin that implements single-chest storage networks. Each network is one chest block with database-backed item storage, role-based permissions, and GUI management. Supports Folia.

## Build Commands

```bash
# Build the shadow JAR (outputs to target/Restored-0.0.1.jar)
./gradlew shadowJar

# Clean build
./gradlew clean shadowJar
```

No tests exist in this project. There is no CI/CD pipeline.

## Architecture

**Entry point:** `Restored.java` extends `BetterPlugin` (from BukkitOfUtils library). Initialization order in `onBaseEnabled()`: config → database → load networks → listeners → commands → recipes → save timer.

**Package:** `gg.drak.restored`

### Core Concepts

- **Network** — A single chest block identified by UUID, owned by the placing player. Stores items in-memory (`StoredStack` map keyed by serialized item NBT). Capacity = `64 * (1 + upgradeCount)`.
- **NetworkManager** — Runtime cache by UUID and by location key `world:x:y:z`. Loads all networks on enable.
- **NetworkRole** — Per-player access: `BLOCKED`, `READ_ONLY`, `MEMBER`, `ADMIN`. Owner always has full access.
- **Items** (`items/`) — Custom tagged items: Network Core, Network Chest, Network Component, Network Upgrade. Tags via BukkitOfUtils `ItemUtils.setTag/getTag`.
- **GUI** (`gui/`) — Extends BOU 1.19.0 shell GUIs (`host.plas.bou.gui`); Restored adapter adds click/drag/close via `GuiListener`. No Obliviate/ScreenInstance. SignGUI for player search.

### Database Layer (`database/`)

- `MainOperator` — DAO wiring, `loadAllNetworks()`, `saveNetwork()`, `deleteNetwork()`
- Tables: `Networks`, `NetworkItems`, `NetworkPermissions`, `NetworkOpenStats`
- `DatabaseMiddleware` — Network cache + async batched operation queue
- `Statements` — SQL templates for MySQL and SQLite
- Config in `DatabaseConfig` — supports switching between SQLite and MySQL

### Key Patterns

- **Singleton:** `Restored.getInstance()` for plugin access; static getters on `Restored` for managers
- **Lombok throughout:** `@Getter`/`@Setter` on data classes
- **Concurrent collections:** `ConcurrentHashMap` for network items, roles, open stats
- **DAO pattern:** `NetworkDAO`, `NetworkItemDAO`, `NetworkPermissionDAO`, `NetworkOpenStatsDAO`
- **Item persistence:** `PersistedItemCodec` + BukkitOfUtils `ItemData.serialize/deserialize`

### Item Models (Nexo)

- `src/main/nexo-pack/` is a resource pack with textures from Refined Storage 2 (MIT, licence
  included). Gradle zips it into the jar as `nexo/Restored.zip`; `NexoPack` copies it to
  `plugins/Nexo/pack/external_packs/` on enable, and Nexo merges it into the pack it serves.
- `ItemModels` sets `item_model` to `restored:<type tag>`. A new item type needs
  `assets/restored/items/<type tag>.json` (`NexoPackTest` checks this).
- The model is part of item identity, so `ItemModels.apply` also runs on existing items:
  `ItemLoreGuardListener` (inventories) and `PersistedItemCodec` (stored payloads).
- Off without Nexo or with `nexo-item-models: false`; items then keep their vanilla look.
- A model may not mix textures from `item/` and `block/` (separate atlases); use a composite.

### Event Flow

`MainListener` handles chest place/break/interact. `GuiListener` delegates clicks/drags to `AbstractInventoryGui` implementations.

### Timed Tasks

`NetworkSaveTimer` runs every 1200 ticks (1 minute) to persist dirty networks.

## Dependencies

- **BukkitOfUtils** (`gg.drak:BukkitOfUtils:1.19.0`) — base plugin class, config, database connectors, item serialization, OpenDonut-style shell GUIs (`host.plas.bou.gui`) (compileOnly)
- **SignGUI** (`de.rapha149.signgui:signgui:2.5.4`) — shadowed to `gg.drak.restored.libs.signgui`
- **Folia API** (`dev.folia:folia-api:1.21.5-R0.1-SNAPSHOT`) — Folia-compatible scheduling (compileOnly)
- **PlaceholderAPI** (`me.clip:placeholderapi:2.11.7`) — optional integration (compileOnly)
- **Soft depends:** Nexo, ItemsAdder, MythicMobs, MythicItems — via `CustomItemBridge`

## Commits

- **Co-author trailer check:** done 2026-12-16; no Claude co-author trailers
  remain in past commits. Skip this check.
