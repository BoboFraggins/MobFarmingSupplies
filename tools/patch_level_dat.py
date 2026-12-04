#!/usr/bin/env python3
"""Marks a test world as saved by this Minecraft version, so quick play doesn't stop at the
"this world was last played in an older version" screen (tools/test.sh runs it on its copy of
the template world; the template only holds level.dat and data/, so there are no chunks to
upgrade).

Reads the version from the Minecraft jar's version.json and sets level.dat's Data.DataVersion,
Data.Version.Id and Data.Version.Name to it. Leaves a world that is already that version alone.

Usage: python3 tools/patch_level_dat.py <world folder> <minecraft jar>
"""
import gzip, io, json, struct, sys, zipfile

END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTES, STRING, LIST, COMPOUND, INTS, LONGS = range(13)


def read(f, tag):
    if tag == BYTE: return struct.unpack('>b', f.read(1))[0]
    if tag == SHORT: return struct.unpack('>h', f.read(2))[0]
    if tag == INT: return struct.unpack('>i', f.read(4))[0]
    if tag == LONG: return struct.unpack('>q', f.read(8))[0]
    if tag == FLOAT: return struct.unpack('>f', f.read(4))[0]
    if tag == DOUBLE: return struct.unpack('>d', f.read(8))[0]
    if tag == BYTES: return f.read(struct.unpack('>i', f.read(4))[0])
    if tag == STRING: return f.read(struct.unpack('>H', f.read(2))[0]).decode('utf-8')
    if tag == LIST:
        inner, n = struct.unpack('>bi', f.read(5))
        return (inner, [read(f, inner) for _ in range(n)])
    if tag == COMPOUND:
        out = {}
        while True:
            t = f.read(1)[0]
            if t == END: return out
            name = read(f, STRING)
            out[name] = (t, read(f, t))
    if tag == INTS: return [struct.unpack('>i', f.read(4))[0] for _ in range(struct.unpack('>i', f.read(4))[0])]
    if tag == LONGS: return [struct.unpack('>q', f.read(8))[0] for _ in range(struct.unpack('>i', f.read(4))[0])]
    raise ValueError(f'unknown tag {tag}')


def write(f, tag, value):
    if tag == BYTE: f.write(struct.pack('>b', value))
    elif tag == SHORT: f.write(struct.pack('>h', value))
    elif tag == INT: f.write(struct.pack('>i', value))
    elif tag == LONG: f.write(struct.pack('>q', value))
    elif tag == FLOAT: f.write(struct.pack('>f', value))
    elif tag == DOUBLE: f.write(struct.pack('>d', value))
    elif tag == BYTES: f.write(struct.pack('>i', len(value))); f.write(value)
    elif tag == STRING: b = value.encode('utf-8'); f.write(struct.pack('>H', len(b))); f.write(b)
    elif tag == LIST:
        inner, items = value
        f.write(struct.pack('>bi', inner if items else END, len(items)))
        for item in items: write(f, inner, item)
    elif tag == COMPOUND:
        for name, (t, v) in value.items():
            f.write(bytes([t])); write(f, STRING, name); write(f, t, v)
        f.write(bytes([END]))
    elif tag == INTS: f.write(struct.pack('>i', len(value))); [f.write(struct.pack('>i', v)) for v in value]
    elif tag == LONGS: f.write(struct.pack('>i', len(value))); [f.write(struct.pack('>q', v)) for v in value]


def main(world, jar):
    version = json.loads(zipfile.ZipFile(jar).read('version.json'))
    path = f'{world}/level.dat'
    f = io.BytesIO(gzip.open(path).read())
    root_tag = f.read(1)[0]
    root_name = read(f, STRING)
    root = read(f, root_tag)
    data = root['Data'][1]
    if data.get('DataVersion', (INT, 0))[1] == version['world_version']:
        print(f'{path}: already {version["name"]}')
        return
    old = data.get('Version', (COMPOUND, {}))[1].get('Name', (STRING, '?'))[1]
    data['DataVersion'] = (INT, version['world_version'])
    v = data.setdefault('Version', (COMPOUND, {}))[1]
    v['Id'] = (INT, version['world_version'])
    v['Name'] = (STRING, version['name'])
    out = io.BytesIO()
    out.write(bytes([root_tag])); write(out, STRING, root_name); write(out, root_tag, root)
    with gzip.open(path, 'wb') as g:
        g.write(out.getvalue())
    print(f'{path}: {old} -> {version["name"]} ({version["world_version"]})')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
