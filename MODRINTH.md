# 🛡️ Mushoku Guild

**Mushoku Guild** is an immersive Adventurer's Guild addon for Minecraft 1.21.1 (NeoForge & Fabric), inspired by the rich guild mechanics of ***Mushoku Tensei: Jobless Reincarnation***.

Featuring procedural Guild Hall architecture in settlements, mana-bonded Adventurer Cards, a physical bounty board with tearable notices, canonical ranks from `F` to `SS`, cooperative adventuring parties, and debt discipline mechanics!

---

## 🏛️ Key Features

### 1. Village Guild Halls
- Automatically injects procedural **Guild Hall** structures into all vanilla village variants (Plains, Desert, Savanna, Taiga, Snowy).
- Features an authentic reception counter staffed by **Mira the Receptionist**, alongside an unbreakable **Quest Board**.

### 2. Blood & Mana Imprinted Adventurer Card
- Register at the Guild by offering a single drop of blood and imprinting your personal mana into an **Adventurer Card**.
- **Anti-Theft Protection**: Blood-bound to its original owner — other players cannot open or peek into your registered card!
- Track your official adventurer rank, total completed contracts, combat stats, and requirements for promotion.

### 3. Dynamic Quest Board & Physical Notices
- The Guild Board periodically posts procedural contracts tailored to surrounding biomes and threats.
- **Tear Physical Notices**: Walk up to the board and tear notices directly into your inventory as items (`QuestNoticeItem`) before presenting them to Mira for authorization.
- **Lore-Accurate Rank Hierarchy**:
  - **F**: Novice gathering, herbalism, village chores.
  - **E – D**: Extermination of pests and minor beasts.
  - **C – B**: Seasoned hunts against dangerous creatures.
  - **A**: Elite labyrinth expeditions, scouting perilous lands.
  - **S & SS**: Calamity-tier national threats and legendary triumphs.
- **Eligibility Rule**: Adventurers may take contracts strictly within `[Current Rank - 1, Current Rank, Current Rank + 1]`.

### 4. Adventuring Parties (Teams)
- Form parties with fellow adventurers.
- The party's effective rank elevates to matches its **strongest member**, allowing veterans to escort and mentor newcomers into high-tier hunts!
- Real-time shared progression on contract objectives for nearby teammates.

### 5. Guild HUD & Failure Penalties
- **On-Screen Tracker**: Sleek left-aligned HUD displaying active objectives, progress bars, countdown timer, and failure penalty warnings.
- **Guild Debt & Fines**: Abandoning contracts or failing before the time expires incurs financial penalties, accumulating debt on your adventurer record.

### 6. Seamless Economic Integration
- Fully integrated with **Mushoku Currency**: Bounties payout in regional minted coins instead of generic emeralds, with full banking and currency exchange services available at the desk.

---

## ⌨️ Commands

- `/guild rank get [player]` — View an adventurer's current rank.
- `/guild rank set <player> <rank>` — (Admin) Set adventurer rank (`F` through `SS`).
- `/guild debt get [player]` — Check outstanding debt.
- `/guild debt set <player> <amount>` — (Admin) Modify debt balance.
- `/guild debt clear <player>` — Clear all debts.
- `/guild spawn_hall` — (Admin) Spawn a Guild Hall at your current location.

---

## 📦 Requirements & Compatibility

| Platform | Loader | Minecraft | Dependencies |
| :--- | :--- | :--- | :--- |
| **NeoForge** | NeoForge 21.1+ | `1.21.1` | [Architectury API](https://modrinth.com/mod/architectury-api), [Mushoku Dialogue](https://modrinth.com/mod/mushoku-dialogue) |
| **Fabric** | Fabric Loader 0.16+ | `1.21.1` | [Fabric API](https://modrinth.com/mod/fabric-api), [Architectury API](https://modrinth.com/mod/architectury-api), [Mushoku Dialogue](https://modrinth.com/mod/mushoku-dialogue) |

*Optional Integrations:*
- **[Mushoku Currency](https://modrinth.com/mod/mushoku-currency)**: Enables regional coin payouts and currency exchange at the receptionist.
- **MushokuCraft**: Hardcore magic & RPG systems.

---

## 📜 License

Distributed under the **Fair Community & AI License (FCAIL v1.7)**. See the [LICENSE](https://github.com/XxRaay/Mushoku-Guild/blob/master/LICENSE) file or visit [FCAIL on GitHub](https://github.com/XxRaay/FCAIL) for details.
