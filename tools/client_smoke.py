#!/usr/bin/env python3
"""Writes the DevCommands script for the client smoke test (see tools/test.sh).

The script, run by the dev client in a copy of a test world, first checks the mod's key mappings
(CHECKKEYS: every "key.mobfarmingsupplies.*" name in the language file must be in the Controls
screen), then builds a showcase on a stone platform high in the sky (so any world will do) and
photographs it:
  * every block of the mod, placed from its item the way a player places it (rows from z=100);
  * every item of the mod in an item frame (walls at z=121 and z=141), which renders each item's
    model or item renderer (tank fluids, hopper side grids, mob heads);
  * every screen, opened by clicking its block.
Screenshots land in <run>/screenshots/smoke_*.png. The game log is checked separately
(tools/check_client_log.py).

Usage: python3 tools/client_smoke.py <output commands file> [<screens file>]
The screens file lists the blocks that open a screen, one per line (the game tests find them);
without it no screens are photographed.
"""
import json, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, 'common/src/main/resources/assets/mobfarmingsupplies')
MOD = 'mobfarmingsupplies'

# Blocks placed with /setblock: their items only place while sneaking, which the script can't do.
SETBLOCK = {'picnic_basket'}

Y = 200          # the platform's top: blocks stand at y=200 on the floor at 199
BLOCK_Z = 100    # first row of blocks
PER_ROW = 10
SPACING = 3
X0 = 100


def lang():
    return json.load(open(os.path.join(ASSETS, 'lang/en_us.json')))


def ids():
    names = lang()
    items = sorted(f[:-5] for f in os.listdir(os.path.join(ROOT, 'common/src/main/resources/assets', MOD, 'items'))
                   if f.endswith('.json'))
    items = [i for i in items if f'item.{MOD}.{i}' in names or f'block.{MOD}.{i}' in names]
    states = {f[:-5] for f in os.listdir(os.path.join(ASSETS, 'blockstates'))}
    blocks = [i for i in items if i in states and f'block.{MOD}.{i}' in names]
    return blocks, items


def key_names():
    """Every key mapping the language file names: the ones the Controls screen must list."""
    return sorted(k for k in lang() if k.startswith(f'key.{MOD}.'))


def main(out_path, screens_path=None):
    blocks, items = ids()
    screens = []
    if screens_path and os.path.exists(screens_path):
        screens = sorted({l.strip() for l in open(screens_path) if l.strip()})
    out = []
    add = out.append
    add('CHECKKEYS ' + ' '.join(key_names()))
    for line in ['gamemode creative @s', 'gamerule send_command_feedback false', 'time set noon',
                 'gamerule advance_time false', 'gamerule spawn_mobs false', 'gamerule advance_weather false',
                 'weather clear',
                 # Go there first so the chunks load, then build the platform.
                 f'tp @s {X0} {Y + 1} {BLOCK_Z - 10} 0 30', 'WAIT 60',
                 'kill @e[type=!player]',
                 f'fill {X0 - 5} {Y - 1} {BLOCK_Z - 15} {X0 + PER_ROW * SPACING + 5} {Y - 1} {BLOCK_Z + 45} smooth_stone',
                 f'fill {X0 - 5} {Y} {BLOCK_Z - 15} {X0 + PER_ROW * SPACING + 5} {Y + 10} {BLOCK_Z + 15} air',
                 f'fill {X0 - 5} {Y} {BLOCK_Z + 16} {X0 + PER_ROW * SPACING + 5} {Y + 10} {BLOCK_Z + 45} air']:
        add(line)

    # Blocks, placed from their items by the player standing 3 blocks north, facing south.
    where = {}
    for n, block in enumerate(blocks):
        x = X0 + (n % PER_ROW) * SPACING
        z = BLOCK_Z + (n // PER_ROW) * 4
        where[block] = (x, z)
        add(f'tp @s {x} {Y + 1} {z - 3} 0 30')
        if block in SETBLOCK:
            add(f'setblock {x} {Y} {z} {MOD}:{block}')
            continue
        add(f'item replace entity @s weapon.mainhand with {MOD}:{block}')
        add(f'USEON {x} {Y - 1} {z}')
        add('CLOSE')  # in case using the item opened something instead of placing
    add('item replace entity @s weapon.mainhand with minecraft:air')
    add('HIDEGUI on')
    add('WAIT 40')
    rows = (len(blocks) + PER_ROW - 1) // PER_ROW
    for row in range(rows):
        z = BLOCK_Z + row * 4
        for half, x in enumerate([X0 + 6, X0 + 21]):
            add(f'tp @s {x} {Y + 3} {z - 7} 0 20')
            add('WAIT 20')
            add(f'SCREENSHOT smoke_blocks_row{row}_{half}')

    # Items in item frames on stone walls, 16 across and up to 6 high per wall.
    walls = [BLOCK_Z + 21, BLOCK_Z + 41]
    per_wall = 16 * 6
    for w, wall_z in enumerate(walls):
        add(f'fill {X0} {Y} {wall_z} {X0 + 15} {Y + 5} {wall_z} stone')
    for n, item in enumerate(items[:per_wall * len(walls)]):
        wall_z = walls[n // per_wall]
        k = n % per_wall
        x, y = X0 + k % 16, Y + 5 - k // 16
        # block_pos is where the frame hangs, and Pos puts it there while it loads: 26.x logs an
        # error for a frame whose block_pos is missing or far from where it is.
        add(f'summon item_frame {x} {y} {wall_z - 1} {{Facing:2b,Fixed:1b,Invulnerable:1b,'
            f'Pos:[{x}.5d,{y}.5d,{wall_z - 1}.5d],block_pos:[I;{x},{y},{wall_z - 1}],'
            f'Item:{{id:"{MOD}:{item}",count:1}}}}')
    add('WAIT 40')
    for w, wall_z in enumerate(walls):
        if w * per_wall >= len(items):
            break
        for half, x in enumerate([X0 + 4, X0 + 11]):
            add(f'tp @s {x}.5 {Y + 1.4} {wall_z - 8} 0 -2')
            add('WAIT 20')
            add(f'SCREENSHOT smoke_items_wall{w}_{half}')

    # Screens.
    add('HIDEGUI off')
    shown = [b for b in screens if b in where]
    for block in shown:
        x, z = where[block]
        add(f'tp @s {x} {Y + 1} {z - 2} 0 40')
        add('WAIT 5')
        add(f'USEBLOCK {x} {Y} {z}')
        add('WAIT 15')
        add(f'SCREENSHOT smoke_screen_{block}')
        add('CLOSE')
        add('WAIT 5')

    with open(out_path, 'w') as f:
        f.write('\n'.join(out) + '\n')
    print(f'{len(blocks)} blocks, {len(items)} items, {len(shown)} screens, {len(key_names())} keys')


if __name__ == '__main__':
    main(*sys.argv[1:3])
