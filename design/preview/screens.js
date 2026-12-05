/* The twelve screens, rendered with the shared primitives. */
function barChart(bars, { w = 348, h = 200, unit = "kcal", highlight = 6 } = {}) {
  const left = 34, bottom = h - 26, top = 8;
  const maxVal = 800;
  const steps = 4;
  const plotW = w - left, plotH = bottom - top;
  let grid = "";
  for (let i = 0; i <= steps; i++) {
    const y = bottom - (plotH * i) / steps;
    const val = (maxVal * i) / steps;
    grid += `<line x1="${left}" y1="${y}" x2="${w}" y2="${y}" stroke="${i === 0 ? C.axis : C.grid}" stroke-width="1"/>
      <text x="${left - 6}" y="${y + 4}" text-anchor="end" font-size="12" font-family="Inter" font-weight="500" fill="${C.secondary}">${val >= 1000 ? val / 1000 + "k" : val}</text>`;
  }
  const slot = plotW / bars.length;
  const barW = Math.min(slot * 0.56, 22);
  const rects = bars.map((b, i) => {
    const hh = Math.max((b.keto / maxVal) * plotH, 3);
    const x = left + slot * i + slot / 2 - barW / 2;
    const on = i === highlight || i === bars.length - 1;
    return `<rect x="${x}" y="${bottom - hh}" width="${barW}" height="${hh}" rx="4" fill="${on ? C.accent : "#3A2A22"}"/>`;
  }).join("");
  const labels = bars.map((b, i) => {
    const x = left + slot * i + slot / 2;
    return `<text x="${x}" y="${bottom + 18}" text-anchor="middle" font-size="12" font-family="Inter" font-weight="500" fill="${C.secondary}">${b.d}</text>`;
  }).join("");
  const tipW = 104;
  const tipX = Math.min(Math.max(left + slot * highlight + slot / 2 - tipW / 2, left), w - tipW - 2);
  return `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">${grid}${rects}${labels}
    <g>
      <rect x="${tipX}" y="4" width="${tipW}" height="26" rx="8" fill="${C.elevated}" stroke="${C.outline}"/>
      <text x="${tipX + tipW / 2}" y="21" text-anchor="middle" font-size="12" font-family="Inter" font-weight="600" fill="${C.text}">${bars[highlight].d} · ${bars[highlight].keto} ${unit}</text>
    </g>
  </svg>`;
}

function lineChart(w = 348, h = 220) {
  const points = [92, 96, 101, 108, 118, 126, 133, 138, 131, 124, 118, 121, 128, 122, 112, 104];
  const yMin = 60, yMax = 180;
  const left = 34, bottom = h - 26, top = 8;
  const plotW = w - left, plotH = bottom - top;
  const step = plotW / (points.length - 1);
  const y = v => bottom - ((Math.min(Math.max(v, yMin), yMax) - yMin) / (yMax - yMin)) * plotH;
  const pts = points.map((v, i) => [left + step * i, y(v)]);
  let d = `M${pts[0][0]},${pts[0][1]}`;
  for (let i = 0; i < pts.length - 1; i++) {
    const [x0, y0] = pts[i], [x1, y1] = pts[i + 1];
    const mx = (x0 + x1) / 2;
    d += ` C${mx},${y0} ${mx},${y1} ${x1},${y1}`;
  }
  const fill = `${d} L${pts[pts.length - 1][0]},${bottom} L${pts[0][0]},${bottom} Z`;
  let grid = "";
  [0, 1, 2, 3].forEach(i => {
    const yy = bottom - (plotH * i) / 3;
    const v = yMin + ((yMax - yMin) * i) / 3;
    grid += `<line x1="${left}" y1="${yy}" x2="${w}" y2="${yy}" stroke="${i === 0 ? C.axis : C.grid}" stroke-width="1"/>
      <text x="${left - 6}" y="${yy + 4}" text-anchor="end" font-size="12" font-family="Inter" fill="${C.secondary}">${Math.round(v)}</text>`;
  });
  const labels = ["00 h", "06 h", "12 h", "18 h", "24 h"].map((l, i, arr) => {
    const x = left + (plotW * i) / (arr.length - 1);
    const anchor = i === 0 ? "start" : i === arr.length - 1 ? "end" : "middle";
    return `<text x="${x}" y="${bottom + 18}" text-anchor="${anchor}" font-size="12" font-family="Inter" fill="${C.secondary}">${l}</text>`;
  }).join("");
  return `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">
    <defs><linearGradient id="hrFill" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0%" stop-color="${C.accent}" stop-opacity=".32"/><stop offset="100%" stop-color="${C.accent}" stop-opacity="0"/>
    </linearGradient></defs>
    ${grid}
    <path d="${fill}" fill="url(#hrFill)"/>
    <path d="${d}" fill="none" stroke="${C.accent}" stroke-width="2" stroke-linecap="round"/>
    ${labels}
  </svg>`;
}

function hypnogram(w = 316, h = 190) {
  const lanes = [
    ["Éveillé", C.sleepAwake, [0, .02, .21, .26, .52, .54, .78, .8]],
    ["REM", C.sleepRem, [.06, .14, .32, .44, .62, .72, .86, .93]],
    ["Léger", C.sleepLight, [0, .1, .18, .34, .46, .6, .7, .84, .9, 1]],
    ["Profond", C.sleepDeep, [.1, .2, .36, .46, .58, .66]],
  ];
  const left = 62, top = 6, bottom = h - 26;
  const plotW = w - left, plotH = bottom - top;
  const laneH = plotH / 4, gap = 3, barH = laneH - gap;
  let out = "";
  lanes.forEach(([name, color, ranges], lane) => {
    const y = top + laneH * lane + barH / 2;
    out += `<text x="${left - 8}" y="${y + 4}" text-anchor="end" font-size="12" font-family="Inter" font-weight="500" fill="${C.secondary}">${name}</text>`;
    for (let i = 0; i < ranges.length; i += 2) {
      const x0 = left + plotW * ranges[i];
      const x1 = left + plotW * (ranges[i + 1] ?? ranges[i] + .02);
      out += `<rect x="${x0}" y="${top + laneH * lane}" width="${Math.max(x1 - x0, 3)}" height="${barH}" rx="3" fill="${color}"/>`;
    }
  });
  for (let i = 0; i <= 4; i++) {
    const x = left + (plotW * i) / 4;
    out += `<line x1="${x}" y1="${top}" x2="${x}" y2="${bottom}" stroke="${i === 0 || i === 4 ? C.axis : C.grid}" stroke-width="1"/>`;
  }
  ["22 h", "00 h", "02 h", "04 h", "06 h"].forEach((l, i, arr) => {
    const x = left + (plotW * i) / (arr.length - 1);
    const anchor = i === 0 ? "start" : i === arr.length - 1 ? "end" : "middle";
    out += `<text x="${x}" y="${bottom + 18}" text-anchor="${anchor}" font-size="12" font-family="Inter" fill="${C.secondary}">${l}</text>`;
  });
  return `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}">${out}
    <text x="${left - 8}" y="${top + laneH * 4 - 2}" text-anchor="end" font-size="0" fill="${C.secondary}"></text>
  </svg>`;
}

function ring(progress, size, stroke, label, sublabel, extra) {
  const r = (size - stroke) / 2;
  const circ = 2 * Math.PI * r;
  return `<div style="position:relative;width:${size}px;height:${size}px">
    <svg width="${size}" height="${size}" viewBox="0 0 ${size} ${size}">
      <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${C.outline}" stroke-width="${stroke}"/>
      <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${C.accent}" stroke-width="${stroke}"
        stroke-linecap="round" stroke-dasharray="${circ * progress} ${circ}"
        transform="rotate(-90 ${size / 2} ${size / 2})"/>
    </svg>
    <div style="position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;padding:0 ${stroke * 2}px">
      <div class="display tnum" style="font-size:${label.size}px;line-height:1">${label.text}</div>
      ${sublabel ? `<div class="caption muted ring-caption">${sublabel}</div>` : ""}
      ${extra || ""}
    </div>
  </div>`;
}

function hexBadge(name, unlocked, footer) {
  return `<div class="badgeitem ${unlocked ? "unlocked" : ""}">
    <div class="hex ${unlocked ? "unlocked" : ""}">
      ${icon(unlocked ? "check" : "lock", 16, unlocked ? C.onAccent : C.disabled, 2.4)}
      ${unlocked
        ? `<div class="hex-date">${footer}</div>`
        : `<div class="hex-progress">${footer}</div>`}
    </div>
    <div class="name caption" style="height:34px;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden">${name}</div>
  </div>`;
}

/* --------------------------------------------------------------- screens */
const screens = [];

/* 01 — Activité */
screens.push({
  n: 1, title: "Activité", hint: "412 × 915 dp",
  html: phone({
    active: "activity",
    body: `<div class="scroll">
      <h2 class="overline">Activité</h2>
      <div class="card accent" style="margin-bottom:12px">
        <div class="caption" style="color:${C.onAccent};letter-spacing:1.1px;text-transform:uppercase;font-weight:600">Durée active aujourd'hui</div>
        <div class="display tnum" style="margin-top:6px;color:${C.onAccent}">48 min</div>
        <div class="row" style="gap:20px;margin-top:14px;align-items:flex-end">
          <div><div class="caption" style="color:${C.onAccent};letter-spacing:.9px;font-weight:600">CALORIES</div>
            <div class="row" style="gap:3px;align-items:flex-end"><span class="title">612</span><span class="caption" style="color:${C.onAccent}">kcal</span></div></div>
          <div><div class="caption" style="color:${C.onAccent};letter-spacing:.9px;font-weight:600">DISTANCE</div>
            <div class="title">8,2 km</div></div>
          <div><div class="caption" style="color:${C.onAccent};letter-spacing:.9px;font-weight:600">POULS</div>
            <div class="row" style="gap:3px;align-items:flex-end"><span class="title">128</span><span class="caption" style="color:${C.onAccent}">bpm</span></div></div>
        </div>
        <div class="row" style="margin-top:14px;align-items:flex-end">
          ${sparkline([92, 96, 101, 108, 118, 126, 133, 128, 118, 112], 236, 34, C.onAccent)}
          <span class="caption" style="color:${C.onAccent};margin-left:auto;font-weight:600">133 bpm</span>
        </div>
      </div>
      <div class="btn primary" style="margin-bottom:16px">${icon("play", 18, C.onAccent)} Démarrer une séance</div>
      <h2 class="overline">Dernières séances</h2>
      <div class="stack s">
        ${DATA.sessions.map(s => `<div class="card" style="padding:12px 14px">
          <div class="row">
            <div style="width:40px;height:40px;border-radius:12px;background:${C.elevated};display:flex;align-items:center;justify-content:center">${icon(s.icon, 22, C.accent)}</div>
            <div style="flex:1;min-width:0">
              <div class="body">${s.type}</div>
              <div class="caption muted">${s.distance} · ${s.date} · ${s.duration}</div>
            </div>
            ${sparkline([3, 6, 4, 9, 6, 11, 8, 12, 7], 54, 28, C.accent)}
            ${icon("chevronRight", 18, C.disabled)}
          </div>
        </div>`).join("")}
      </div>
    </div>`,
  }),
});

/* 02 — Résumé */
screens.push({
  n: 2, title: "Résumé", hint: "anneau sans graduation décorative",
  html: phone({
    active: "summary",
    body: `<div class="scroll">
      <h2 class="overline">Résumé</h2>
      <div style="display:flex;flex-direction:column;align-items:center;margin-bottom:2px">
        ${ring(1, 196, 12, { text: "11 324", size: 44 }, "pas", `<div class="caption muted">Objectif 10 000 · 113 %</div>`)}
      </div>
      <div class="row" style="gap:8px;margin-top:14px">
        <div class="tile"><div class="k">Calories</div><div class="v tnum">612<span class="caption muted" style="margin-left:3px">kcal</span></div><div class="c success">+8 % vs hier</div></div>
        <div class="tile"><div class="k">Pas</div><div class="v tnum">11 324</div><div class="c success">+12 % vs hier</div></div>
      </div>
      <div class="row" style="gap:8px;margin-top:8px">
        <div class="tile"><div class="k">Distance</div><div class="v tnum">8,2<span class="caption muted" style="margin-left:3px">km</span></div><div class="c success">+5 % vs hier</div></div>
        <div class="tile"><div class="k">Pouls</div><div class="v tnum">128<span class="caption muted" style="margin-left:3px">bpm</span></div><div class="c" style="color:${C.danger};opacity:.85">−3 % vs hier</div></div>
      </div>
      <h2 class="overline" style="margin-top:14px">Aller plus loin</h2>
      <div class="listgroup">
        ${[
          ["stats", "Détails", "Calories, pas et distance par période"],
          ["heartRate", "Fréquence cardiaque", "Courbe et zones cardiaques"],
          ["moon", "Sommeil", "Durée, phases et qualité"],
          ["target", "Objectifs", "68 % de l'objectif hebdomadaire"],
          ["trophy", "Succès", "3 sur 7 débloqués"],
        ].map(([ic, t, sub], i) => `${i ? '<div class="divider"></div>' : ""}
          <div class="listrow" style="min-height:52px;padding:8px 16px">${icon(ic, 22, C.secondary)}
            <div style="flex:1"><div class="body" style="font-size:15px">${t}</div><div class="caption muted">${sub}</div></div>
            <span class="chev">${icon("chevronRight", 18, C.disabled)}</span>
          </div>`).join("")}
      </div>
    </div>`,
  }),
});

/* 03 — Détails */
screens.push({
  n: 3, title: "Détails", hint: "histogramme gradué + infobulle",
  html: phone({
    title: "Détails", nav: false,
    body: `<div class="scroll">
      <div class="segmented" style="margin-bottom:10px">
        ${["JOUR", "SEMAINE", "MOIS", "ANNÉE"].map((s, i) => `<div class="seg ${i === 1 ? "active" : ""}"><span>${s}</span></div>`).join("")}
      </div>
      <div class="datestepper" style="margin-bottom:16px">
        <span class="arrow">${icon("chevronLeft", 22, C.secondary)}</span><span>01/12 – 07/12</span><span class="arrow">${icon("chevronRight", 22, C.disabled)}</span>
      </div>
      <div class="row" style="align-items:flex-end;gap:6px">
        <span class="display tnum">3 742</span><span class="body muted" style="padding-bottom:10px">kcal</span>
      </div>
      <div class="label-t" style="margin:4px 0 16px"><span class="success">+18 %</span> <span class="secondary muted">vs semaine dernière</span></div>
      <div class="card" style="padding:12px 8px 8px">${barChart(DATA.week, { w: 316, h: 196 })}</div>
      <div class="row" style="gap:8px;margin-top:12px">
        <div class="tile"><div class="k">Calories</div><div class="v tnum">3 742<span class="caption muted" style="margin-left:3px">kcal</span></div><div class="c">Total période</div></div>
        <div class="tile"><div class="k">Pas</div><div class="v tnum">68 402</div><div class="c">Cumul</div></div>
      </div>
      <div class="row" style="gap:8px;margin-top:8px">
        <div class="tile"><div class="k">Distance</div><div class="v tnum">49,4<span class="caption muted" style="margin-left:3px">km</span></div><div class="c"></div></div>
        <div class="tile"><div class="k">Moyenne</div><div class="v tnum">535<span class="caption muted" style="margin-left:3px">kcal</span></div><div class="c">Par jour</div></div>
      </div>
    </div>`,
  }),
});

/* 04 — Fréquence cardiaque */
screens.push({
  n: 4, title: "Fréquence cardiaque", hint: "zones lisibles, zone active marquée",
  html: phone({
    title: "Fréquence cardiaque", nav: false,
    body: `<div class="scroll">
      <div class="segmented" style="margin-bottom:10px">
        ${["JOUR", "SEMAINE", "MOIS", "ANNÉE"].map((s, i) => `<div class="seg ${i === 0 ? "active" : ""}"><span>${s}</span></div>`).join("")}
      </div>
      <div class="datestepper" style="margin-bottom:14px">
        <span class="arrow">${icon("chevronLeft", 22, C.secondary)}</span><span>Aujourd'hui</span><span class="arrow">${icon("chevronRight", 22, C.disabled)}</span>
      </div>
      <div class="display tnum">128</div>
      <div class="caption muted" style="margin-bottom:14px">bpm · moyenne de la journée</div>
      <div class="card" style="padding:12px 8px 8px">${lineChart(316, 200)}</div>
      <div class="row" style="gap:8px;margin-top:12px">
        <div class="tile" style="padding:12px"><div class="k" style="font-size:11px">Moy.</div><div class="v tnum" style="font-size:18px">128<span class="caption muted"> bpm</span></div></div>
        <div class="tile" style="padding:12px"><div class="k" style="font-size:11px">Max</div><div class="v tnum" style="font-size:18px">171</div></div>
        <div class="tile" style="padding:12px"><div class="k" style="font-size:11px">Min</div><div class="v tnum" style="font-size:18px">54</div></div>
      </div>
      <div class="card" style="margin-top:12px">
        <div class="caption" style="letter-spacing:1.2px;text-transform:uppercase;font-weight:600;color:${C.secondary}">Zones cardiaques</div>
        <div style="margin-top:10px;display:flex;flex-direction:column;gap:8px">
          ${DATA.zones.map((z, i) => {
            const colors = [C.zoneRest, C.zoneLight, C.zoneCardio, C.zoneIntense, C.zoneMax];
            const active = i === DATA.currentZone;
            return `<div class="row" style="gap:8px">
              <span class="caption" style="width:56px;color:${active ? C.text : C.secondary}">${z.name}</span>
              <span class="caption muted" style="width:56px">${z.range}</span>
              <div style="flex:1;height:8px;border-radius:999px;background:${C.outline};overflow:hidden">
                <div style="width:${Math.max(6, (z.minutes / 60) * 100)}%;height:100%;background:${colors[i]}"></div>
              </div>
              <span class="caption" style="width:54px;text-align:right;color:${active ? C.text : C.secondary}">${active ? "● " : ""}${z.minutes} min</span>
            </div>`;
          }).join("")}
        </div>
        <div class="caption muted" style="margin-top:10px">Zones calculées sur une FC max de 190 bpm (220 − âge).</div>
      </div>
    </div>`,
  }),
});

/* 05 — Sommeil */
screens.push({
  n: 5, title: "Sommeil", hint: "vrai hypnogramme, axe 22 h → 06 h",
  html: phone({
    title: "Sommeil", nav: false,
    body: `<div class="scroll">
      <div class="segmented" style="margin-bottom:10px">
        ${["JOUR", "SEMAINE", "MOIS", "ANNÉE"].map((s, i) => `<div class="seg ${i === 0 ? "active" : ""}"><span>${s}</span></div>`).join("")}
      </div>
      <div class="datestepper" style="margin-bottom:14px">
        <span class="arrow">${icon("chevronLeft", 22, C.secondary)}</span><span>Aujourd'hui</span><span class="arrow">${icon("chevronRight", 22, C.disabled)}</span>
      </div>
      <div class="display tnum">7 h 48</div>
      <div class="caption muted" style="margin-bottom:12px">Couché 22:41 · Réveil 06:54</div>
      <div class="card">
        <div class="caption" style="letter-spacing:1.2px;text-transform:uppercase;font-weight:600;color:${C.secondary}">Phases de la nuit</div>
        <div style="margin-top:4px">${hypnogram(316, 176)}</div>
        <div style="margin-top:10px;display:flex;flex-direction:column;gap:6px">
          ${[["Éveillé", C.sleepAwake, "18 min"], ["REM", C.sleepRem, "1 h 28"], ["Léger", C.sleepLight, "4 h 10"], ["Profond", C.sleepDeep, "1 h 52"]]
            .map(([l, c, v]) => `<div class="row"><span style="width:10px;height:10px;border-radius:3px;background:${c}"></span>
              <span class="caption muted" style="flex:1">${l}</span><span class="caption">${v}</span></div>`).join("")}
        </div>
      </div>
      <div class="card" style="margin-top:10px;padding:14px 16px">
        <div class="caption" style="letter-spacing:1.2px;text-transform:uppercase;font-weight:600;color:${C.secondary}">Qualité</div>
        <div class="row" style="align-items:flex-end;gap:4px"><span class="headline tnum">82</span><span class="caption muted" style="padding-bottom:6px">/ 100</span></div>
        <div class="caption muted" style="margin-top:4px">Calculé sur la durée de sommeil (7 h 48), la part de sommeil profond et REM et le nombre de réveils (2).</div>
      </div>
      <div class="row" style="gap:8px;margin-top:10px">
        <div class="card" style="flex:1;padding:12px"><div class="k caption muted" style="text-transform:uppercase;letter-spacing:.8px;font-size:11px">PROFOND</div><div class="title">1 h 52</div></div>
        <div class="card" style="flex:1;padding:12px"><div class="k caption muted" style="text-transform:uppercase;letter-spacing:.8px;font-size:11px">ÉVEILS</div><div class="title">18 min</div></div>
      </div>
    </div>`,
  }),
});

/* 06 — Réglages */
screens.push({
  n: 6, title: "Réglages", hint: "déconnexion en rouge",
  html: phone({
    active: "settings",
    body: `<div class="scroll">
      <h2 class="overline">Réglages</h2>
      <div class="row" style="gap:14px;margin-bottom:14px">
        <div style="width:64px;height:64px;border-radius:50%;background:${C.elevated};display:flex;align-items:center;justify-content:center" class="title">CR</div>
        <div style="flex:1">
          <div class="title">Camille Roux</div>
          <div class="row" style="gap:8px;margin-top:4px">
            <span class="badge accent">Premium</span>
            <span class="caption muted">camille@pulsefit.app</span>
          </div>
        </div>
      </div>
      <div class="listgroup">
        ${[
          ["bell", "Notifications", ""], ["ruler", "Unités", "Métrique (km)"], ["palette", "Apparence", "Toujours sombre"],
          ["shield", "Confidentialité et sécurité", ""], ["globe", "Langue", "Français"],
          ["watch", "Appareils connectés", "Health Connect connecté"], ["download", "Données et export", "Export CSV et suppression de compte"],
          ["info", "À propos", "Version 1.0.0"],
        ].map(([ic, t, sub], i) => `${i ? '<div class="divider"></div>' : ""}
          <div class="listrow">${icon(ic, 22, C.secondary)}
            <div style="flex:1"><div class="body" style="font-size:15px">${t}</div>${sub ? `<div class="caption muted">${sub}</div>` : ""}</div>
            <span class="chev">${icon("chevronRight", 18, C.disabled)}</span>
          </div>`).join("")}
      </div>
      <div style="margin-top:16px;display:flex;flex-direction:column;gap:8px">
        <div class="btn destructive">${icon("logout", 20, C.danger)} Se déconnecter</div>
        <div class="btn destructive">Supprimer mon compte</div>
      </div>
    </div>`,
  }),
});

/* 07 — Séances */
screens.push({
  n: 7, title: "Séances", hint: "filtres complets, rien de tronqué",
  html: phone({
    active: "sessions",
    body: `<div class="scroll tight">
      <h2 class="overline">Séances</h2>
      <div class="row" style="height:48px;border-radius:14px;background:${C.surface};padding:0 12px;gap:10px;margin-bottom:10px">
        ${icon("search", 20, C.secondary)}<span class="body muted">Rechercher une séance</span>
      </div>
      <div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:12px">
        ${["TOUT", "COURSE", "VÉLO", "RANDONNÉE", "MARCHE"].map((f, i) => `<span class="chip ${i === 0 ? "active" : ""}"><span style="min-width:56px;justify-content:center">${f}</span></span>`).join("")}
      </div>
      <div class="stack s">
        ${[...DATA.sessions, { type: "Marche", icon: "walk", date: "01/12", time: "12:20", distance: "2,4 km", duration: "28 min" },
          { type: "Course", icon: "run", date: "29/11", time: "07:05", distance: "10,0 km", duration: "1 h 02" }]
          .map(s => `<div class="card" style="padding:12px 14px">
            <div class="row">
              <div style="flex:1;min-width:0">
                <div class="body">${s.type}</div>
                <div class="caption muted">${s.date} · ${s.time}</div>
              </div>
              <div style="text-align:right"><div class="title">${s.distance}</div><div class="caption muted">${s.duration}</div></div>
              <div style="margin-left:10px">${sparkline([3, 7, 4, 9, 5, 11, 8], 50, 26, C.accent)}</div>
              ${icon("chevronRight", 18, C.disabled)}
            </div>
          </div>`).join("")}
      </div>
    </div>`,
  }),
});

/* 08 — Course en cours */
screens.push({
  n: 8, title: "Course en cours", hint: "aucune cote affichée à l'écran",
  html: phone({
    title: "Course", nav: false,
    body: `<div style="flex:1;display:flex;flex-direction:column;padding:8px 16px 24px;align-items:center">
      <div class="row" style="align-self:center;gap:6px;background:${C.elevated};border-radius:999px;padding:6px 12px">
        ${icon("gps", 16, C.success)}<span class="caption muted">GPS précis</span>
      </div>
      <div class="display tnum" style="font-size:64px;line-height:70px;margin-top:22px">0:24:18</div>
      <div class="row" style="gap:8px;margin-top:20px;width:100%">
        <div class="card" style="flex:1;padding:14px"><div class="k caption muted" style="text-transform:uppercase;letter-spacing:.8px">DISTANCE</div><div class="title">4,8 km</div></div>
        <div class="card" style="flex:1;padding:14px"><div class="k caption muted" style="text-transform:uppercase;letter-spacing:.8px">ALLURE</div><div class="title">5:04 /km</div></div>
      </div>
      <div class="row" style="gap:8px;margin-top:8px;width:100%">
        <div class="card" style="flex:1;padding:14px"><div class="k caption muted" style="text-transform:uppercase;letter-spacing:.8px">POULS</div><div class="title">148 bpm</div></div>
        <div class="card" style="flex:1;padding:14px"><div class="k caption muted" style="text-transform:uppercase;letter-spacing:.8px">CALORIES</div><div class="title">386 kcal</div></div>
      </div>
      <div style="flex:1"></div>
      <div class="row" style="gap:32px;align-items:center">
        <div style="width:56px;height:56px;border-radius:50%;background:${C.elevated};display:flex;align-items:center;justify-content:center">${icon("lock", 22, C.secondary)}</div>
        <div style="width:72px;height:72px;border-radius:50%;background:${C.accent};display:flex;align-items:center;justify-content:center">${icon("pause", 30, C.onAccent)}</div>
        <div style="width:56px;height:56px;border-radius:50%;background:${C.elevated};display:flex;align-items:center;justify-content:center">${icon("stop", 22, C.secondary)}</div>
      </div>
      <div class="caption muted" style="margin-top:28px">L'écran reste allumé pendant la séance</div>
    </div>`,
  }),
});

/* 09 — Itinéraire */
function mapSvg() {
  /* Stylised OpenFreeMap "dark" rendering at the exact 412 x 320 box the
     MapLibre view occupies in the app; both endpoints stay inside the crop. */
  const major = [
    [0, 76, 412, 60], [0, 138, 412, 152], [0, 208, 412, 188], [0, 262, 412, 280],
    [70, 0, 48, 320], [176, 0, 198, 320], [286, 0, 268, 320], [350, 0, 366, 320],
  ];
  const minor = [
    [0, 40, 412, 30], [0, 106, 412, 116], [0, 172, 412, 170], [0, 236, 412, 244], [0, 300, 412, 308],
    [122, 0, 108, 320], [232, 0, 244, 320], [320, 0, 312, 320],
  ];
  const route = "M72 272 C104 244 88 214 122 194 C158 172 196 186 222 160 C248 134 234 106 260 86 C278 72 292 66 306 58";
  return `<svg width="100%" height="320" viewBox="0 0 412 320" preserveAspectRatio="none">
    <rect width="412" height="320" fill="#0B0B0C"/>
    <g stroke="#212124" stroke-width="7" stroke-linecap="round">
      ${major.map(([x1, y1, x2, y2]) => `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}"/>`).join("")}
    </g>
    <g stroke="#17171A" stroke-width="2">
      ${minor.map(([x1, y1, x2, y2]) => `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}"/>`).join("")}
    </g>
    <path d="${route}" fill="none" stroke="#000000" stroke-opacity=".6" stroke-width="12" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="${route}" fill="none" stroke="${C.accent}" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"/>
    <circle cx="72" cy="272" r="10" fill="#FFFFFF" stroke="${C.accent}" stroke-width="3.5"/>
    <circle cx="306" cy="58" r="10" fill="${C.accent}" stroke="#FFFFFF" stroke-width="3"/>
  </svg>`;
}
screens.push({
  n: 9, title: "Itinéraire", hint: "MapLibre · style sombre OpenFreeMap",
  html: phone({
    title: "Itinéraire", nav: false,
    body: `<div class="scroll">
      <div style="border-radius:16px;overflow:hidden;height:320px">${mapSvg()}</div>
      <div class="caption muted" style="margin-top:6px">© OpenStreetMap · style sombre OpenFreeMap</div>
      <div class="row" style="gap:8px;margin-top:12px">
        <div class="tile"><div class="k">Distance</div><div class="v tnum">6,2<span class="caption muted" style="margin-left:3px">km</span></div></div>
        <div class="tile"><div class="k">Durée</div><div class="v tnum">38<span class="caption muted" style="margin-left:3px">min</span></div></div>
        <div class="tile"><div class="k">Allure</div><div class="v tnum" style="font-size:17px">6:08<span class="caption muted" style="margin-left:2px">/km</span></div></div>
      </div>
      <div class="card" style="margin-top:12px">
        <div class="caption" style="letter-spacing:1.2px;text-transform:uppercase;font-weight:600;color:${C.secondary}">Profil d'altitude</div>
        <div style="margin-top:8px">
          <svg width="316" height="112" viewBox="0 0 316 112">
            ${[0, 1, 2].map(i => {
              const y = 96 - (72 * i) / 2;
              return `<line x1="34" y1="${y}" x2="316" y2="${y}" stroke="${i === 0 ? C.axis : C.grid}"/>
                <text x="28" y="${y + 4}" text-anchor="end" font-size="12" font-family="Inter" fill="${C.secondary}">${[42, 52, 62][i]} m</text>`;
            }).join("")}
            ${(() => {
              const vals = [44, 48, 46, 52, 58, 55, 60, 57, 53, 49, 47, 45];
              const step = (316 - 34) / (vals.length - 1);
              const pts = vals.map((v, i) => [34 + step * i, 96 - ((v - 40) / 26) * 72]);
              const d = pts.map((p, i) => `${i ? "L" : "M"}${p[0].toFixed(1)},${p[1].toFixed(1)}`).join(" ");
              return `<path d="${d} L316,96 L34,96 Z" fill="${C.accent}" fill-opacity=".18"/>
                <path d="${d}" fill="none" stroke="${C.accent}" stroke-width="2"/>`;
            })()}
          </svg>
        </div>
      </div>
    </div>`,
  }),
});

/* 10 — Objectifs */
screens.push({
  n: 10, title: "Objectifs", hint: "coches calculées, jamais saisies",
  html: phone({
    title: "Objectifs", nav: false,
    body: `<div class="scroll">
      <div style="display:flex;flex-direction:column;align-items:center;margin-bottom:4px">
        ${ring(DATA.goals.percent / 100, 200, 12, { text: "68 %", size: 42 }, "de l'objectif hebdomadaire")}
      </div>
      <div class="body muted" style="text-align:center;margin:10px 0 16px">102 / 150 min</div>
      <div class="stack s">
        ${[
          ["Minutes d'activité", "102 min", "Objectif 150 min / semaine", true],
          ["Pas quotidiens", "10 240", "Objectif 10 000 pas / jour", true],
          ["Calories actives", "540 kcal", "Objectif 600 kcal / jour", false],
        ].map(([t, v, target, done]) => `<div class="card">
          <div class="row">
            <div style="width:28px;height:28px;border-radius:50%;background:${done ? C.accent : C.elevated};display:flex;align-items:center;justify-content:center">
              ${icon(done ? "check" : "target", 15, done ? C.onAccent : C.disabled, 2.4)}
            </div>
            <div style="flex:1;margin-left:12px">
              <div class="body">${t}</div><div class="caption muted">${target}</div>
            </div>
            <div style="text-align:right">
              <div class="title">${v}</div>
              <div class="caption" style="color:${done ? C.success : C.secondary}">${done ? "Atteint" : "En cours"}</div>
            </div>
          </div>
        </div>`).join("")}
      </div>
      <div class="btn secondary" style="margin-top:14px">Modifier les objectifs</div>
    </div>`,
  }),
});

/* 11 — Succès */
screens.push({
  n: 11, title: "Succès", hint: "badges hexagonaux non coupés",
  html: phone({
    title: "Succès", nav: false,
    body: `<div class="scroll">
      <div class="caption muted" style="letter-spacing:1.2px;text-transform:uppercase;font-weight:600;margin-bottom:12px">3 sur 7 débloqués</div>
      <div class="badgegrid">
        ${DATA.badges.map(b => hexBadge(b.name, b.unlocked, b.unlocked ? b.date.slice(0, 5) : b.progress)).join("")}
      </div>
      <div class="card" style="margin-top:16px">
        <div class="title" style="font-size:17px">10 km en course</div>
        <div class="body muted" style="margin-top:4px">Courir 10 km en une seule séance.</div>
        <div class="caption" style="margin-top:8px;color:${C.secondary}">Progression 8,2 / 10 km</div>
      </div>
    </div>`,
  }),
});

/* 12 — Notifications */
screens.push({
  n: 12, title: "Notifications", hint: "permission expliquée, pas au lancement",
  html: phone({
    title: "Notifications", nav: false,
    body: `<div class="scroll">
      <div class="card" style="background:${C.elevated};margin-bottom:12px">
        <div class="row" style="align-items:flex-start;gap:12px">
          ${icon("shield", 22, C.warning)}
          <div><div class="title" style="font-size:17px">Autoriser les notifications</div>
            <div class="body muted" style="font-size:14px;margin-top:4px">Sans cette autorisation, PulseFit ne peut pas vous envoyer de rappels ni d'alertes de pouls. Aucune donnée de santé n'est incluse dans le texte des notifications.</div></div>
        </div>
        <div class="btn primary" style="margin-top:14px;height:48px">Autoriser</div>
      </div>
      <div class="card" style="padding:0">
        ${[
          ["Rappels d'activité", "Une relance douce si vous n'avez pas bougé depuis 3 heures.", true],
          ["Objectifs atteints", "Une notification quand un objectif quotidien est validé.", true],
          ["Alertes de fréquence cardiaque", "Prévenir quand le pouls dépasse le seuil pendant une séance.", false],
          ["Rapports de sommeil", "Un résumé de la nuit chaque matin à 8 h.", true],
        ].map(([t, sub, on], i) => `${i ? '<div class="divider" style="margin:0 16px"></div>' : ""}
          <div class="listrow" style="background:transparent;align-items:center">
            <div style="flex:1;padding-right:10px"><div class="body" style="font-size:15px">${t}</div>
              <div class="caption muted" style="margin-top:2px">${sub}</div></div>
            <div class="switch-wrap" role="switch" aria-checked="${on}"><div class="switch ${on ? "on" : ""}"><i></i></div></div>
          </div>`).join("")}
      </div>
      <div class="card" style="margin-top:12px">
        <div class="body">Heures de silence : 22 h – 7 h</div>
        <div class="caption muted" style="margin-top:4px">Aucune notification n'est envoyée pendant cette plage.</div>
      </div>
      <div class="btn secondary" style="margin-top:12px">Tout marquer comme lu</div>
    </div>`,
  }),
});

/* ---------------------------------------------------------------- render */
if (typeof document !== "undefined") {
  const grid = document.getElementById("screens");
  if (grid) {
    grid.innerHTML = screens.map(s => `<div class="item">${item(s.n, s.title, s.hint)}${s.html}</div>`).join("");
  }
}
