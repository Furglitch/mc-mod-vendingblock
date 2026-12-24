<h1 align="center"><img src=".github/assets/title.png" alt="Vending Block: Restocked"></img></h1>
<br/>
<div align="center">
  <a href="https://modrinth.com/mod/vending-block-restocked"><img alt="Modrinth Downloads" src="https://img.shields.io/modrinth/dt/vending-block-restocked?style=for-the-badge&logo=modrinth&logoColor=%2300AF5C&label=Modrinth&color=%2300AF5C&cacheSeconds=86400"/></a>
  <a href="https://curseforge.com/minecraft/mc-mods/vending-block-restocked"><img alt="CurseForge Downloads" src="https://img.shields.io/curseforge/dt/1303833?style=for-the-badge&logo=curseforge&logoColor=%23F16436&label=CurseForge&color=%23F16436&cacheSeconds=86400"/></a>
  <a href="https://github.com/Furglitch/mc-mod-vendingblock/issues"><img alt="Issues" src="https://img.shields.io/github/issues/furglitch/mc-mod-vendingblock?style=for-the-badge&label=Issues&color=%232088FF&cacheSeconds=86400"/></a>
</div>

<br/>

A modern revival of Vending Block from back when Minecraft versions were in the single digits! Once again, players have a simple way to trade with each other, even when they're not online!

This mod aims to stay faithful to AUTOMATIC_MAIDEN's (aka [minecreatr](https://www.curseforge.com/members/minecreatr/projects)) original 1.6.4 mod while adding a few modernized quality-of-life features!

**Available for:** Minecraft 1.21.1 (Fabric, NeoForge) and 1.20.1 (Fabric, Forge)<br/>
**Requires:** [Architectury API](https://modrinth.com/mod/architectury-api) and [Cloth Config](https://modrinth.com/mod/cloth-config) (plus [Fabric API](https://modrinth.com/mod/fabric-api) on Fabric)

### Features:
- **Simple Player Trading**: Set up a vendor and you're good to go! No need to meet up with people to trade.
- **Offline Trading**: No need to be online either! Players can use your vendors whenever the world is online.
- **Giveaways and Donations**: Leave the price empty to give items away for free, or leave the product empty to collect donations.
- **Trade Limits**: Cap how many times each player can use your vendor.
- **Transaction Info**: Looking at a vendor shows who owns it, what's for sale and for how much, and whether it's sold out.
- **Endless Customization**: Change the texture of the base to any full block, from vanilla or any other mod!
- **Notifications**: Vendors notify you of sales and when they run out of stock or space (each type can be toggled).
- **Vendor's Ledger**: A book that keeps a history of every sale across all your vendors, including ones made while you were offline.
- **Animations**: Choose how the item on display moves: still, bobbing, spinning, or facing the player.
- **Display Block**: A glass case for showing off your items, with its own customizable base.
- **Protected**: Only you can break your vendors and displays, and neither can be blown up. Vendors also can't be broken by the Wither or the Ender Dragon.

### How to Use:
**Vending Block**
- Place it, then right-click to open it. Only you (or a Vendor's Key holder) can open it; other players who right-click it make a purchase.
- Put the items you're selling in the 3×3 stock grid. Payments are added to the stock grid too, so check back to collect them.
- Set the **product** (top slot) and **price** (bottom slot) by clicking them with an item, or by dragging an item in from JEI/EMI. These slots only hold a copy, so you don't lose the item. Scroll over a slot to change the amount.
- Open the side tab to set a facade (the base's texture) and a per-player trade limit.

**Display Block**
- Right-click with an item to put it on display, or with an empty hand to take it back.
- Sneak and right-click with an empty hand to open its settings, where you can set the base's facade.

**Vendor's Ledger**
- Crafted from a book and an emerald. Right-click to see your sales history. Hover over a sale to see when and where it happened.
- When you log in, you'll be told how many sales came in while you were away.

### Admin Features:
- **Server-Wide Animation**: Set the default display animation for your server! (Players can override this in their client config.)
- **Break Permissions**: Choose who besides the owner can break vendors and displays: nobody, everyone, or players at a chosen permission level.
- **Blacklisting**: Block certain items from being sold, or certain blocks from being used as facades. Entries can be item IDs, IDs with `*` wildcards, or `#tags`.
- **Vendor's Key**: Hold the key in your main hand to open any vendor and use the admin options:
  - ***Owner Changing***: Change the owner of a vending block. (For when a player changes their username, or set it to your server name for a server shop.)
  - ***Infinite Inventory***: Give your vendor an endless stock.
  - ***Payment Discarding***: Don't need the items? Send them to the void.

  The key also opens any Display Block's settings.
- **Remove Key from Creative**: Removes the Vendor's Key from the Creative menu (requires a restart).
- **Ledger Size**: Set how many sales each player's ledger keeps.

> Vanilla spawn protection also applies to vendors: players who aren't operators can't use blocks within the server's `spawn-protection` radius. If a vendor near spawn seems to do nothing, move it further out or set `spawn-protection=0` in `server.properties`.

### Compatibility:
- **JEI/EMI**: Set your products, prices and facades with a simple drag-and-drop from the item list.
- **Jade**: When Jade is installed, transaction info is shown in the Jade overlay instead.
- **Compatible with Shaders**: Tested with *Photon*.
- **Compatible with Resource Packs**: Pulls textures right from the block! Tested with *Bare Bones* and *Bare Metals*.
- **Every Mod**: The facade accepts full blocks from any mod! Tested with *Biomes O' Plenty*.

---

Found a bug or have a suggestion? [Open an issue!](https://github.com/Furglitch/mc-mod-vendingblock/issues)
