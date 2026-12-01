# -*- coding: utf-8 -*-
"""Mapeia texturas/UVs em todas as faces do bbmodel, embute PNGs (base64),
valida e gera folha comparativa + preview multi-angulo (rasterizador Pillow)."""
import base64, io, json, math, os, sys, uuid
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_textures as G

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
MODEL = os.path.join(ROOT, 'art_src', 'blockbench', 'ic2_biogas_multiblock_static.bbmodel')
NAMES = G.ORDER
IDX = {n: i for i, n in enumerate(NAMES)}

# eixos UV por face (convencao Java/Blockbench)
UAX = {'north': 0, 'south': 0, 'east': 2, 'west': 2, 'up': 0, 'down': 0}
VAX = {'north': 1, 'south': 1, 'east': 1, 'west': 1, 'up': 2, 'down': 2}
NAX = {'north': 2, 'south': 2, 'east': 0, 'west': 0, 'up': 1, 'down': 1}
AX = {'x': 0, 'y': 1, 'z': 2}


def spec_for(name, face):
    """retorna (textura, modo, eixo_corrida|None)."""
    out_r = face == 'east'; out_l = face == 'west'
    if name.startswith('skid_beam'):
        return ('skid_steel', 'mat', None) if face in ('up', 'down') else ('skid_flange', 'mat', None)
    if name.startswith('skid_port'):
        if (name.endswith('_r') and out_r) or (name.endswith('_l') and out_l):
            return ('port_flange', 'full', None)
        return ('brass', 'mat', None)
    if name == 'engine_upper_v_block':
        return ('engine_gunmetal', 'mat', None)
    if name == 'engine_rear_flywheel_housing':
        return ('flywheel', 'fit', None) if face in ('north', 'south') else ('engine_gunmetal', 'mat', None)
    if name == 'engine_rear_flywheel_top':
        return ('engine_gunmetal', 'mat', None)
    if name.startswith('lower_pipe_main'):
        return ('pipe_end', 'full', None) if face in ('north', 'south') else ('pipe_steel', 'band', 'z')
    if name == 'lower_pipe_elbow_r':
        return ('pipe_steel', 'band', 'y') if face in ('north', 'south', 'east', 'west') else ('pipe_end', 'full', None)
    if name.startswith('fuel_rail'):
        return ('port_flange', 'full', None) if face in ('north', 'south') else ('copper_rail', 'band', 'z')
    if name.startswith('rear_sensor_box'):
        return ('engine_gunmetal', 'mat', None) if face in ('up', 'down') else ('sensor_box', 'fit', None)
    if name.startswith('cyl_head'):
        return ('cyl_fins', 'mat', None)
    if name.startswith('cyl_cap'):
        return ('valve_cover', 'fit', None) if face == 'up' else ('steel_light', 'mat', None)
    if name.startswith('plenum_seg'):
        return ('plenum', 'fit', None) if face == 'up' else ('steel_light', 'mat', None)
    if name == 'filter_manifold_bar':
        return ('port_flange', 'full', None) if face in ('north', 'south') else ('manifold', 'band', 'z')
    if name.startswith('red_filter'):
        return ('filter_cap', 'full', None) if face in ('up', 'down') else ('red_filter', 'full', None)
    if name == 'ic2_ctrl_housing':
        return ('ctrl_panel', 'full', None) if face == 'east' else ('ic2_casing', 'mat', None)
    if name == 'overhead_muffler_box':
        return ('muffler_perf', 'mat', None)
    if name.startswith('overhead_support'):
        return ('skid_steel', 'mat', None)
    if name.startswith('exhaust_outlet_pipe'):
        return ('pipe_end', 'full', None) if face in ('north', 'south') else ('exhaust_heat', 'band', 'z')
    if name == 'turbo_duct_front':
        return ('exhaust_heat', 'mat', None) if face in ('north', 'south') else ('exhaust_heat', 'band', 'z')
    if name == 'turbo_snail_body':
        return ('turbo_volute', 'fit', None) if face in ('north', 'south') else ('cast_alu', 'mat', None)
    if name == 'turbo_inlet_ring':
        return ('turbo_inlet', 'fit', None) if face == 'north' else ('cast_alu', 'mat', None)
    if name.startswith('turbo_impeller'):
        return ('turbo_wheel', 'mat', None)
    if name == 'main_drive_shaft':
        return ('shaft_end', 'full', None) if face in ('north', 'south') else ('shaft', 'band', 'z')
    if name.startswith('coupling_gear'):
        return ('gear_steel', 'full', None)
    if name.startswith('alt_foot'):
        return ('skid_steel', 'mat', None)
    if name == 'alt_barrel_core':
        return ('alt_endbell', 'fit', None) if face in ('north', 'south') else ('alt_casing', 'mat', 'z')
    if name in ('alt_barrel_top', 'alt_barrel_bot'):
        return ('alt_casing', 'mat', None) if face in ('north', 'south') else ('alt_casing', 'mat', 'z')
    if name in ('alt_vent_r', 'alt_vent_l'):
        if (name.endswith('_r') and out_r) or (name.endswith('_l') and out_l):
            return ('alt_vent', 'full', None)
        return ('ic2_casing', 'mat', None)
    if name == 'alt_rear_cap':
        return ('alt_endbell', 'fit', None) if face == 'south' else ('steel_light', 'mat', None)
    if name == 'alt_rear_eu_port':
        return ('eu_port', 'full', None) if face == 'south' else ('ic2_casing', 'mat', None)
    if name.startswith('rotor_core'):
        if face in ('north', 'south'):
            return ('rotor_copper', 'mat', None)
        return ('rotor_copper', 'mat', 'x' if UAX[face] == 0 else 'y')  # espiras perpendiculares a z
    if name == 'junction_main':
        return ('junction_casing', 'full', None)
    if name in ('hv_warning_plate_r', 'hv_warning_plate_l'):
        if (name.endswith('_r') and out_r) or (name.endswith('_l') and out_l):
            return ('hv_warning', 'full', None)
        return ('ic2_casing', 'mat', None)
    if name == 'junction_eu_port':
        return ('eu_port', 'full', None) if face == 'south' else ('ic2_casing', 'mat', None)
    raise KeyError(name)


DEDICATED = {('ic2_ctrl_housing', 'east'), ('alt_vent_r', 'east'), ('alt_vent_l', 'west'), ('alt_rear_eu_port', 'south'),
             ('hv_warning_plate_r', 'east'), ('hv_warning_plate_l', 'west'), ('junction_eu_port', 'south')}


def r4(v):
    return round(v + 0.0, 4)


def face_uv(e, face, mode, run):
    ext = [e['to'][i] - e['from'][i] for i in range(3)]
    fu, fv = ext[UAX[face]], ext[VAX[face]]
    rot = 0
    if run is not None and AX[run] == VAX[face]:
        rot = 90; fu, fv = fv, fu          # textura listrada horizontal -> girar
    if mode == 'full':
        return [0, 0, 16, 16], rot
    if mode == 'band':
        return [0, 0, r4(min(fu, 16)), 16], rot
    if mode == 'fit':
        s = 16 / max(fu, fv); w, h = fu * s, fv * s
        return [r4((16 - w) / 2), r4((16 - h) / 2), r4((16 + w) / 2), r4((16 + h) / 2)], rot
    return [0, 0, r4(min(fu, 16)), r4(min(fv, 16))], rot


def b64(im):
    buf = io.BytesIO(); im.save(buf, 'PNG')
    return 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()


def main():
    for n in NAMES:
        G.T[n].save(os.path.join(HERE, n + '.png'))
    raw = open(MODEL, encoding='utf-8').read()
    d = json.loads(raw)
    geo_before = json.dumps([[e['uuid'], e['name'], e['from'], e['to'], e.get('origin'), e.get('rotation')] for e in d['elements']])
    grp_before = json.dumps([d['groups'], d['outliner']])

    old = {t.get('name'): t.get('uuid') for t in d.get('textures', [])}
    texs = []
    for i, n in enumerate(NAMES):
        texs.append({'name': n + '.png', 'id': str(i), 'uuid': old.get(n + '.png') or str(uuid.uuid5(uuid.NAMESPACE_URL, 'cropmanager/biogas/' + n)),
                     'internal': True, 'width': G.W, 'height': G.W, 'uv_width': 16, 'uv_height': 16,
                     'particle': n == 'engine_gunmetal', 'render_mode': 'default', 'wrap_mode': 'repeat',
                     'source': b64(G.T[n])})
    d['textures'] = texs

    usage = {}
    for e in d['elements']:
        for f, fd in e['faces'].items():
            tex, mode, run = spec_for(e['name'], f)
            if (e['name'], f) in DEDICATED:
                assert fd['uv'] == [0, 0, 16, 16] and mode == 'full', (e['name'], f)
            uv, rot = face_uv(e, f, mode, run)
            fd['uv'] = uv; fd['texture'] = IDX[tex]
            if rot:
                fd['rotation'] = rot
            else:
                fd.pop('rotation', None)
            usage.setdefault(tex, 0); usage[tex] += 1

    # validacao
    assert len(d['elements']) == 97 and len(d['groups']) == 12
    assert geo_before == json.dumps([[e['uuid'], e['name'], e['from'], e['to'], e.get('origin'), e.get('rotation')] for e in d['elements']])
    assert grp_before == json.dumps([d['groups'], d['outliner']])
    nf = 0
    for e in d['elements']:
        assert set(e['faces']) == {'north', 'south', 'east', 'west', 'up', 'down'}, e['name']
        for f, fd in e['faces'].items():
            assert isinstance(fd['texture'], int) and 0 <= fd['texture'] < len(texs)
            assert len(fd['uv']) == 4 and all(0 <= v <= 16 for v in fd['uv'])
            assert fd['uv'][2] > fd['uv'][0] and fd['uv'][3] > fd['uv'][1]
            nf += 1
    unused = [n for n in NAMES if n not in usage]
    with open(MODEL, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(d, fh, indent='\t', ensure_ascii=False)
    json.load(open(MODEL, encoding='utf-8'))
    rep = {'elements': 97, 'groups': 12, 'faces_validated': nf, 'textures': len(texs), 'unused': unused,
           'usage': usage, 'geometry_unchanged': True, 'groups_outliner_unchanged': True}
    json.dump(rep, open(os.path.join(HERE, 'validation.json'), 'w'), indent=2)
    print(json.dumps(rep))
    return d


# ---------------------------------------------------------------- render
SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.62, 'west': 0.62}


def face_corners(e, f):
    """retorna (origem, eixo_s, eixo_t) em 3D: ponto(s,t), s=u (esq->dir), t=v (cima->baixo)."""
    (x0, y0, z0), (x1, y1, z1) = e['from'], e['to']
    if f == 'north': return (x1, y1, z0), (x0 - x1, 0, 0), (0, y0 - y1, 0)
    if f == 'south': return (x0, y1, z1), (x1 - x0, 0, 0), (0, y0 - y1, 0)
    if f == 'east':  return (x1, y1, z1), (0, 0, z0 - z1), (0, y0 - y1, 0)
    if f == 'west':  return (x0, y1, z0), (0, 0, z1 - z0), (0, y0 - y1, 0)
    if f == 'up':    return (x0, y1, z0), (x1 - x0, 0, 0), (0, 0, z1 - z0)
    return (x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1)


def render(d, yaw, pitch, size=520, scale=None):
    texs = [Image.open(io.BytesIO(base64.b64decode(t['source'].split(',')[1]))).convert('RGBA') for t in d['textures']]
    tpx = [t.load() for t in texs]
    cy_, sy_ = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    C = (8, 14, 8)

    def proj(p):
        x, y, z = p[0] - C[0], p[1] - C[1], p[2] - C[2]
        X = x * cy_ - z * sy_; Z1 = x * sy_ + z * cy_
        Y = y * cp - Z1 * sp; D = y * sp + Z1 * cp
        return X, -Y, D
    pts = []
    for e in d['elements']:
        for f in e['faces']:
            o, a, b = face_corners(e, f)
            for s, t in ((0, 0), (1, 0), (0, 1), (1, 1)):
                pts.append(proj([o[i] + s * a[i] + t * b[i] for i in range(3)]))
    mx = max(max(abs(p[0]) for p in pts), max(abs(p[1]) for p in pts))
    k = scale or (size * 0.46 / mx)
    img = Image.new('RGBA', (size, size), (34, 38, 44, 255)); pix = img.load()
    zb = [[-1e9] * size for _ in range(size)]
    view = (sy_ * cp * 0, 0, 0)
    for e in d['elements']:
        for f, fd in e['faces'].items():
            o, a, b = face_corners(e, f)
            P0 = proj(o); PA = proj([o[i] + a[i] for i in range(3)]); PB = proj([o[i] + b[i] for i in range(3)])
            ax, ay, ad = PA[0] - P0[0], PA[1] - P0[1], PA[2] - P0[2]
            bx, by, bd = PB[0] - P0[0], PB[1] - P0[1], PB[2] - P0[2]
            det = ax * by - ay * bx
            if abs(det) < 1e-9:
                continue
            # back-face: normal toward camera? (det sign depends on winding)
            sx0, sy0 = P0[0] * k + size / 2, P0[1] * k + size / 2
            xs = [sx0, sx0 + ax * k, sx0 + bx * k, sx0 + (ax + bx) * k]
            ys = [sy0, sy0 + ay * k, sy0 + by * k, sy0 + (ay + by) * k]
            u0, v0, u1, v1 = fd['uv']; rot = fd.get('rotation', 0)
            tp = tpx[fd['texture']]; tw = texs[fd['texture']].width / 16.0
            sh = SHADE[f]
            for py in range(max(0, int(min(ys))), min(size, int(max(ys)) + 2)):
                for pxl in range(max(0, int(min(xs))), min(size, int(max(xs)) + 2)):
                    qx, qy = (pxl + 0.5 - sx0) / k, (py + 0.5 - sy0) / k
                    s = (qx * by - qy * bx) / det; t = (ax * qy - ay * qx) / det
                    if not (0 <= s <= 1 and 0 <= t <= 1):
                        continue
                    depth = P0[2] + s * ad + t * bd
                    if depth <= zb[py][pxl]:
                        continue
                    if rot == 90:
                        ss, tt = t, 1 - s
                    else:
                        ss, tt = s, t
                    tu = min(int((u0 + ss * (u1 - u0)) * tw), texs[fd['texture']].width - 1)
                    tv = min(int((v0 + tt * (v1 - v0)) * tw), texs[fd['texture']].height - 1)
                    c = tp[tu, tv]
                    zb[py][pxl] = depth
                    pix[pxl, py] = (int(c[0] * sh), int(c[1] * sh), int(c[2] * sh), 255)
    return img


def sheet(d):
    cell, sc = 104, 3
    refs = ['biogas_generator_obj', 'biogas_generator', 'biogas_generator_casing']
    cols = 6; rows = math.ceil(len(NAMES) / cols) + 1
    im = Image.new('RGBA', (cols * cell, rows * cell + 20), (28, 30, 34, 255)); dr = ImageDraw.Draw(im)
    dr.text((6, 4), 'Referencias (src/.../blocks) x Texturas novas biogas-generator (32px, UV16)', fill=(230, 230, 230))
    for i, r in enumerate(refs):
        ri = Image.open(os.path.join(ROOT, 'src/main/resources/assets/cropmanager/textures/blocks', r + '.png')).convert('RGBA')
        ri = ri.resize((96, 96), Image.NEAREST)
        im.paste(ri, (i * cell + 4, 20 + 2)); dr.text((i * cell + 4, 20 + 92), ('ref:' + r)[:17], fill=(255, 220, 120))
    for i, n in enumerate(NAMES):
        x, y = (i % cols) * cell + 4, (i // cols + 1) * cell + 20
        im.paste(G.T[n].resize((32 * sc, 32 * sc), Image.NEAREST), (x, y))
        dr.text((x, y + 88), ('%d %s' % (i, n))[:17], fill=(220, 230, 220))
    return im


if __name__ == '__main__':
    d = main()
    sheet(d).save(os.path.join(HERE, 'texture-sheet.png'))
    views = [(135, 28, 'frente-direita (N/E)'), (-135, 28, 'frente-esquerda (N/W)'), (45, 28, 'tras-direita (S/E)'),
             (-45, 28, 'tras-esquerda (S/W)'), (90, 0, 'lateral direita (E)'), (180, 89, 'topo (frente p/ baixo)')]
    S = 520
    out = Image.new('RGBA', (S * 3, S * 2 + 0), (20, 22, 26, 255)); dr = ImageDraw.Draw(out)
    for i, (yw, pt, lab) in enumerate(views):
        r = render(d, yw, pt, S)
        out.paste(r, ((i % 3) * S, (i // 3) * S))
        dr.text(((i % 3) * S + 8, (i // 3) * S + 6), lab, fill=(240, 240, 200))
    out.save(os.path.join(HERE, 'model-preview.png'))
    render(d, 140, 26, 900).save(os.path.join(HERE, 'model-preview-hero.png'))
    print('ok')
