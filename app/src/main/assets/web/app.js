(function () {
  'use strict';

  var canvas = document.getElementById('c');

  function fail(msg) {
    var d = document.createElement('div');
    d.style.cssText = 'position:fixed;left:0;top:0;right:0;bottom:0;display:flex;' +
      'align-items:center;justify-content:center;padding:16px;color:#ff8a8a;' +
      'font:14px sans-serif;text-align:center';
    d.textContent = msg;
    document.body.appendChild(d);
  }

  if (typeof THREE === 'undefined') {
    fail('three.min.js was not found in assets/web/');
    return;
  }

  var renderer;
  try {
    renderer = new THREE.WebGLRenderer({
      canvas: canvas,
      antialias: true,
      preserveDrawingBuffer: true
    });
  } catch (e) {
    fail('WebGL is unavailable: ' + e.message);
    return;
  }

  function clamp(v, lo, hi) {
    return Math.max(lo, Math.min(hi, v));
  }

  // ---------------------------------------------------------------- scene
  var BG = 0x12151c;
  var scene = new THREE.Scene();
  scene.background = new THREE.Color(BG);
  scene.fog = new THREE.Fog(BG, 9, 20);

  var camera = new THREE.PerspectiveCamera(40, 9 / 16, 0.1, 100);

  var hemi = new THREE.HemisphereLight(0xdfe8ff, 0x2a2f3d, 0.85);
  scene.add(hemi);
  var sun = new THREE.DirectionalLight(0xffffff, 0.9);
  sun.position.set(3, 6, 4);
  scene.add(sun);
  var rim = new THREE.DirectionalLight(0x7c9cff, 0.35);
  rim.position.set(-4, 3, -4);
  scene.add(rim);

  var ground = new THREE.Mesh(
    new THREE.CircleGeometry(3, 40),
    new THREE.MeshStandardMaterial({ color: 0x1d2230, roughness: 1, metalness: 0 })
  );
  ground.rotation.x = -Math.PI / 2;
  scene.add(ground);

  var grid = new THREE.GridHelper(12, 24, 0x2c3347, 0x232939);
  grid.position.y = 0.002;
  scene.add(grid);

  var blob = new THREE.Mesh(
    new THREE.CircleGeometry(0.55, 28),
    new THREE.MeshBasicMaterial({
      color: 0x000000,
      transparent: true,
      opacity: 0.35,
      depthWrite: false
    })
  );
  blob.rotation.x = -Math.PI / 2;
  blob.position.y = 0.004;
  blob.renderOrder = 1;
  scene.add(blob);

  // Star field, only visible in the "space" environment.
  var starPositions = new Float32Array(600 * 3);
  for (var si = 0; si < 600; si++) {
    var sa = Math.random() * Math.PI * 2;
    var sb = Math.acos(2 * Math.random() - 1);
    var sr = 30 + Math.random() * 15;
    starPositions[si * 3] = sr * Math.sin(sb) * Math.cos(sa);
    starPositions[si * 3 + 1] = Math.abs(sr * Math.cos(sb)) * 0.9 + 1;
    starPositions[si * 3 + 2] = sr * Math.sin(sb) * Math.sin(sa);
  }
  var starGeo = new THREE.BufferGeometry();
  starGeo.setAttribute('position', new THREE.BufferAttribute(starPositions, 3));
  var stars = new THREE.Points(
    starGeo,
    new THREE.PointsMaterial({ color: 0xffffff, size: 0.14, sizeAttenuation: true, fog: false })
  );
  stars.visible = false;
  scene.add(stars);

  // Full-screen quad glued to the camera, used for fade / flash transitions.
  var fadeMat = new THREE.MeshBasicMaterial({
    color: 0x000000,
    transparent: true,
    opacity: 0,
    depthTest: false,
    depthWrite: false,
    fog: false
  });
  var fadeQuad = new THREE.Mesh(new THREE.PlaneGeometry(1, 1), fadeMat);
  fadeQuad.position.z = -0.3;
  fadeQuad.renderOrder = 999;
  fadeQuad.frustumCulled = false;
  camera.add(fadeQuad);
  scene.add(camera);
  var fade = { t: 1, dur: 0.3 };

  // ------------------------------------------------------------ materials
  function mat(color) {
    return new THREE.MeshStandardMaterial({
      color: color,
      roughness: 0.85,
      metalness: 0.0,
      flatShading: true
    });
  }

  var mats = {
    skin: mat(0xf1c27d),
    shirt: mat(0x4f7cff),
    pants: mat(0x2b2f4a),
    shoe: mat(0x20222b),
    hair: mat(0x3b2a20),
    eye: mat(0x111111)
  };

  // ------------------------------------------------------------ character
  var widthMeshes = [];

  function mesh(geo, material) {
    return new THREE.Mesh(geo, material);
  }

  function wide(m) {
    widthMeshes.push(m);
    return m;
  }

  function limbGeo(len, rTop, rBottom) {
    var g = new THREE.CylinderGeometry(rTop, rBottom, len, 8, 1);
    g.translate(0, -len / 2, 0);
    return g;
  }

  var root = new THREE.Group();
  scene.add(root);

  var hips = new THREE.Group();
  hips.position.y = 0.9;
  root.add(hips);

  var pelvis = wide(mesh(new THREE.BoxGeometry(0.46, 0.2, 0.26), mats.pants));
  hips.add(pelvis);

  var torso = new THREE.Group();
  torso.position.y = 0.08;
  hips.add(torso);

  var chest = wide(mesh(new THREE.BoxGeometry(0.5, 0.55, 0.28), mats.shirt));
  chest.position.y = 0.275;
  torso.add(chest);

  var chestAnchor = new THREE.Group();
  chestAnchor.position.y = 0.275;
  torso.add(chestAnchor);

  var neck = new THREE.Group();
  neck.position.y = 0.55;
  torso.add(neck);

  var neckMesh = mesh(new THREE.CylinderGeometry(0.06, 0.07, 0.1, 8, 1), mats.skin);
  neckMesh.position.y = 0.03;
  neck.add(neckMesh);

  var head = new THREE.Group();
  neck.add(head);

  var skull = mesh(new THREE.SphereGeometry(0.2, 12, 9), mats.skin);
  skull.position.y = 0.2;
  head.add(skull);

  var hair = mesh(
    new THREE.SphereGeometry(0.208, 12, 8, 0, Math.PI * 2, 0, Math.PI * 0.52),
    mats.hair
  );
  hair.position.y = 0.205;
  hair.rotation.x = -0.55;
  head.add(hair);

  // Face parts (eyes, lids, brows, mouth, tears). Positions are set every frame
  // by stepFace() so they follow the curved skull surface.
  var faceParts = { eyes: [], brows: [], mouthLine: null, mouthOpen: null, tears: [], sweat: null };

  // Depth (z) of the skull surface at a given x/y on the face.
  function sz(x, y) {
    var dy = y - 0.2;
    return Math.sqrt(Math.max(0.0004, 0.04 - x * x - dy * dy));
  }

  (function buildFace() {
    var white = mat(0xffffff);
    var lipMat = mat(0x3a1418);
    var inside = mat(0x5a1020);
    var dropMat = new THREE.MeshStandardMaterial({
      color: 0x7fd0ff,
      roughness: 0.2,
      metalness: 0,
      transparent: true,
      opacity: 0.9
    });

    [1, -1].forEach(function (side) {
      var w = mesh(new THREE.SphereGeometry(0.04, 10, 8), white);
      w.scale.z = 0.5;
      head.add(w);

      var pupil = mesh(new THREE.SphereGeometry(0.022, 8, 6), mats.eye);
      head.add(pupil);

      var upper = mesh(new THREE.SphereGeometry(0.047, 10, 8), mats.skin);
      upper.scale.set(1, 1, 0.4);
      head.add(upper);

      var lower = mesh(new THREE.SphereGeometry(0.047, 10, 8), mats.skin);
      lower.scale.set(1, 1, 0.4);
      head.add(lower);

      var brow = mesh(new THREE.BoxGeometry(0.075, 0.011, 0.011), mats.hair);
      head.add(brow);

      faceParts.eyes.push({ side: side, white: w, pupil: pupil, upper: upper, lower: lower });
      faceParts.brows.push(brow);

      for (var k = 0; k < 2; k++) {
        var tear = mesh(new THREE.SphereGeometry(0.013, 6, 5), dropMat);
        tear.visible = false;
        head.add(tear);
        faceParts.tears.push({ mesh: tear, side: side, k: k });
      }
    });

    var line = mesh(new THREE.TorusGeometry(0.035, 0.006, 6, 14, Math.PI), lipMat);
    head.add(line);
    faceParts.mouthLine = line;

    var open = mesh(new THREE.SphereGeometry(0.03, 10, 8), inside);
    open.visible = false;
    head.add(open);
    faceParts.mouthOpen = open;

    var sweat = mesh(new THREE.SphereGeometry(0.016, 6, 5), dropMat);
    sweat.visible = false;
    head.add(sweat);
    faceParts.sweat = sweat;
  })();

  var SHOULDER_X = 0.33;
  var HIP_X = 0.13;

  function makeArm(side) {
    var shoulder = new THREE.Group();
    shoulder.position.set(SHOULDER_X * side, 0.5, 0);
    torso.add(shoulder);

    shoulder.add(wide(mesh(new THREE.SphereGeometry(0.085, 8, 6), mats.shirt)));
    shoulder.add(wide(mesh(limbGeo(0.32, 0.07, 0.06), mats.shirt)));

    var elbow = new THREE.Group();
    elbow.position.y = -0.32;
    shoulder.add(elbow);

    elbow.add(wide(mesh(limbGeo(0.3, 0.055, 0.045), mats.skin)));

    var handAnchor = new THREE.Group();
    handAnchor.position.y = -0.33;
    elbow.add(handAnchor);
    handAnchor.add(wide(mesh(new THREE.SphereGeometry(0.06, 8, 6), mats.skin)));

    return { side: side, shoulder: shoulder, elbow: elbow, hand: handAnchor };
  }

  function makeLeg(side) {
    var hip = new THREE.Group();
    hip.position.set(HIP_X * side, -0.05, 0);
    hips.add(hip);

    hip.add(wide(mesh(limbGeo(0.45, 0.09, 0.07), mats.pants)));

    var knee = new THREE.Group();
    knee.position.y = -0.45;
    hip.add(knee);

    knee.add(wide(mesh(limbGeo(0.4, 0.07, 0.06), mats.pants)));

    var foot = wide(mesh(new THREE.BoxGeometry(0.14, 0.08, 0.26), mats.shoe));
    foot.position.set(0, -0.36, 0.05);
    knee.add(foot);

    return { side: side, hip: hip, knee: knee };
  }

  var rig = {
    root: root,
    hips: hips,
    torso: torso,
    neck: neck,
    head: head,
    chest: chestAnchor,
    armL: makeArm(1),
    armR: makeArm(-1),
    legL: makeLeg(1),
    legR: makeLeg(-1)
  };

  // A simple stool that only shows while the character is sitting.
  var stool = new THREE.Group();
  stool.visible = false;
  (function buildStool() {
    var wood = mat(0x8b5a2b);
    var seat = mesh(new THREE.CylinderGeometry(0.28, 0.28, 0.05, 16), wood);
    seat.position.set(0, 0.295, 0.1);
    stool.add(seat);
    [[0.17, 0.17], [-0.17, 0.17], [0.17, -0.17], [-0.17, -0.17]].forEach(function (p) {
      var leg = mesh(new THREE.CylinderGeometry(0.022, 0.02, 0.27, 6), wood);
      leg.position.set(p[0], 0.135, 0.1 + p[1]);
      stool.add(leg);
    });
  })();
  root.add(stool);

  // Relaxed standing pose
  rig.armL.shoulder.rotation.z = 0.12;
  rig.armR.shoulder.rotation.z = -0.12;
  rig.armL.elbow.rotation.x = -0.2;
  rig.armR.elbow.rotation.x = -0.2;

  // --------------------------------------------------------------- config
  var DEFAULTS = {
    skin: '#F1C27D',
    shirt: '#4F7CFF',
    pants: '#2B2F4A',
    height: 1.0,
    headSize: 1.0,
    bodyWidth: 1.0
  };

  function num(v, fallback, lo, hi) {
    var n = typeof v === 'number' && isFinite(v) ? v : fallback;
    return clamp(n, lo, hi);
  }

  function setConfig(cfg) {
    cfg = cfg || {};
    var skin = cfg.skin || DEFAULTS.skin;
    var shirt = cfg.shirt || DEFAULTS.shirt;
    var pants = cfg.pants || DEFAULTS.pants;
    var h = num(cfg.height, DEFAULTS.height, 0.6, 1.5);
    var hs = num(cfg.headSize, DEFAULTS.headSize, 0.6, 1.8);
    var bw = num(cfg.bodyWidth, DEFAULTS.bodyWidth, 0.6, 1.6);

    mats.skin.color.set(skin);
    mats.shirt.color.set(shirt);
    mats.pants.color.set(pants);

    root.scale.setScalar(h);
    head.scale.setScalar(hs);

    for (var i = 0; i < widthMeshes.length; i++) {
      widthMeshes[i].scale.x = bw;
      widthMeshes[i].scale.z = bw;
    }

    rig.armL.shoulder.position.x = SHOULDER_X * bw;
    rig.armR.shoulder.position.x = -SHOULDER_X * bw;
    rig.legL.hip.position.x = HIP_X * bw;
    rig.legR.hip.position.x = -HIP_X * bw;

    blob.scale.setScalar(h * (0.8 + 0.2 * bw));
  }

  setConfig(DEFAULTS);

  // ---------------------------------------------------------------- props
  var propMap = {};

  function propGeometry(type) {
    switch (type) {
      case 'halfcylinder':
        return new THREE.CylinderGeometry(0.25, 0.25, 0.5, 24, 1, false, 0, Math.PI);
      case 'rod':
        return new THREE.CylinderGeometry(0.02, 0.02, 1.2, 10, 1);
      case 'box':
        return new THREE.BoxGeometry(0.4, 0.3, 0.3);
      case 'ring':
        return new THREE.TorusGeometry(0.25, 0.05, 10, 28);
      default:
        return new THREE.CylinderGeometry(0.25, 0.25, 0.5, 24, 1);
    }
  }

  function propParent(attach) {
    if (attach === 'leftHand') return rig.armL.hand;
    if (attach === 'rightHand') return rig.armR.hand;
    if (attach === 'torso') return rig.chest;
    return scene;
  }

  function removeProp(id) {
    var e = propMap[id];
    if (!e) return;
    if (e.group.parent) e.group.parent.remove(e.group);
    e.mesh.geometry.dispose();
    e.mesh.material.dispose();
    delete propMap[id];
  }

  function rad(deg) {
    return (deg || 0) * Math.PI / 180;
  }

  function setProps(list, selectedId) {
    list = list || [];
    var seen = {};

    for (var i = 0; i < list.length; i++) {
      var p = list[i];
      seen[p.id] = true;

      var e = propMap[p.id];
      if (e && e.type !== p.type) {
        removeProp(p.id);
        e = null;
      }
      if (!e) {
        var m = new THREE.Mesh(
          propGeometry(p.type),
          new THREE.MeshStandardMaterial({
            color: p.color,
            roughness: 0.6,
            metalness: 0.15,
            flatShading: true,
            side: THREE.DoubleSide
          })
        );
        var g = new THREE.Group();
        g.add(m);
        e = { type: p.type, group: g, mesh: m, spin: { on: false, axis: 1, speed: 1, angle: 0 } };
        propMap[p.id] = e;
      }

      var parent = propParent(p.attach);
      if (e.group.parent !== parent) parent.add(e.group);

      e.group.position.set(p.x, p.y, p.z);
      e.group.rotation.set(rad(p.rx), rad(p.ry), rad(p.rz));
      e.group.scale.set(p.sx, p.sy, p.sz);
      e.spin.on = !!p.spin;
      e.spin.axis = p.spinAxis;
      e.spin.speed = p.spinSpeed;
      if (!e.spin.on) {
        e.spin.angle = 0;
        e.mesh.rotation.set(0, 0, 0);
      }
      e.mesh.material.color.set(p.color);
      e.mesh.material.emissive.set(p.id === selectedId ? 0x1b2b55 : 0x000000);
    }

    Object.keys(propMap).forEach(function (key) {
      if (!seen[key]) removeProp(key);
    });
  }

  // ------------------------------------------------------------ animation
  var anim = { type: 'idle', speed: 1, playing: true, emotion: 'neutral', look: 'front' };
  var animTime = 0;
  var legs = [rig.legL, rig.legR];
  var TWO_PI = Math.PI * 2;

  function basePose() {
    rig.root.position.y = 0;
    rig.hips.position.y = 0.9;
    rig.hips.position.x = 0;
    rig.armL.shoulder.position.y = 0.5;
    rig.armR.shoulder.position.y = 0.5;
    rig.hips.rotation.set(0, 0, 0);
    rig.torso.rotation.set(0, 0, 0);
    rig.neck.rotation.set(0, 0, 0);
    rig.armL.shoulder.rotation.set(0, 0, 0.12);
    rig.armR.shoulder.rotation.set(0, 0, -0.12);
    rig.armL.elbow.rotation.set(-0.2, 0, 0);
    rig.armR.elbow.rotation.set(-0.2, 0, 0);
    rig.legL.hip.rotation.set(0, 0, 0);
    rig.legR.hip.rotation.set(0, 0, 0);
    rig.legL.knee.rotation.set(0, 0, 0);
    rig.legR.knee.rotation.set(0, 0, 0);
  }

  // Both legs bent symmetrically with the feet staying on the ground.
  function squat(f) {
    for (var i = 0; i < legs.length; i++) {
      legs[i].hip.rotation.x = -f;
      legs[i].knee.rotation.x = 2 * f;
    }
    rig.hips.position.y = 0.08 + 0.85 * Math.cos(f);
  }

  function poseIdle(t) {
    var b = Math.sin(t * 2.2);
    rig.hips.position.y = 0.9 + 0.006 * b;
    rig.torso.rotation.x = 0.015 * b;
    rig.neck.rotation.y = Math.sin(t * 0.7) * 0.18;
    rig.neck.rotation.x = Math.sin(t * 1.1) * 0.04;
    rig.armL.shoulder.rotation.z += 0.015 * b;
    rig.armR.shoulder.rotation.z -= 0.015 * b;
  }

  function poseWalk(t) {
    var ph = t * TWO_PI;
    var s = Math.sin(ph);
    var c = Math.cos(ph);
    var a = s * 0.5;

    rig.legL.hip.rotation.x = -a;
    rig.legR.hip.rotation.x = a;
    rig.legL.knee.rotation.x = Math.max(0, c) * 0.7;
    rig.legR.knee.rotation.x = Math.max(0, -c) * 0.7;
    rig.hips.position.y = 0.07 + 0.85 * Math.cos(a);

    rig.armL.shoulder.rotation.x = s * 0.6;
    rig.armR.shoulder.rotation.x = -s * 0.6;
    rig.armL.elbow.rotation.x = -0.3 - 0.35 * Math.max(0, -s);
    rig.armR.elbow.rotation.x = -0.3 - 0.35 * Math.max(0, s);

    rig.hips.rotation.y = s * 0.08;
    rig.torso.rotation.y = -s * 0.16;
    rig.torso.rotation.x = 0.04;
    rig.neck.rotation.y = s * 0.08;
  }

  function poseRun(t) {
    var ph = t * TWO_PI * 1.6;
    var s = Math.sin(ph);
    var c = Math.cos(ph);
    var a = s * 0.85;

    rig.legL.hip.rotation.x = -a;
    rig.legR.hip.rotation.x = a;
    rig.legL.knee.rotation.x = 0.15 + Math.max(0, c) * 1.5;
    rig.legR.knee.rotation.x = 0.15 + Math.max(0, -c) * 1.5;
    rig.hips.position.y = 0.1 + 0.85 * Math.cos(a) + 0.1 * Math.abs(c);

    rig.armL.shoulder.rotation.x = s * 1.0;
    rig.armR.shoulder.rotation.x = -s * 1.0;
    rig.armL.elbow.rotation.x = -1.3 - 0.3 * Math.max(0, -s);
    rig.armR.elbow.rotation.x = -1.3 - 0.3 * Math.max(0, s);

    rig.hips.rotation.y = s * 0.1;
    rig.torso.rotation.y = -s * 0.2;
    rig.torso.rotation.x = 0.28;
    rig.neck.rotation.x = -0.15;
    rig.neck.rotation.y = s * 0.1;
  }

  function poseJump(t) {
    var u = (t / 1.4) % 1;
    var crouch = 0;
    var air = 0;
    var lift = 0;
    var s;

    if (u < 0.2) {
      crouch = Math.sin((u / 0.2) * Math.PI / 2);
    } else if (u < 0.3) {
      crouch = 1 - (u - 0.2) / 0.1;
    } else if (u < 0.8) {
      s = (u - 0.3) / 0.5;
      air = Math.sin(s * Math.PI);
      lift = 4 * s * (1 - s) * 0.6;
    } else {
      s = (u - 0.8) / 0.2;
      crouch = 0.9 * Math.sin(s * Math.PI);
    }

    if (crouch > 0) {
      squat(0.9 * crouch);
      rig.torso.rotation.x = 0.4 * crouch;
      rig.armL.shoulder.rotation.x = 0.9 * crouch;
      rig.armR.shoulder.rotation.x = 0.9 * crouch;
    }
    if (air > 0) {
      for (var i = 0; i < legs.length; i++) {
        legs[i].hip.rotation.x = -0.6 * air;
        legs[i].knee.rotation.x = 1.1 * air;
      }
      rig.hips.position.y = 0.9 - 0.05 * air;
      rig.armL.shoulder.rotation.x = -2.6 * air;
      rig.armR.shoulder.rotation.x = -2.6 * air;
      rig.armL.elbow.rotation.x = -0.2 - 0.4 * air;
      rig.armR.elbow.rotation.x = -0.2 - 0.4 * air;
    }
    rig.root.position.y = lift * rig.root.scale.y;
  }

  function poseWave(t) {
    var b = Math.sin(t * 2.2);
    rig.hips.position.y = 0.9 + 0.005 * b;
    rig.torso.rotation.z = 0.04;
    rig.neck.rotation.z = -0.1;
    rig.neck.rotation.y = -0.15;
    rig.armL.shoulder.rotation.z += 0.015 * b;
    rig.armR.shoulder.rotation.z = -2.5;
    rig.armR.elbow.rotation.set(-0.3, 0, Math.sin(t * TWO_PI * 2.2) * 0.55);
  }

  // Plant a leg so the foot stays on the ground: thigh angle f (forward +),
  // hip joint at height H above the sole.
  function plantLeg(leg, f, H) {
    var c = clamp((H - 0.45 * Math.cos(f)) / 0.4, -1, 1);
    leg.hip.rotation.x = -f;
    leg.knee.rotation.x = f + Math.acos(c);
  }

  function ease(x) {
    x = clamp(x, 0, 1);
    return x * x * (3 - 2 * x);
  }

  function poseSit(t) {
    var b = Math.sin(t * 2);
    rig.hips.position.y = 0.45 + 0.004 * b;
    rig.legL.hip.rotation.set(-1.5708, 0, 0.06);
    rig.legR.hip.rotation.set(-1.5708, 0, -0.06);
    rig.legL.knee.rotation.x = 1.5708 + 0.05 * Math.sin(t * 1.7);
    rig.legR.knee.rotation.x = 1.5708 - 0.05 * Math.sin(t * 1.7);
    rig.armL.shoulder.rotation.set(-0.45, 0, 0.1);
    rig.armR.shoulder.rotation.set(-0.45, 0, -0.1);
    rig.armL.elbow.rotation.x = -1.0;
    rig.armR.elbow.rotation.x = -1.0;
    rig.torso.rotation.x = 0.02 * b;
  }

  function poseThink(t) {
    var b = Math.sin(t * 1.6);
    rig.hips.position.y = 0.9 + 0.004 * b;
    rig.armR.shoulder.rotation.set(-0.4, 0.43, 1.69);
    rig.armR.elbow.rotation.set(-1.89 + 0.05 * Math.sin(t * 5), 0, 0);
    rig.armL.shoulder.rotation.set(-0.22, -1.28, -1.39);
    rig.armL.elbow.rotation.set(-1.83, 0, 0);
    rig.neck.rotation.z = 0.1;
    rig.torso.rotation.z = -0.03 * b;
  }

  function poseLaugh(t) {
    var sh = Math.sin(t * 14);
    rig.hips.position.y = 0.89 + 0.012 * sh;
    rig.torso.rotation.x = -0.18 + 0.05 * sh;
    rig.neck.rotation.x = -0.25;
    rig.armL.shoulder.rotation.set(0.23, -0.77, -0.05);
    rig.armR.shoulder.rotation.set(0.23, 0.77, 0.05);
    rig.armL.elbow.rotation.x = -1.83;
    rig.armR.elbow.rotation.x = -1.83;
  }

  function poseCry(t) {
    var s = Math.sin(t * 9);
    rig.hips.position.y = 0.9 - 0.01 + 0.006 * s;
    rig.torso.rotation.x = 0.15 + 0.03 * s;
    rig.neck.rotation.x = 0.3;
    rig.armL.shoulder.rotation.set(-0.54, -0.05, -1.68);
    rig.armR.shoulder.rotation.set(-0.54, 0.05, 1.68);
    rig.armL.elbow.rotation.x = -1.81 + 0.04 * s;
    rig.armR.elbow.rotation.x = -1.81 + 0.04 * s;
  }

  function poseFight(t) {
    var ph = t * TWO_PI * 1.5;
    var H = 0.78 + 0.03 * Math.sin(ph * 2);
    plantLeg(rig.legL, 0.5, H);
    plantLeg(rig.legR, -0.3, H);
    rig.hips.position.y = H + 0.05;
    rig.hips.rotation.y = 0.35;

    var jab = Math.pow(Math.max(0, Math.sin(ph)), 0.6);
    var cross = Math.pow(Math.max(0, -Math.sin(ph)), 0.6);
    rig.armL.shoulder.rotation.set(-0.8 - 0.75 * jab, 0, 0.15);
    rig.armL.elbow.rotation.set(-1.9 + 1.85 * jab, 0, 0);
    rig.armR.shoulder.rotation.set(-0.8 - 0.75 * cross, 0, -0.15);
    rig.armR.elbow.rotation.set(-1.9 + 1.85 * cross, 0, 0);
    rig.torso.rotation.y = 0.15 * (cross - jab);
    rig.torso.rotation.x = 0.1;
    rig.neck.rotation.y = -0.3;
  }

  function poseKick(t) {
    var period = 1.8;
    var u = (t / period) % 1;
    var useRight = Math.floor(t / period) % 2 === 0;
    var kickLeg = useRight ? rig.legR : rig.legL;
    var standLeg = useRight ? rig.legL : rig.legR;
    var f = 0;
    var kn = 0;
    var s;

    if (u < 0.25) {
      s = ease(u / 0.25);
      f = 1.1 * s;
      kn = 1.9 * s;
    } else if (u < 0.45) {
      s = ease((u - 0.25) / 0.2);
      f = 1.1 + 0.3 * s;
      kn = 1.9 - 1.85 * s;
    } else if (u < 0.7) {
      s = ease((u - 0.45) / 0.25);
      f = 1.4 * (1 - s);
      kn = 0.05 + 1.2 * Math.sin(s * Math.PI);
    }

    kickLeg.hip.rotation.x = -f;
    kickLeg.knee.rotation.x = kn;
    standLeg.hip.rotation.x = 0;
    standLeg.knee.rotation.x = 0;

    var lean = f / 1.4;
    rig.hips.position.y = 0.9;
    rig.torso.rotation.x = -0.25 * lean;
    rig.armL.shoulder.rotation.set(-0.3, 0, 0.12 + 0.9 * lean);
    rig.armR.shoulder.rotation.set(-0.9, 0, -0.12 - 0.3 * lean);
    rig.armR.elbow.rotation.x = -1.4;
  }

  function poseClap(t) {
    var ph = t * TWO_PI * 2.2;
    var c = 0.5 + 0.5 * Math.sin(ph);
    rig.hips.position.y = 0.9 + 0.01 * Math.abs(Math.sin(ph));
    rig.armL.shoulder.rotation.set(-0.72, -0.14 * c, 0.45 - 1.16 * c);
    rig.armR.shoulder.rotation.set(-0.72, 0.14 * c, -0.45 + 1.16 * c);
    rig.armL.elbow.rotation.x = -1.18;
    rig.armR.elbow.rotation.x = -1.18;
    rig.torso.rotation.x = 0.05;
    rig.neck.rotation.z = 0.05 * Math.sin(ph * 0.5);
  }

  function posePoint(t) {
    var b = Math.sin(t * 2);
    rig.hips.position.y = 0.9 + 0.004 * b;
    rig.armR.shoulder.rotation.set(-1.45, 0, -0.2);
    rig.armR.elbow.rotation.set(-0.05 + 0.03 * Math.sin(t * 6), 0, 0);
    rig.armL.shoulder.rotation.set(-0.3, 0, 0.15);
    rig.torso.rotation.y = -0.15;
    rig.neck.rotation.y = 0.1;
  }

  function poseShrug(t) {
    var p = Math.max(0, Math.sin(t * TWO_PI / 1.8));
    p = ease(p);
    rig.hips.position.y = 0.9;
    rig.armL.shoulder.rotation.set(-0.3 * p, 0, 0.12 + 0.7 * p);
    rig.armR.shoulder.rotation.set(-0.3 * p, 0, -0.12 - 0.7 * p);
    rig.armL.elbow.rotation.x = -0.2 - 1.2 * p;
    rig.armR.elbow.rotation.x = -0.2 - 1.2 * p;
    rig.armL.shoulder.position.y = 0.5 + 0.03 * p;
    rig.armR.shoulder.position.y = 0.5 + 0.03 * p;
    rig.neck.rotation.z = 0.12 * p;
  }

  function poseDance(t) {
    var ph = t * TWO_PI * 2;
    var sway = Math.sin(ph / 2);
    squat(0.25 + 0.15 * Math.sin(ph));
    rig.hips.rotation.z = sway * 0.1;
    rig.hips.rotation.y = sway * 0.25;
    rig.torso.rotation.y = -sway * 0.3;
    rig.torso.rotation.z = -sway * 0.08;
    rig.armL.shoulder.rotation.set(-0.4, 0, 1.2 + 0.5 * sway);
    rig.armL.elbow.rotation.x = -0.6 - 0.5 * Math.sin(ph);
    rig.armR.shoulder.rotation.set(-0.4, 0, -1.2 + 0.5 * sway);
    rig.armR.elbow.rotation.x = -0.6 + 0.5 * Math.sin(ph);
    rig.neck.rotation.x = 0.1 * Math.sin(ph);
  }

  function poseScared(t) {
    squat(0.45);
    rig.torso.rotation.x = 0.2;
    rig.torso.rotation.z = Math.sin(t * 38) * 0.02;
    rig.hips.position.x = Math.sin(t * 41) * 0.006;
    rig.armL.shoulder.rotation.set(-1.52, -0.64, 0);
    rig.armR.shoulder.rotation.set(-1.52, 0.64, 0);
    rig.armL.elbow.rotation.x = -2.2;
    rig.armR.elbow.rotation.x = -2.2;
    rig.neck.rotation.x = 0.1;
  }

  // ------------------------------------------------------------------ face
  var EMOTIONS = {
    neutral: { browY: 0, browAngle: 0, lid: 1, lowerLid: 0, smile: 0.12, open: 0, width: 1, pupil: 1, tears: 0, sweat: 0 },
    happy: { browY: 0.01, browAngle: -0.05, lid: 0.9, lowerLid: 0.35, smile: 0.95, open: 0, width: 1.15, pupil: 1.1, tears: 0, sweat: 0 },
    laugh: { browY: 0.02, browAngle: -0.1, lid: 0.45, lowerLid: 0.65, smile: 1, open: 0.8, width: 1.25, pupil: 1, tears: 0, sweat: 0 },
    sad: { browY: 0, browAngle: -0.5, lid: 0.7, lowerLid: 0, smile: -0.75, open: 0, width: 0.9, pupil: 1.15, tears: 0, sweat: 0, lookPitch: -0.3 },
    cry: { browY: 0, browAngle: -0.55, lid: 0.5, lowerLid: 0.25, smile: -0.8, open: 0.45, width: 0.95, pupil: 1.1, tears: 1, sweat: 0, lookPitch: -0.3 },
    angry: { browY: -0.012, browAngle: 0.6, lid: 0.75, lowerLid: 0.2, smile: -0.45, open: 0.2, width: 1.1, pupil: 0.8, tears: 0, sweat: 0 },
    fear: { browY: 0.03, browAngle: -0.3, lid: 1.25, lowerLid: 0, smile: -0.3, open: 0.6, width: 0.85, pupil: 0.65, tears: 0, sweat: 1 },
    surprise: { browY: 0.035, browAngle: 0, lid: 1.25, lowerLid: 0, smile: 0, open: 0.75, width: 0.55, pupil: 0.8, tears: 0, sweat: 0 },
    think: { browY: 0.01, browAngle: 0.2, lid: 0.8, lowerLid: 0, smile: -0.05, open: 0, width: 0.9, pupil: 1, tears: 0, sweat: 0, lookYaw: -0.5, lookPitch: 0.4 },
    love: { browY: 0.01, browAngle: -0.15, lid: 0.85, lowerLid: 0.2, smile: 0.8, open: 0, width: 1.1, pupil: 1.45, tears: 0, sweat: 0 },
    sleepy: { browY: -0.005, browAngle: -0.05, lid: 0.25, lowerLid: 0, smile: 0, open: 0.1, width: 1, pupil: 1, tears: 0, sweat: 0, lookPitch: -0.2 }
  };
  var FACE_KEYS = ['browY', 'browAngle', 'lid', 'lowerLid', 'smile', 'open', 'width',
    'pupil', 'tears', 'sweat', 'lookYaw', 'lookPitch'];
  var face = { cur: {}, blinkLeft: 2.5, blinkT: 0, tearClock: 0 };
  FACE_KEYS.forEach(function (k) {
    face.cur[k] = EMOTIONS.neutral[k] || 0;
  });
  var emoState = { name: 'neutral', w: 1 };
  var lookState = { yaw: 0, pitch: 0, px: 0, py: 0 };
  var LOOKS = {
    front: [0, 0],
    left: [-0.9, 0],
    right: [0.9, 0],
    up: [0, 0.6],
    down: [0, -0.6]
  };
  var lookVec = new THREE.Vector3();

  // Extra body movement that goes with an emotion (added on top of the action).
  function emotionBody(dt, name, t) {
    if (emoState.name !== name) {
      emoState.name = name;
      emoState.w = 0;
    }
    emoState.w = Math.min(1, emoState.w + dt * 4);
    var w = emoState.w;
    var sh;

    switch (name) {
      case 'laugh':
        sh = Math.sin(t * 14);
        rig.torso.rotation.x += w * (-0.12 + 0.05 * sh);
        rig.neck.rotation.x += w * -0.15;
        rig.hips.position.y += w * 0.01 * sh;
        rig.armL.shoulder.rotation.z += w * 0.03 * sh;
        rig.armR.shoulder.rotation.z -= w * 0.03 * sh;
        break;
      case 'cry':
        sh = Math.sin(t * 9);
        rig.torso.rotation.x += w * (0.14 + 0.03 * sh);
        rig.neck.rotation.x += w * (0.28 + 0.04 * sh);
        break;
      case 'fear':
        rig.torso.rotation.z += w * 0.025 * Math.sin(t * 38);
        rig.hips.position.x += w * 0.006 * Math.sin(t * 41);
        rig.torso.rotation.x += w * 0.1;
        rig.neck.rotation.x += w * 0.08;
        rig.armL.shoulder.rotation.x += w * -0.4;
        rig.armR.shoulder.rotation.x += w * -0.4;
        rig.armL.elbow.rotation.x += w * -0.5;
        rig.armR.elbow.rotation.x += w * -0.5;
        break;
      case 'angry':
        rig.torso.rotation.x += w * 0.08;
        rig.neck.rotation.x += w * 0.1;
        rig.neck.rotation.z += w * 0.02 * Math.sin(t * 28);
        break;
      case 'sad':
        rig.torso.rotation.x += w * 0.1;
        rig.neck.rotation.x += w * 0.3;
        rig.armL.shoulder.rotation.z -= w * 0.08;
        rig.armR.shoulder.rotation.z += w * 0.08;
        break;
      case 'surprise':
        rig.torso.rotation.x += w * -0.08;
        rig.neck.rotation.x += w * -0.1;
        rig.armL.shoulder.rotation.z += w * 0.25;
        rig.armR.shoulder.rotation.z -= w * 0.25;
        break;
      case 'happy':
        rig.hips.position.y += w * 0.008 * Math.sin(t * 5);
        rig.neck.rotation.z += w * 0.04 * Math.sin(t * 2);
        break;
      case 'love':
        rig.neck.rotation.z += w * 0.12;
        break;
      case 'sleepy':
        rig.neck.rotation.x += w * (0.2 + 0.04 * Math.sin(t * 0.8));
        rig.torso.rotation.x += w * 0.08;
        break;
      case 'think':
        rig.neck.rotation.z += w * 0.08;
        break;
      default:
        break;
    }
  }

  // Turns the head and eyes towards the chosen target (eye contact with the camera).
  function applyLook(dt, mode, emotionName) {
    var yaw = 0;
    var pitch = 0;

    if (mode === 'camera') {
      root.updateMatrixWorld(true);
      lookVec.copy(camera.position);
      torso.worldToLocal(lookVec);
      lookVec.y -= 0.75;
      lookVec.z -= 0.18;
      yaw = Math.atan2(lookVec.x, lookVec.z);
      pitch = Math.atan2(lookVec.y, Math.sqrt(lookVec.x * lookVec.x + lookVec.z * lookVec.z));
    } else {
      var tgt = LOOKS[mode] || LOOKS.front;
      yaw = tgt[0];
      pitch = tgt[1];
      if (mode === 'front') {
        yaw += face.cur.lookYaw;
        pitch += face.cur.lookPitch;
      }
    }

    var a = Math.min(1, dt * 9);
    lookState.yaw += (yaw - lookState.yaw) * a;
    lookState.pitch += (pitch - lookState.pitch) * a;

    rig.neck.rotation.y += clamp(lookState.yaw, -1.2, 1.2) * 0.6;
    rig.neck.rotation.x += -clamp(lookState.pitch, -0.6, 0.6) * 0.5;
    lookState.px = clamp(lookState.yaw * 0.4 / 0.45, -1, 1) * 0.015;
    lookState.py = clamp(lookState.pitch * 0.5 / 0.35, -1, 1) * 0.012;
  }

  function stepFace(dt, name, t) {
    var tgt = EMOTIONS[name] || EMOTIONS.neutral;
    var a = Math.min(1, dt * 10);
    FACE_KEYS.forEach(function (k) {
      face.cur[k] += ((tgt[k] || 0) - face.cur[k]) * a;
    });
    var c = face.cur;

    // automatic blinking
    face.blinkLeft -= dt;
    if (face.blinkLeft <= 0 && face.blinkT <= 0) {
      face.blinkT = 0.16;
      face.blinkLeft = 2 + Math.random() * 3.2;
    }
    var blink = 0;
    if (face.blinkT > 0) {
      face.blinkT -= dt;
      var bp = 1 - Math.max(0, face.blinkT) / 0.16;
      blink = bp < 0.5 ? bp * 2 : (1 - bp) * 2;
    }
    var lid = c.lid * (1 - blink);

    var open = c.open;
    if (name === 'laugh') open = c.open * (0.55 + 0.45 * Math.abs(Math.sin(t * 7)));
    else if (name === 'cry') open = c.open * (0.8 + 0.25 * Math.sin(t * 9));
    else if (name === 'fear') open = c.open * (0.9 + 0.1 * Math.sin(t * 30));

    var i;
    for (i = 0; i < faceParts.eyes.length; i++) {
      var e = faceParts.eyes[i];
      var x = 0.075 * e.side;
      var ey = 0.215;
      var zw = sz(x, ey) - 0.012;
      e.white.position.set(x, ey, zw);
      e.pupil.position.set(x + lookState.px, ey + lookState.py, zw + 0.008);
      e.pupil.scale.setScalar(c.pupil);
      e.pupil.visible = lid > 0.12;
      var uy = ey + 0.003 + 0.083 * Math.min(lid, 1.3);
      e.upper.position.set(x, uy, sz(x, uy) + 0.004);
      var ly = ey - (0.086 - 0.071 * c.lowerLid);
      e.lower.position.set(x, ly, sz(x, ly) + 0.004);

      var brow = faceParts.brows[i];
      var bx = 0.072 * e.side;
      var by = 0.272 + c.browY;
      var bz = sz(bx, by);
      brow.position.set(bx, by, bz + 0.007);
      brow.rotation.set(-Math.atan2(by - 0.2, bz) * 0.9, 0, e.side * c.browAngle);
    }

    var line = faceParts.mouthLine;
    var mo = faceParts.mouthOpen;
    var smile = c.smile;
    var mw = c.width;
    var my = 0.118;
    var showOpen = open > 0.06;
    mo.visible = showOpen;
    line.visible = open < 0.12;
    var sAbs = Math.abs(smile);
    line.scale.set(mw, Math.max(0.08, sAbs), 1);
    line.rotation.z = smile >= 0 ? Math.PI : 0;
    var lineY = my + (smile >= 0 ? 0.0175 : -0.0175) * sAbs;
    line.position.set(0, lineY, sz(0, lineY) + 0.003);
    mo.scale.set(mw * (0.9 + open * 0.3), 0.12 + open * 1.0, 0.45);
    mo.position.set(0, my - open * 0.008, sz(0, my));

    face.tearClock += dt;
    for (i = 0; i < faceParts.tears.length; i++) {
      var tr = faceParts.tears[i];
      if (c.tears < 0.05) {
        tr.mesh.visible = false;
        continue;
      }
      var p = (face.tearClock * 0.9 + tr.k * 0.5 + (tr.side > 0 ? 0 : 0.17)) % 1;
      var tx = tr.side * (0.076 + 0.006 * p);
      var ty = 0.17 - p * 0.1;
      tr.mesh.position.set(tx, ty, sz(tx, ty) + 0.008);
      tr.mesh.scale.setScalar(c.tears * (1 - 0.5 * p));
      tr.mesh.visible = true;
    }

    var sw = faceParts.sweat;
    if (c.sweat < 0.05) {
      sw.visible = false;
    } else {
      var sp = (face.tearClock * 0.6) % 1;
      var sx = 0.14;
      var sy = 0.33 - sp * 0.12;
      sw.position.set(sx, sy, sz(sx, sy) + 0.008);
      sw.scale.setScalar(c.sweat * (1 - 0.4 * sp));
      sw.visible = true;
    }
  }

  function applyAnimation(dt) {
    basePose();
    var t = animTime;
    var shot = seq ? seq.shots[seq.i] : null;
    var type = shot ? shot.anim : anim.type;
    var emotion = shot ? shot.emotion : anim.emotion;
    var lookMode = shot ? shot.look : anim.look;

    switch (type) {
      case 'walk': poseWalk(t); break;
      case 'run': poseRun(t); break;
      case 'jump': poseJump(t); break;
      case 'wave': poseWave(t); break;
      case 'sit': poseSit(t); break;
      case 'think': poseThink(t); break;
      case 'laugh': poseLaugh(t); break;
      case 'cry': poseCry(t); break;
      case 'fight': poseFight(t); break;
      case 'kick': poseKick(t); break;
      case 'clap': poseClap(t); break;
      case 'point': posePoint(t); break;
      case 'shrug': poseShrug(t); break;
      case 'dance': poseDance(t); break;
      case 'scared': poseScared(t); break;
      default: poseIdle(t); break;
    }
    stool.visible = type === 'sit';

    emotionBody(dt, emotion, t);
    applyLook(dt, lookMode, emotion);
    stepFace(dt, emotion, t);
  }

  function stepSpin(dt) {
    Object.keys(propMap).forEach(function (key) {
      var sp = propMap[key].spin;
      if (sp.on) sp.angle += dt * TWO_PI * sp.speed;
    });
  }

  function applySpin() {
    Object.keys(propMap).forEach(function (key) {
      var e = propMap[key];
      if (!e.spin.on) return;
      e.mesh.rotation.set(
        e.spin.axis === 0 ? e.spin.angle : 0,
        e.spin.axis === 1 ? e.spin.angle : 0,
        e.spin.axis === 2 ? e.spin.angle : 0
      );
    });
  }

  function setAnimation(cfg) {
    cfg = cfg || {};
    anim.type = cfg.type || 'idle';
    anim.speed = num(cfg.speed, 1, 0.1, 5);
    anim.playing = cfg.playing !== false;
    anim.emotion = EMOTIONS[cfg.emotion] ? cfg.emotion : 'neutral';
    anim.look = cfg.look || 'front';
  }

  function resetAnimation() {
    animTime = 0;
    Object.keys(propMap).forEach(function (key) {
      var e = propMap[key];
      e.spin.angle = 0;
      e.mesh.rotation.set(0, 0, 0);
    });
  }

  // --------------------------------------------------------------- camera
  var CAM_DEFAULT = { theta: 0.55, phi: 1.38, radius: 4.4 };
  var orbit = {
    theta: CAM_DEFAULT.theta,
    phi: CAM_DEFAULT.phi,
    radius: CAM_DEFAULT.radius
  };
  var target = new THREE.Vector3(0, 0.95, 0);

  function updateCamera() {
    var sp = Math.sin(orbit.phi);
    camera.position.set(
      target.x + orbit.radius * sp * Math.sin(orbit.theta),
      target.y + orbit.radius * Math.cos(orbit.phi),
      target.z + orbit.radius * sp * Math.cos(orbit.theta)
    );
    camera.lookAt(target);
  }

  var camTween = null;

  function resetCamera() {
    camTween = null;
    orbit.theta = CAM_DEFAULT.theta;
    orbit.phi = CAM_DEFAULT.phi;
    orbit.radius = CAM_DEFAULT.radius;
    target.y = 0.95;
    updateCamera();
  }

  // Preset camera angles for quick cuts. "ty" is the height the camera looks at.
  var PRESETS = {
    front: { theta: 0, phi: 1.45, radius: 4.4, ty: 0.95 },
    side: { theta: Math.PI / 2, phi: 1.45, radius: 4.4, ty: 0.95 },
    iso: { theta: Math.PI / 4, phi: 1.15, radius: 5.2, ty: 0.95 },
    close: { theta: 0.3, phi: 1.5, radius: 2.1, ty: 1.62 }
  };

  // Preset values scaled to the current character height.
  function presetTarget(name) {
    var p = PRESETS[name] || PRESETS.front;
    var sy = root.scale.y;
    return {
      theta: p.theta,
      phi: p.phi,
      radius: p.radius * (name === 'close' ? sy : Math.max(1, sy)),
      ty: p.ty * sy
    };
  }

  function setCameraPreset(name, smooth) {
    if (!PRESETS[name]) return;
    var to = presetTarget(name);
    if (!smooth) {
      camTween = null;
      orbit.theta = to.theta;
      orbit.phi = to.phi;
      orbit.radius = to.radius;
      target.y = to.ty;
      updateCamera();
      return;
    }
    var d = to.theta - orbit.theta;
    d = Math.atan2(Math.sin(d), Math.cos(d));
    camTween = {
      t: 0,
      dur: 0.6,
      from: { theta: orbit.theta, phi: orbit.phi, radius: orbit.radius, ty: target.y },
      dTheta: d,
      to: to
    };
  }

  function stepCameraTween(dt) {
    var tw = camTween;
    if (!tw) return;
    tw.t += dt / tw.dur;
    var k = Math.min(1, tw.t);
    var e = k * k * (3 - 2 * k);
    orbit.theta = tw.from.theta + tw.dTheta * e;
    orbit.phi = tw.from.phi + (tw.to.phi - tw.from.phi) * e;
    orbit.radius = tw.from.radius + (tw.to.radius - tw.from.radius) * e;
    target.y = tw.from.ty + (tw.to.ty - tw.from.ty) * e;
    updateCamera();
    if (k >= 1) camTween = null;
  }

  var pointers = {};

  function pointerCount() {
    return Object.keys(pointers).length;
  }

  function pinchDistance() {
    var ids = Object.keys(pointers);
    if (ids.length < 2) return 0;
    var a = pointers[ids[0]];
    var b = pointers[ids[1]];
    var dx = a.x - b.x;
    var dy = a.y - b.y;
    return Math.sqrt(dx * dx + dy * dy);
  }

  var lastPinch = 0;

  canvas.addEventListener('pointerdown', function (e) {
    try { canvas.setPointerCapture(e.pointerId); } catch (err) { /* ignore */ }
    camTween = null;
    pointers[e.pointerId] = { x: e.clientX, y: e.clientY };
    lastPinch = pointerCount() === 2 ? pinchDistance() : 0;
    e.preventDefault();
  });

  canvas.addEventListener('pointermove', function (e) {
    var p = pointers[e.pointerId];
    if (!p) return;
    var n = pointerCount();

    if (n === 1) {
      orbit.theta -= (e.clientX - p.x) * 0.01;
      orbit.phi = clamp(orbit.phi - (e.clientY - p.y) * 0.01, 0.2, 1.65);
      p.x = e.clientX;
      p.y = e.clientY;
    } else if (n === 2) {
      p.x = e.clientX;
      p.y = e.clientY;
      var d = pinchDistance();
      if (lastPinch > 0 && d > 0) {
        orbit.radius = clamp(orbit.radius * lastPinch / d, 1.5, 10);
      }
      lastPinch = d;
    }

    updateCamera();
    e.preventDefault();
  });

  function endPointer(e) {
    delete pointers[e.pointerId];
    lastPinch = pointerCount() === 2 ? pinchDistance() : 0;
  }

  canvas.addEventListener('pointerup', endPointer);
  canvas.addEventListener('pointercancel', endPointer);

  canvas.addEventListener('wheel', function (e) {
    orbit.radius = clamp(orbit.radius * (e.deltaY > 0 ? 1.08 : 0.92), 1.5, 10);
    updateCamera();
    e.preventDefault();
  }, { passive: false });

  // --------------------------------------------------------- environments
  var ENVS = {
    studio: {
      bg: 0x12151c, fog: 0x12151c, near: 9, far: 20, ground: 0x1d2230, showGround: true, grid: true,
      hemiSky: 0xdfe8ff, hemiGround: 0x2a2f3d, hemi: 0.85, sunColor: 0xffffff, sun: 0.9, rim: 0.35, stars: false
    },
    day: {
      bg: 0x8fd0f5, fog: 0xbfe6fa, near: 12, far: 40, ground: 0x58b45a, showGround: true, grid: false,
      hemiSky: 0xffffff, hemiGround: 0x6f9a55, hemi: 1.0, sunColor: 0xfff4d6, sun: 1.0, rim: 0.15, stars: false
    },
    underground: {
      bg: 0x1c120b, fog: 0x1c120b, near: 5, far: 14, ground: 0x7a4a2a, showGround: true, grid: false,
      hemiSky: 0xffd2a3, hemiGround: 0x3a2314, hemi: 0.75, sunColor: 0xffc080, sun: 0.5, rim: 0.1, stars: false
    },
    rock: {
      bg: 0x101216, fog: 0x101216, near: 5, far: 14, ground: 0x4b4e57, showGround: true, grid: false,
      hemiSky: 0xaab4c8, hemiGround: 0x22252d, hemi: 0.6, sunColor: 0xdfe6f5, sun: 0.7, rim: 0.3, stars: false
    },
    lava: {
      bg: 0x2a0904, fog: 0x4a1206, near: 5, far: 16, ground: 0xb23a0c, showGround: true, grid: false,
      hemiSky: 0xffb070, hemiGround: 0xa02808, hemi: 1.0, sunColor: 0xff8a4a, sun: 0.6, rim: 0.5, stars: false
    },
    space: {
      bg: 0x02030a, fog: 0x02030a, near: 20, far: 60, ground: 0x111122, showGround: false, grid: false,
      hemiSky: 0x8899ff, hemiGround: 0x111122, hemi: 0.55, sunColor: 0xffffff, sun: 1.1, rim: 0.5, stars: true
    },
    ocean: {
      bg: 0x0a5f8f, fog: 0x0a5f8f, near: 6, far: 22, ground: 0x1c86b8, showGround: true, grid: false,
      hemiSky: 0xc8f0ff, hemiGround: 0x08405e, hemi: 0.9, sunColor: 0xffffff, sun: 0.8, rim: 0.2, stars: false
    }
  };
  var previewEnv = 'studio';

  function applyEnvironment(name) {
    var e = ENVS[name] || ENVS.studio;
    scene.background.set(e.bg);
    scene.fog.color.set(e.fog);
    scene.fog.near = e.near;
    scene.fog.far = e.far;
    ground.material.color.set(e.ground);
    ground.visible = e.showGround;
    blob.visible = e.showGround;
    grid.visible = e.grid;
    hemi.color.set(e.hemiSky);
    hemi.groundColor.set(e.hemiGround);
    hemi.intensity = e.hemi;
    sun.color.set(e.sunColor);
    sun.intensity = e.sun;
    rim.intensity = e.rim;
    stars.visible = !!e.stars;
  }

  // What the preview shows when no sequence is playing.
  function setEnvironment(name) {
    previewEnv = ENVS[name] ? name : 'studio';
    if (!seq) applyEnvironment(previewEnv);
  }

  // ------------------------------------------------------------- sequence
  var seq = null;

  function notifySeq(state, index) {
    try {
      window.AndroidBridge.onSeqState(state, index);
    } catch (err) { /* not running inside the app */ }
  }

  function cleanShot(s) {
    s = s || {};
    return {
      dur: num(s.dur, 4, 0.5, 60),
      env: ENVS[s.env] ? s.env : 'studio',
      anim: s.anim || 'idle',
      speedFrom: num(s.speedFrom, 1, 0.1, 16),
      speedTo: num(s.speedTo, 1, 0.1, 16),
      camFrom: PRESETS[s.camFrom] ? s.camFrom : 'front',
      camTo: PRESETS[s.camTo] ? s.camTo : 'same',
      orbitDeg: num(s.orbitDeg, 0, 0, 720),
      shake: num(s.shake, 0, 0, 1),
      transition: s.transition || 'cut',
      emotion: EMOTIONS[s.emotion] ? s.emotion : 'neutral',
      look: s.look || 'front'
    };
  }

  function startShot(i) {
    seq.i = i;
    seq.t = 0;
    var s = seq.shots[i];
    applyEnvironment(s.env);
    camTween = null;
    animTime = 0;
    seq.speed = s.speedFrom;

    if (s.transition === 'fade') {
      fadeMat.color.set(0x000000);
      fade.dur = 0.35;
      fade.t = 0;
      fadeMat.opacity = 1;
    } else if (s.transition === 'flash') {
      fadeMat.color.set(0xffffff);
      fade.dur = 0.18;
      fade.t = 0;
      fadeMat.opacity = 1;
    } else {
      fade.t = 1;
      fadeMat.opacity = 0;
    }
    notifySeq('shot', i);
  }

  function seqCamera(s, u) {
    var a = presetTarget(s.camFrom);
    var b = s.camTo === 'same' ? a : presetTarget(s.camTo);
    var e = u * u * (3 - 2 * u);
    var dTheta = Math.atan2(Math.sin(b.theta - a.theta), Math.cos(b.theta - a.theta));
    orbit.theta = a.theta + dTheta * e + rad(s.orbitDeg) * u;
    orbit.phi = a.phi + (b.phi - a.phi) * e;
    orbit.radius = a.radius + (b.radius - a.radius) * e;
    target.y = a.ty + (b.ty - a.ty) * e;
    updateCamera();
    if (s.shake > 0) {
      var amp = 0.05 * s.shake;
      camera.position.x += (Math.random() - 0.5) * 2 * amp;
      camera.position.y += (Math.random() - 0.5) * 2 * amp;
      camera.position.z += (Math.random() - 0.5) * 2 * amp;
    }
  }

  function finishSequence(completed) {
    if (!seq) return;
    var wasRecording = seq.record;
    seq = null;
    applyEnvironment(previewEnv);
    fade.t = 1;
    fadeMat.opacity = 0;
    if (wasRecording) stopRecording();
    notifySeq(completed ? 'finished' : 'stopped', 0);
  }

  function playSequence(list, record) {
    if (!list || !list.length) return;
    if (seq) finishSequence(false);

    if (record) {
      startRecording();
      if (!rec.active) return;
    }

    var shots = [];
    for (var i = 0; i < list.length; i++) shots.push(cleanShot(list[i]));
    seq = { shots: shots, i: 0, t: 0, speed: 1, record: !!record };
    startShot(0);
  }

  function stopSequence() {
    finishSequence(false);
  }

  function stepSequence(dt) {
    if (!seq) return;
    var s = seq.shots[seq.i];
    seq.t += dt;
    var u = Math.min(1, seq.t / s.dur);
    var e = u * u * (3 - 2 * u);
    seq.speed = s.speedFrom * Math.pow(s.speedTo / s.speedFrom, e);
    seqCamera(s, u);
    if (seq.t >= s.dur) {
      if (seq.i + 1 < seq.shots.length) {
        startShot(seq.i + 1);
      } else {
        finishSequence(true);
      }
    }
  }

  function stepFade(dt) {
    if (fade.t >= 1) return;
    fade.t = Math.min(1, fade.t + dt / fade.dur);
    fadeMat.opacity = 1 - fade.t;
  }

  // ------------------------------------------------------------ recording
  var REC_W = 720;
  var REC_H = 1280;
  var REC_FPS = 30;
  var REC_MAX_SECONDS = 180;
  var rec = {
    active: false,
    fixed: false,
    failed: false,
    recorder: null,
    stream: null,
    queue: Promise.resolve(),
    timer: 0
  };

  function notify(state, msg) {
    try {
      window.AndroidBridge.onRecState(state, msg || '');
    } catch (err) { /* not running inside the app */ }
  }

  function applyRecordSize() {
    renderer.setPixelRatio(1);
    renderer.setSize(REC_W, REC_H, false);
    camera.aspect = REC_W / REC_H;
    camera.updateProjectionMatrix();
  }

  function stamp() {
    var d = new Date();
    function two(n) { return (n < 10 ? '0' : '') + n; }
    return d.getFullYear() + two(d.getMonth() + 1) + two(d.getDate()) + '_' +
      two(d.getHours()) + two(d.getMinutes()) + two(d.getSeconds());
  }

  // Send one recorded Blob to Kotlin in small base64 pieces.
  function sendBlob(blob) {
    var CH = 393216;
    var pos = 0;
    function next() {
      if (pos >= blob.size) return Promise.resolve();
      var slice = blob.slice(pos, Math.min(pos + CH, blob.size));
      pos += CH;
      return new Promise(function (resolve, reject) {
        var fr = new FileReader();
        fr.onload = function () {
          var s = String(fr.result);
          var b64 = s.substring(s.indexOf(',') + 1);
          var ok = false;
          try { ok = window.AndroidBridge.recChunk(b64); } catch (err) { ok = false; }
          if (ok) resolve(); else reject(new Error('write failed'));
        };
        fr.onerror = function () { reject(fr.error); };
        fr.readAsDataURL(slice);
      }).then(next);
    }
    return next();
  }

  function cleanupRecording() {
    clearTimeout(rec.timer);
    if (rec.stream) {
      rec.stream.getTracks().forEach(function (t) { t.stop(); });
    }
    rec.stream = null;
    rec.recorder = null;
    rec.active = false;
    rec.fixed = false;
    lastW = 0;
    lastH = 0;
  }

  function startRecording() {
    if (rec.active) return;
    if (!window.MediaRecorder || !canvas.captureStream) {
      notify('error', 'Video recording is not supported on this device.');
      return;
    }

    rec.fixed = true;
    applyRecordSize();
    rec.failed = false;
    rec.stream = canvas.captureStream(REC_FPS);

    var candidates = [
      'video/mp4;codecs=avc1.42E01E',
      'video/mp4',
      'video/webm;codecs=vp9',
      'video/webm;codecs=vp8',
      'video/webm'
    ];
    var recorder = null;
    var used = '';
    for (var i = 0; i < candidates.length; i++) {
      var m = candidates[i];
      if (MediaRecorder.isTypeSupported && !MediaRecorder.isTypeSupported(m)) continue;
      try {
        recorder = new MediaRecorder(rec.stream, { mimeType: m, videoBitsPerSecond: 6000000 });
        used = m;
        break;
      } catch (err) {
        recorder = null;
      }
    }
    if (!recorder) {
      try {
        recorder = new MediaRecorder(rec.stream);
        used = recorder.mimeType || 'video/webm';
      } catch (err) {
        recorder = null;
      }
    }
    if (!recorder) {
      cleanupRecording();
      notify('error', 'This device cannot record video from the 3D view.');
      return;
    }

    var isMp4 = used.indexOf('mp4') >= 0;
    var name = 'ToonRig3D_' + stamp() + (isMp4 ? '.mp4' : '.webm');
    var begun = false;
    try { begun = window.AndroidBridge.recBegin(name, isMp4 ? 'video/mp4' : 'video/webm'); } catch (err) { begun = false; }
    if (!begun) {
      cleanupRecording();
      notify('error', 'Could not create the video file in Movies/ToonRig3D.');
      return;
    }

    rec.queue = Promise.resolve();
    recorder.ondataavailable = function (e) {
      if (e.data && e.data.size > 0) {
        rec.queue = rec.queue.then(function () {
          if (rec.failed) return null;
          return sendBlob(e.data);
        }).catch(function () {
          rec.failed = true;
        });
      }
    };
    recorder.onerror = function () {
      rec.failed = true;
      try { if (recorder.state !== 'inactive') recorder.stop(); } catch (err) { /* ignore */ }
    };
    recorder.onstop = function () {
      rec.queue = rec.queue.then(function () {
        if (rec.failed) {
          try { window.AndroidBridge.recAbort(); } catch (err) { /* ignore */ }
          cleanupRecording();
          notify('error', 'Recording failed while saving. Please try again.');
          return;
        }
        var where = '';
        try { where = window.AndroidBridge.recEnd(); } catch (err) { where = ''; }
        cleanupRecording();
        notify('saved', where);
      });
    };

    recorder.start(1000);
    rec.recorder = recorder;
    rec.active = true;
    rec.timer = setTimeout(stopRecording, REC_MAX_SECONDS * 1000);
    notify('started', name);
  }

  function stopRecording() {
    if (!rec.active || !rec.recorder) return;
    rec.active = false;
    clearTimeout(rec.timer);
    notify('saving', '');
    try {
      rec.recorder.stop();
    } catch (err) {
      rec.failed = true;
      try { window.AndroidBridge.recAbort(); } catch (err2) { /* ignore */ }
      cleanupRecording();
      notify('error', 'Recording could not be stopped cleanly.');
    }
  }

  document.addEventListener('visibilitychange', function () {
    if (document.hidden && rec.active) stopRecording();
  });

  // ---------------------------------------------------------- render loop
  var lastW = 0;
  var lastH = 0;

  function resizeIfNeeded() {
    if (rec.fixed) return;
    var w = canvas.clientWidth;
    var h = canvas.clientHeight;
    if (w === 0 || h === 0) return;
    if (w === lastW && h === lastH) return;
    lastW = w;
    lastH = h;
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.setSize(w, h, false);
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
  }

  var lastTime = performance.now();

  function frame(now) {
    requestAnimationFrame(frame);
    if (typeof now !== 'number') now = performance.now();
    var dt = Math.min(0.05, Math.max(0, (now - lastTime) / 1000));
    lastTime = now;

    stepSequence(dt);
    if (seq !== null || anim.playing) {
      var timeScale = seq ? seq.speed : anim.speed;
      animTime += dt * timeScale;
      stepSpin(dt * (seq ? seq.speed : 1));
    }
    applyAnimation(dt);
    applySpin();
    stepCameraTween(dt);
    stepFade(dt);

    resizeIfNeeded();
    renderer.render(scene, camera);
  }

  updateCamera();
  frame();

  // --------------------------------------------------------- public API
  window.ToonRig = {
    setConfig: setConfig,
    setProps: setProps,
    setAnimation: setAnimation,
    resetAnimation: resetAnimation,
    resetCamera: resetCamera,
    setCameraPreset: setCameraPreset,
    startRecording: startRecording,
    stopRecording: stopRecording,
    setEnvironment: setEnvironment,
    playSequence: playSequence,
    stopSequence: stopSequence,
    rig: rig,
    scene: scene,
    camera: camera,
    renderer: renderer
  };

  try {
    if (window.AndroidBridge) {
      window.AndroidBridge.onReady();
    }
  } catch (err) {
    /* running outside the app (desktop browser) */
  }
})();
