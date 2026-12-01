// Usage: node scripts/asset_gen/export_industrial_mixer.js <animated.bbmodel>
const fs = require('fs');
const path = require('path');
const model = JSON.parse(fs.readFileSync(process.argv[2], 'utf8'));
const root = path.resolve(__dirname, '../../src/main/resources/assets/cropmanager/models/block');
const parts = new Map(['body', 'bowl', 'spiral_hook', 'lid_guard', 'head_housing'].map(name => [name, []]));
const elements = new Map(model.elements.map(element => [element.uuid, element]));
const faces = {
  north: [1, 0, 3, 2], south: [4, 5, 6, 7], east: [5, 1, 2, 6],
  west: [0, 4, 7, 3], up: [7, 6, 2, 3], down: [0, 1, 5, 4]
};

function assign(group, part) {
  if (!group.visibility && group.visibility !== undefined) return;
  const target = parts.has(group.name) ? group.name : part;
  for (const child of group.children) {
    if (typeof child === 'string') {
      const element = elements.get(child);
      if (element && element.visibility !== false) parts.get(target).push(element);
    } else assign(child, target);
  }
}

function rotate(point, element) {
  if (!element.rotation) return point;
  const origin = element.origin;
  let [x, y, z] = point.map((coordinate, i) => coordinate - origin[i]);
  const [rx, ry, rz] = element.rotation.map(angle => angle * Math.PI / 180);
  [y, z] = [y * Math.cos(rx) - z * Math.sin(rx), y * Math.sin(rx) + z * Math.cos(rx)];
  [x, z] = [x * Math.cos(ry) + z * Math.sin(ry), z * Math.cos(ry) - x * Math.sin(ry)];
  [x, y] = [x * Math.cos(rz) - y * Math.sin(rz), x * Math.sin(rz) + y * Math.cos(rz)];
  return [x + origin[0], y + origin[1], z + origin[2]];
}

assign(model.outliner[0], 'body');
const assigned = [...parts.values()].flat();
if (new Set(assigned).size !== model.elements.length || assigned.length !== model.elements.length)
  throw new Error('Each element must belong to exactly one exported part');
for (const [part, cubes] of parts) {
  if (!cubes.length) throw new Error(`Empty part: ${part}`);
  const lines = ['# Exported from the Industrial Mixer Blockbench source', 'usemtl mixer'];
  let vertex = 0, uv = 0;
  for (const cube of cubes) {
    const [x, y, z] = cube.from, [X, Y, Z] = cube.to;
    const corners = [[x,y,z],[X,y,z],[X,Y,z],[x,Y,z],[x,y,Z],[X,y,Z],[X,Y,Z],[x,Y,Z]];
    for (const point of corners)
      lines.push('v ' + rotate(point, cube).map(n => (n / 16).toFixed(6)).join(' '));
    for (const [side, face] of Object.entries(cube.faces)) {
      if (face.texture === null) continue;
      const [u, v, U, V] = face.uv;
      const tex = [[u,V],[U,V],[U,v],[u,v]];
      const turns = ((face.rotation || 0) / 90) % 4;
      for (let i = 0; i < 4; i++) {
        const [s, t] = tex[(i + turns) % 4];
        lines.push(`vt ${s / model.resolution.width} ${1 - t / model.resolution.height}`);
      }
      lines.push('f ' + faces[side].map((corner, i) => `${vertex + corner + 1}/${uv + i + 1}`).join(' '));
      uv += 4;
    }
    vertex += 8;
  }
  const prefix = path.join(root, 'industrial_mixer_' + part);
  fs.writeFileSync(prefix + '.obj', lines.join('\n') + '\n');
  fs.writeFileSync(prefix + '.mtl', 'newmtl mixer\nmap_Kd cropmanager:blocks/industrial_mixer_atlas\n');
}
