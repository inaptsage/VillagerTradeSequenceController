# Minecraft 26.3 sequence findings

## Random sequence manager and persistence

`net.minecraft.world.RandomSequences` extends `SavedData`. Its `get(Identifier, long)` lazily creates or retrieves a `RandomSequence`, returns a dirty-marking `RandomSource` wrapper, and marks the saved data dirty whenever a draw or reseed occurs. Its codec stores `salt`, the world-seed and sequence-ID flags, and a map of sequence IDs to `RandomSequence` values. `RandomSequence.CODEC` stores its generator under `source`.

The generator is `net.minecraft.world.level.levelgen.XoroshiroRandomSource`, a 128-bit Xoroshiro source. The two longs in each `source` state are the generator state words, not an offer-position counter. It has a `consumeCount(int)` method, which loops that many raw generator `nextLong()` state transitions. It is not a jump-ahead operation in logarithmic time, and its count is raw generator transitions, not complete trade results. `RandomSequence.random()` exposes the live source inside Minecraft; the supported manager-facing route for consuming a named sequence is `RandomSequences.get(key, worldSeed)`. That manager returns a dirty-marking wrapper, so calling the random API through it ensures normal saved-data persistence.

Relevant Minecraft source references:

- [RandomSequences (26.3 source)](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/world/randomsequences/)
- [RandomSequence (26.3 source)](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/world/randomsequence/)
- [XoroshiroRandomSource (26.3 source)](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/world/level/levelgen/xoroshirorandomsource/)
- [Xoroshiro128PlusPlus state transition (26.3 source)](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/world/level/levelgen/xoroshiro128plusplus/)
- [ServerLevel saved-data storage (26.3 source)](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/server/level/serverlevel/)

## Trade generation and draw count

`TradeSet` carries its own optional `randomSequence` identifier. `AbstractVillager.addOffersFromTradeSet` builds a `VILLAGER_TRADE` loot context, creates it with that identifier, samples the amount, and calls one of two offer-selection paths. Both paths draw an index from the context random source and call the selected `VillagerTrade.getOffer`. Therefore a complete result can involve multiple RNG operations; the selected trade can draw more values (for example enchanted-book setup), and a trade returning no offer can cause another selection attempt. There is no universal raw-draw count per result.

Relevant source references:

- [TradeSet (26.3 source)](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/world/item/trading/tradeset/)
- [AbstractVillager (26.3 source)](https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/world/entity/npc/villager/abstractvillager/)
- [Official trade-set format](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-1)

The POC's Mixin invoker calls the vanilla generator with a temporary offer list. Repeating that method once per requested result advances the intended named sequence through its ordinary consumption path while leaving villager offers untouched. It avoids editing random-sequence NBT by hand.

## Save-file inspection

The live `random_sequences.dat` in the named world is gzip-compressed NBT, data version 5023, salt 0, with 23 sequence entries. It contains librarian level 1 through level 4, with these stored 128-bit source pairs:

| Sequence | Low state word | High state word |
| --- | ---: | ---: |
| level 1 | 6511198033588282268 | 5865225084288367994 |
| level 2 | -4141207786009012931 | -2673015537592549875 |
| level 3 | -6243085690250780264 | -4159538827780819045 |
| level 4 | 1239998053732504220 | 2022338573182782980 |
| level 5 | absent | absent |

The two named comparison snapshots appeared in the initial directory listing but disappeared from the accessible save folder before parsing. The current live file is readable, but it cannot substitute for a before/after comparison. The handoff's earlier baseline count of 285 entries does not match this live file (23 entries), so the supplied snapshots and live save should be treated as different capture points until rechecked.

## Predictor integration

The predictor was not installed or present as local source in this workspace. The vanilla data format is readable without consuming random values, and `RandomSequences.forAllSequences` enumerates stored sequence objects, but reading the current source words requires encoding a `RandomSequence` with its codec or a targeted accessor. No predictor-specific API or sequence advancement behavior was verified. The POC does not depend on it.
