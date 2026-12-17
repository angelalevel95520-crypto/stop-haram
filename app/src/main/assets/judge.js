// JUGE : regarde une image et dit s'il faut la flouter.
// Tout se passe dans l'appareil. Rien n'est envoyé sur Internet.
import { loadNsfw, nsfwScores } from './nsfw.bundle.js';
import * as HumanNS from './human.esm.js';
const Human = HumanNS.default && HumanNS.default.Human ? HumanNS.default : (HumanNS.Human ? HumanNS : HumanNS.default);

const NSFW_CLASSES = ['Drawing', 'Hentai', 'Neutral', 'Porn', 'Sexy'];

let human = null;
let ready = null;

export function initJudge(base = '.') {
  if (ready) return ready;
  ready = (async () => {
    human = new Human.Human({
      modelBasePath: base + '/models/human/',
      backend: 'webgl',
      debug: false,
      async: false,
      cacheSensitivity: 0,
      filter: { enabled: false },
      face: {
        enabled: true,
        detector: { modelPath: 'blazeface.json', rotation: false, maxDetected: 10, minConfidence: 0.3, return: false },
        mesh: { enabled: false },
        iris: { enabled: false },
        description: { enabled: true, modelPath: 'faceres.json', minConfidence: 0.1 },
        emotion: { enabled: false },
        antispoof: { enabled: false },
        liveness: { enabled: false },
      },
      body: { enabled: false },
      hand: { enabled: false },
      gesture: { enabled: false },
      segmentation: { enabled: false },
      object: { enabled: true, modelPath: 'centernet.json', minConfidence: 0.3, maxDetected: 10 },
    });
    await human.load();
    await human.warmup().catch(() => {});
    await loadNsfw(base + '/models/nsfw/model.json');
    return true;
  })();
  return ready;
}

/**
 * source : canvas / ImageBitmap / image
 * who : 'women' | 'men' | 'both'  (qui il faut flouter)
 * Retourne { blur: true/false, reason: '...', ... }
 */
export async function judge(source, who = 'women') {
  await initJudge();
  const res = { blur: false, reason: 'ok', nsfw: 0, faces: [], persons: 0 };

  // 1. Nudité / tenue indécente (toutes images, pour tout le monde)
  const s = await nsfwScores(source);
  res.nsfw = s.Porn + s.Hentai + s.Sexy;
  res.scores = s;
  if (s.Porn + s.Hentai > 0.2 || s.Sexy > 0.25) {
    res.blur = true;
    res.reason = 'nudite';
    return res;
  }

  // 2. Visages et personnes
  const r = await human.detect(source);
  res.faces = r.face.filter((f) => f.score >= 0.55).map((f) => ({ gender: f.gender, score: f.genderScore ?? 0, det: f.score }));
  res.persons = r.object.filter((o) => o.label === 'person').length;

  const wantWomen = who === 'women' || who === 'both';
  const wantMen = who === 'men' || who === 'both';

  for (const f of res.faces) {
    if (f.score < 0.5) { if (f.det >= 0.85) { res.blur = true; res.reason = 'visage-incertain'; return res; } continue; }
    if (f.gender === 'female' && wantWomen) { res.blur = true; res.reason = 'femme'; return res; }
    if (f.gender === 'male' && wantMen) { res.blur = true; res.reason = 'homme'; return res; }
  }
  // Personne vue sans visage lisible (de dos, de loin) : on floute par prudence
  const solidPersons = r.object.filter((o) => o.label === 'person' && o.score >= 0.35).length;
  if (solidPersons > res.faces.length) {
    res.blur = true;
    res.reason = 'personne-sans-visage';
  }
  return res;
}

// Version rapide (écran du téléphone) : seulement la nudité / tenue indécente, sans regarder les visages.
export async function judgeFast(source) {
  await initJudge();
  const s = await nsfwScores(source);
  const bad = (s.Porn + s.Hentai > 0.2) || (s.Sexy > 0.25);
  return { blur: bad, reason: bad ? 'nudite' : 'ok', scores: s };
}
