// Draws OUT_DIR/scene.json (written by scene_preview.py) with three.js in headless Chromium, one PNG per camera.
const fs = require('fs'), http = require('http'), path = require('path');
const { chromium } = require('playwright');
const [out, three] = process.argv.slice(2);
const page = `<!doctype html><body style="margin:0"><script type="module">
import * as T from '/three.module.js';
const d = await (await fetch('/scene.json')).json();
const f = b => new Float32Array(Uint8Array.from(atob(b), c => c.charCodeAt(0)).buffer);
const r = new T.WebGLRenderer({antialias:true, preserveDrawingBuffer:true});
r.setSize(1600, 900); r.shadowMap.enabled = true; r.shadowMap.type = T.PCFSoftShadowMap; document.body.append(r.domElement);
const s = new T.Scene(); s.background = new T.Color(0x9cc4ea); s.fog = new T.Fog(0x9cc4ea, 90, 260);
const tex = await new T.TextureLoader().loadAsync(d.atlas);
tex.magFilter = T.NearestFilter; tex.minFilter = T.LinearFilter; tex.generateMipmaps = false; tex.colorSpace = T.SRGBColorSpace;
const box = new T.Box3();
for (const [k, [p, u, c]] of Object.entries(d.layers)) {
  const g = new T.BufferGeometry();
  g.setAttribute('position', new T.BufferAttribute(f(p), 3)); g.setAttribute('uv', new T.BufferAttribute(f(u), 2));
  g.setAttribute('color', new T.BufferAttribute(f(c), 3)); g.computeVertexNormals(); g.computeBoundingBox(); box.union(g.boundingBox);
  const o = {map: tex, vertexColors: true, side: k === 'opaque' ? T.FrontSide : T.DoubleSide};
  if (k === 'cutout') o.alphaTest = 0.5;
  if (k === 'glass') { o.transparent = true; o.depthWrite = false; }
  const m = new T.Mesh(g, k === 'glow' ? new T.MeshBasicMaterial(o) : new T.MeshLambertMaterial(o));
  m.castShadow = k !== 'glass'; m.receiveShadow = true;
  if (k === 'cutout') m.customDepthMaterial = new T.MeshDepthMaterial({depthPacking: T.RGBADepthPacking, map: tex, alphaTest: 0.5});
  s.add(m);
}
s.add(new T.HemisphereLight(0xdcebff, 0x8a8070, 1.5));
const sun = new T.DirectionalLight(0xfff0d4, 2.6), mid = box.getCenter(new T.Vector3()), R = box.getSize(new T.Vector3()).length() / 2;
sun.position.copy(mid).add(new T.Vector3(-0.55, 0.85, -0.7).normalize().multiplyScalar(R + 20)); sun.target.position.copy(mid);
sun.castShadow = true; sun.shadow.mapSize.set(4096, 4096); Object.assign(sun.shadow.camera, {left:-R, right:R, top:R, bottom:-R, near:1, far:2*R+60});
sun.shadow.bias = -0.0006; sun.shadow.normalBias = 0.03; s.add(sun, sun.target);
window.shot = i => { const c = d.cams[i], cam = new T.PerspectiveCamera(c.fov, 16/9, 0.1, 600);
  cam.position.set(...c.eye); cam.lookAt(...c.at); r.render(s, cam); return r.domElement.toDataURL('image/png'); };
window.names = d.cams.map(c => c.name);
</script>`;
const files = {'/three.module.js': path.join(three, 'node_modules/three/build/three.module.js'), '/scene.json': path.join(out, 'scene.json')};
const srv = http.createServer((q, a) => {
  if (q.url === '/') { a.setHeader('content-type', 'text/html'); return a.end(page); }
  const p = files[q.url] || path.join(three, 'node_modules/three/build', path.basename(q.url));
  if (!fs.existsSync(p)) { a.statusCode = 404; return a.end(); }
  a.setHeader('content-type', p.endsWith('.js') ? 'text/javascript' : 'application/json'); fs.createReadStream(p).pipe(a);
}).listen(0, async () => {
  const b = await chromium.launch({args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader']});
  const g = await b.newPage(); g.on('pageerror', e => console.error(String(e)));
  await g.goto(`http://localhost:${srv.address().port}/`);
  await g.waitForFunction(() => window.names, null, {timeout: 60000});
  const names = await g.evaluate(() => window.names);
  for (let i = 0; i < names.length; i++) {
    const u = await g.evaluate(k => window.shot(k), i);
    fs.writeFileSync(path.join(out, names[i] + '.png'), Buffer.from(u.split(',')[1], 'base64'));
  }
  await b.close(); srv.close();
});
