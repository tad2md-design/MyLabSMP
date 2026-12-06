# Ore system, Mini Ore Robot and performance notes

## Cookie Shop prices

The Cookie Shop includes these one-time purchases:

| Item | Price |
|---|---:|
| Mini Ore Robot | 800 Cookies |
| Coal Generator | 100 Cookies |
| Iron Generator | 250 Cookies |
| Gold Generator | 500 Cookies |
| Diamond Generator | 1,000 Cookies |
| Emerald Generator | 1,500 Cookies |
| Ancient Debris Generator | 2,500 Cookies |
| Nether Quartz Generator | 350 Cookies |
| Nether Gold Generator | 600 Cookies |

The Mini Ore Robot item is reusable. Right-click while holding it to summon or replace your small blue armor-stand robot. The robot follows its owner. Keep it within 10 blocks of a generator.

Place a generator block from the Cookie Shop. Left-click that placed generator while your robot is nearby. The robot produces one resource and has a 3-second cooldown. Breaking a generator returns its custom generator item.

## Natural ore regeneration

Natural ore blocks and Ancient Debris broken by players in the Overworld and Nether are scheduled to return after five minutes. The original block data is saved, including deepslate variants. A block is restored only if its chunk is loaded and the position is still air; player-placed blocks are never overwritten. Pending restores are saved across restarts.

The End is locked by default. Portal travel into the End is cancelled while `end-unlocked: false` in `config.yml`. End ores and End Diamonds are not implemented yet.

## Performance

Use `/performance` to see online players, loaded chunks, loaded entities and (when Paper exposes it) the one-minute TPS reading.

This command is a diagnostic, not an FPS booster. A server plugin cannot directly increase the FPS rendered by each player's computer. For client FPS, players should lower render distance, particles and graphics settings. For server TPS, use Paper's server configuration to tune view-distance and simulation-distance after measuring the server's actual load.

The robot uses one small armor stand per owner, no particle trail and a one-second follow update. Ore restoration checks every five seconds and does not force-load chunks.
