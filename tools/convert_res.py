"""One-off 26.2 -> 1.21.1 resource conversion. Run from the project root."""
import json, glob, os, shutil
R = 'src/main/resources'
A = R + '/assets/sandevistan'
M = A + '/models/item'
def load(p): return json.load(open(p, encoding='utf-8-sig'))
def save(p, o): json.dump(o, open(p, 'w', encoding='utf-8', newline='\n'), indent=2, ensure_ascii=False)

assert os.path.isdir(A + '/items'), 'already converted'
redirect = {}
for p in glob.glob(A + '/items/*.json'):
    n = os.path.basename(p)[:-5]
    t = load(p)['model']['model']
    if t != 'sandevistan:item/' + n:
        redirect[n] = t

# mantis_blades.json is shared geometry (a parent), but the item id needs that file name.
shutil.move(M + '/mantis_blades.json', M + '/mantis_blades_geo.json')
for p in glob.glob(M + '/*.json'):
    o = load(p)
    if o.get('parent') == 'sandevistan:item/mantis_blades':
        o['parent'] = 'sandevistan:item/mantis_blades_geo'
        save(p, o)

for n, t in redirect.items():
    save(f'{M}/{n}.json', {'parent': t + '_geo' if t == 'sandevistan:item/mantis_blades' else t})
    print(n, '->', t)
shutil.rmtree(A + '/items')

def ingredient(v):
    if isinstance(v, list): return [ingredient(x) for x in v]
    if isinstance(v, str): return {'tag': v[1:]} if v.startswith('#') else {'item': v}
    return v

for p in glob.glob(R + '/data/sandevistan/recipe/*.json'):
    o = load(p)
    if 'key' in o: o['key'] = {k: ingredient(v) for k, v in o['key'].items()}
    if 'ingredients' in o: o['ingredients'] = [ingredient(v) for v in o['ingredients']]
    for k in ('ingredient', 'base', 'addition', 'template'):
        if k in o: o[k] = ingredient(o[k])
    save(p, o)

# Core shader for 1.21.1: plain uniforms instead of a uniform block.
S = A + '/shaders/core'
src = open(S + '/lens.fsh', encoding='utf-8').read().replace('#version 330', '#version 150')
start = src.index('layout(std140)'); end = src.index('};', start) + 2
src = src[:start] + 'uniform vec4 Hole;\nuniform vec4 Ring;\nuniform vec4 Misc;' + src[end:]
open(S + '/lens.fsh', 'w', encoding='utf-8', newline='\n').write(src)
open(S + '/lens.vsh', 'w', newline='\n').write('''#version 150

in vec3 Position;

out vec2 texCoord;

// Full-screen quad with Position already in clip space (-1..1).
void main() {
    texCoord = Position.xy * 0.5 + 0.5;
    gl_Position = vec4(Position.xy, 0.0, 1.0);
}
''')
save(S + '/lens.json', {
    'vertex': 'sandevistan:lens', 'fragment': 'sandevistan:lens',
    'samplers': [{'name': 'InSampler'}],
    'uniforms': [{'name': n, 'type': 'float', 'count': 4, 'values': [0, 0, 0, 0]} for n in ('Hole', 'Ring', 'Misc')]})
