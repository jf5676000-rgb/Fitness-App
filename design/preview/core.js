/* Shared tokens, icon set and device chrome for every preview page. */
const C = {
  background: "#000000", surface: "#111111", elevated: "#171717", outline: "#2A2A2A",
  text: "#FFFFFF", secondary: "#A8A8A8", disabled: "#6B6B6B",
  accent: "#FF5A1F", onAccent: "#0A0A0A", success: "#2ECC71", warning: "#FFB020", danger: "#FF3B30",
  sleepAwake: "#6B6B6B", sleepRem: "#FFB020", sleepLight: "#FF8A50", sleepDeep: "#FF5A1F",
  zoneRest: "#4A4A4A", zoneLight: "#8A4A31", zoneCardio: "#C2552A", zoneIntense: "#FF5A1F", zoneMax: "#FF8A50",
  grid: "#222222", axis: "#3A3A3A",
};

/* Demo dataset — identical numbers across screens (single source of truth). */
const DATA = {
  today: { steps: 11324, stepGoal: 10000, calories: 612, distanceKm: 8.2, activeMinutes: 48, heart: 128, resting: 54 },
  yesterday: { steps: 10100, calories: 566, distanceKm: 7.8, heart: 132 },
  sessions: [
    { id: "w1", type: "Course", icon: "run", date: "Aujourd'hui", time: "07:32", distance: "6,2 km", duration: "38 min", pace: "6:08 /km", calories: "462 kcal", heart: "148 bpm", elev: "+42 m" },
    { id: "w2", type: "Vélo", icon: "bike", date: "Hier", time: "18:05", distance: "24,0 km", duration: "1 h 04", pace: "22,5 /km", calories: "640 kcal", heart: "132 bpm", elev: "+180 m" },
    { id: "w3", type: "Randonnée", icon: "hike", date: "03/12", time: "09:40", distance: "8,4 km", duration: "2 h 12", pace: "15:43 /km", calories: "720 kcal", heart: "118 bpm", elev: "+310 m" },
  ],
  week: [
    { d: "Lun", keto: 420 }, { d: "Mar", keto: 560 }, { d: "Mer", keto: 310 },
    { d: "Jeu", keto: 640 }, { d: "Ven", keto: 480 }, { d: "Sam", keto: 720 }, { d: "Dim", keto: 612 },
  ],
  zones: [
    { name: "Repos", range: "0–95", minutes: 6 }, { name: "Léger", range: "95–114", minutes: 14 },
    { name: "Cardio", range: "114–142", minutes: 21 }, { name: "Intense", range: "142–171", minutes: 7 },
    { name: "Max", range: "171–228", minutes: 0 },
  ],
  currentZone: 2,
  sleep: { total: "7 h 48", bedtime: "22:41", wake: "06:54", quality: 82, deep: "1 h 52", rem: "1 h 28", awake: "18 min", awakenings: 2 },
  goals: { percent: 68, done: 102, target: 150, steps: 10240, stepsTarget: 10000, kcal: 540, kcalTarget: 600 },
  badges: [
    { name: "Première séance", unlocked: true, date: "12/11/2026", progress: null },
    { name: "10 000 pas", unlocked: true, date: "18/11/2026", progress: null },
    { name: "5 km en course", unlocked: true, date: "27/11/2026", progress: null },
    { name: "10 km en course", unlocked: false, progress: "8,2 / 10 km" },
    { name: "Cycliste", unlocked: false, progress: "41 / 50 km" },
    { name: "Explorateur", unlocked: false, progress: "3 / 5" },
    { name: "Régulier", unlocked: false, progress: "4 / 7 j" },
  ],
};

/* ---------------------------------------------------------------- icon set */
const ICONS = {
  home: '<path d="M3.5 11 12 3.5 20.5 11M5.5 9.5V20h13V9.5"/>',
  stats: '<path d="M4 20v-7M9.33 20V8M14.66 20v-9M20 20V4"/>',
  sessions: '<path d="M8.5 6H20M8.5 12H20M8.5 18H20M4 6h.01M4 12h.01M4 18h.01"/>',
  settings: '<circle cx="12" cy="12" r="2.6"/><path d="M19.4 13.5l1.4.8-1.5 3.6-1.6-.6c-.5.4-1.1.8-1.7 1l-.2 1.7h-4l-.2-1.7c-.6-.2-1.2-.6-1.7-1l-1.6.6-1.5-3.6 1.4-.8a7 7 0 010-1.5l-1.5-.9 1.7-3.5 1.6.6c.5-.3 1.1-.6 1.7-.7l.2-1.6h4l.2 1.6c.6.2 1.2.5 1.7.9l1.6-.6 1.5 3.6-1.4.8c0 .4-.1.9-.2 1.5z"/>',
  chevronRight: '<path d="M9.5 5.5 16 12l-6.5 6.5"/>',
  chevronLeft: '<path d="M14.5 5.5 8 12l6.5 6.5"/>',
  arrowLeft: '<path d="M20 12H4M10 6l-6 6 6 6"/>',
  run: '<circle cx="13.5" cy="6" r="1.5"/><path d="M12.8 10.2 10.6 12.8l2.6 2.4L12 20.5M12.8 10.2l3.6 2 3.1-1.4M12.8 10.2 9.2 8.6 5.5 10.4"/>',
  hike: '<circle cx="9" cy="5" r="1.5"/><path d="M8.6 9 6.8 12l1.6 2.4L7.6 19M8.6 9l2.9 1.6V14M16.5 8l-1.1 12.5M3.5 20.5h17"/>',
  walk: '<circle cx="12" cy="5" r="1.5"/><path d="M12 7.5V14M12 9.5 8.5 12.5M12 9.5l3.5 3M12 14l-2.8 6.5M12 14l2.8 6.5"/>',
  bike: '<circle cx="5" cy="17.4" r="3.4"/><circle cx="19" cy="17.4" r="3.4"/><path d="M5 17.4 9.5 9.5h5l4.5 7.9M9.5 9.5 12 17.4l2.5-7.9M8 7.5h2.8M14.4 7H17"/>',
  heart: '<path d="M12 20S3.5 14.8 3.5 9.2A4.6 4.6 0 018.4 4.3c1.6 0 3 .8 3.6 2.1a4.2 4.2 0 013.6-2.1 4.6 4.6 0 014.9 4.9C20.5 14.8 12 20 12 20z"/>',
  heartRate: '<path d="M12 19.2S4.4 14.2 4.4 9.2A4.2 4.2 0 018.7 4.8c1.5 0 2.7.8 3.3 2 .6-1.2 1.8-2 3.3-2a4.2 4.2 0 014.3 4.4c0 5-7.6 10-7.6 10z"/><path d="M6.2 12.2h3L10.6 9.4 13 15l1.4-2.8h3.4"/>',
  flame: '<path d="M12 3.5c0 3.5 4.5 5 4.5 9.5 0 3.6-2 7-4.5 7s-4.5-3.4-4.5-7c0-2.5 1.5-3.5 2-5.5 1.1 1.1 1.5 2.1 1.5 3.1 0-2.6 1-5.1 1-7.1z"/>',
  steps: '<path d="M8.2 4.5c1.8 0 2.8 1.7 2.6 3.9-.2 1.8-1.2 3-1.4 5-.2 1.6.4 2.6-.8 3-1.4.4-2.6-1.6-2.8-4.4-.2-3.6.6-7.5 2.4-7.5z"/><path d="M7.4 18.6h2.4v2H7.4z"/><path d="M16.2 9.5c1.8 0 2.8 1.7 2.6 3.9-.2 1.8-1.2 3-1.4 5-.2 1.6.4 2.6-.8 3-1.4.4-2.6-1.6-2.8-4.4-.2-3.6.6-7.5 2.4-7.5z"/>',
  distance: '<path d="M12 21s6.5-6.6 6.5-11.4A6.5 6.5 0 005.5 9.6C5.5 14.4 12 21 12 21z"/><circle cx="12" cy="11.6" r="2"/>',
  clock: '<circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V12.4l3.5 2"/>',
  moon: '<path d="M20 14.6a8.4 8.4 0 01-11.8-9.9A8.6 8.6 0 1018.9 20c.8-.6 1.4-1.3 2-2.1-.3.1-.6.3-.9.7z"/>',
  target: '<circle cx="12" cy="12" r="8.5"/><circle cx="12" cy="12" r="3.6"/>',
  trophy: '<path d="M8 3.5h8V9H8zM8 12c0 3 1.8 5 4 5s4-2 4-5M12 17v3M8.5 20.5h7M8 5.5C6 5.5 5 6.6 5 8.2S6.2 11 8 11M16 5.5c2 0 3 1.1 3 2.7s-1.2 2.8-3 2.8"/>',
  lock: '<rect x="5.5" y="10.5" width="13" height="10" rx="2"/><path d="M8.5 10.5V7.5a3.5 3.5 0 017 0v3"/>',
  check: '<path d="M4.5 12.5 9.5 17.5 19.5 6.5"/>',
  checkCircle: '<circle cx="12" cy="12" r="8.5"/><path d="M8 12.2l3 3 5.2-6"/>',
  search: '<circle cx="10.8" cy="10.7" r="7.1"/><path d="M16.2 16.2 20.5 20.5"/>',
  bell: '<path d="M6.5 10.5A5.5 5.5 0 0112 5a5.5 5.5 0 015.5 5.5v4l2 3H4.5l2-3zM10 20.2h4"/>',
  shield: '<path d="M12 3.5 19.5 6.2V12c0 4-3.1 7.3-7.5 8.5C7.6 19.3 4.5 16 4.5 12V6.2z"/><path d="M9 12.2l2.3 2.3 4-4.7"/>',
  ruler: '<path d="M3.5 14.6 14.6 3.5l5.9 5.9L9.4 20.5zM7.5 10.6l2.4 2.4M11 7.1l1.9 1.9M14.5 3.6l2.9 2.9"/>',
  palette: '<path d="M12 3.5a8.2 8.2 0 000 16.4c1 0 1.6-.8 1.6-1.6 0-.5-.2-.9-.5-1.3-.4-.5-.5-1-.5-1.6 0-.9.7-1.6 1.6-1.6h1.6c2.2 0 4.3-1.2 4.3-4a7.9 7.9 0 00-8.1-6.3z"/><circle cx="7.6" cy="12.8" r="1.2" fill="currentColor" stroke="none"/><circle cx="10.4" cy="8" r="1.2" fill="currentColor" stroke="none"/><circle cx="16.2" cy="9" r="1.2" fill="currentColor" stroke="none"/>',
  globe: '<circle cx="12" cy="12" r="8.5"/><path d="M3.5 12h17M12 3.5c2 1.9 3.1 5.1 3.1 8.5S14 18.6 12 20.5c-2-1.9-3.1-5.1-3.1-8.5S10 5.4 12 3.5z"/>',
  watch: '<path d="M9 4h6l.6 3.5H8.4zM9 20h6l.6-3.5H8.4z"/><circle cx="12" cy="12" r="4.5"/><path d="M12 10v2.3l1.6 1.1"/>',
  download: '<path d="M12 3.5V15M7.2 10.4 12 15.2l4.8-4.8M4 20.5h16"/>',
  info: '<circle cx="12" cy="12" r="8.5"/><path d="M12 11v5.5M12 7.6h.01"/>',
  logout: '<path d="M14 4.5H5v15h9M10 12h10.5M16.5 8l4 4-4 4"/>',
  play: '<path d="M8 5l11 7-11 7z" fill="currentColor" stroke="none"/>',
  pause: '<rect x="7.5" y="5" width="3" height="14" rx="1" fill="currentColor" stroke="none"/><rect x="13.5" y="5" width="3" height="14" rx="1" fill="currentColor" stroke="none"/>',
  stop: '<rect x="6" y="6" width="12" height="12" rx="3" fill="currentColor" stroke="none"/>',
  gps: '<circle cx="12" cy="12" r="9.5"/><path d="M12 7v5l3.5 2"/><circle cx="12" cy="12" r="2.2" fill="currentColor" stroke="none"/>',
  route: '<circle cx="6" cy="7" r="2.5"/><circle cx="18" cy="17" r="2.5"/><path d="M6 9.5V13a4 4 0 004 4h8v-2.5"/>',
  mountain: '<path d="M2.5 19 9 7.5l4.5 7.5 3-4.5L21.5 19z"/>',
  alert: '<path d="M12 4l9 15.5H3zM12 9.5V14M12 16.6h.01"/>',
  offline: '<path d="M3.5 3.5 20.5 20.5M6.5 10.5a8 8 0 015.5-2.1 8 8 0 015.5 2.1M9.2 13.6a4.2 4.2 0 012.8-1.2c1 0 1.9.4 2.8 1.2M12 17.6h.01"/>',
  activity: '<path d="M3 12h4l2.5-6 4 12L16 12h5"/>',
  eyes: '<path d="M2.5 12C4.6 8 8 6 12 6s7.4 2 9.5 6c-2.1 4-5.5 6-9.5 6s-7.4-2-9.5-6z"/><circle cx="12" cy="12" r="2.8"/>',
};

function icon(name, size = 24, color = "currentColor", stroke = 2) {
  return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="${color}"
    stroke-width="${stroke}" stroke-linecap="round" stroke-linejoin="round">${ICONS[name] || ""}</svg>`;
}

/* ---------------------------------------------------------------- chrome */
function statusBar() {
  return `<div class="statusbar">
    <span>9:41</span>
    <span class="icons">
      <span class="bars"><i style="height:3px"></i><i style="height:5px"></i><i style="height:7px"></i><i style="height:9px"></i></span>
      <svg width="14" height="11" viewBox="0 0 14 11" fill="none" stroke="${C.secondary}" stroke-width="1.3" stroke-linecap="round">
        <path d="M1 4.2C2.6 2.6 4.7 1.8 7 1.8s4.4.8 6 2.4M3 6.6C4.1 5.5 5.5 4.9 7 4.9s2.9.6 4 1.7M7 9.6h.01"/>
      </svg>
      <span class="battery"></span>
    </span>
  </div>`;
}

function navBar(active) {
  const tabs = [
    ["home", "Accueil", "activity"],
    ["stats", "Résumé", "summary"],
    ["sessions", "Séances", "sessions"],
    ["settings", "Réglages", "settings"],
  ];
  return `<div class="navbar">${
    tabs.map(([ic, label, key]) => {
      const on = key === active;
      return `<div class="tab ${on ? "active" : ""}">${icon(ic, 24, on ? C.accent : C.secondary, on ? 2.1 : 2)}<span>${label}</span></div>`;
    }).join("")
  }</div><div class="gesturebar"><i></i></div>`;
}

function topBar(title) {
  return `<div class="topbar"><div class="back">${icon("arrowLeft", 24, C.text)}</div><h1>${title}</h1></div>`;
}

function phone({ title, active, body, status = true, nav = true, extraClass = "" }) {
  return `<div class="phone ${extraClass}">
    ${status ? statusBar() : ""}
    <div class="content">
      ${title ? topBar(title) : ""}
      ${body}
    </div>
    ${nav ? navBar(active) : ""}
  </div>`;
}

function item(n, title, hint) {
  return `<figure>
    <div class="label"><span class="n">${String(n).padStart(2, "0")}</span><span class="t">${title}</span><span class="d">${hint}</span></div>
  </figure>`;
}


function sparkline(values, w, h, color) {
  const max = Math.max(...values), min = Math.min(...values);
  const range = max - min || 1;
  const step = w / (values.length - 1);
  const pts = values.map((v, i) => [i * step, 3 + (1 - (v - min) / range) * (h - 6)]);
  const d = pts.map((p, i) => `${i ? "L" : "M"}${p[0].toFixed(1)},${p[1].toFixed(1)}`).join(" ");
  const fill = `${d} L${w},${h} L0,${h} Z`;
  return `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" style="overflow:visible">
    <defs><linearGradient id="sp${color.replace("#", "")}" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0%" stop-color="${color}" stop-opacity=".28"/><stop offset="100%" stop-color="${color}" stop-opacity="0"/>
    </linearGradient></defs>
    <path d="${fill}" fill="url(#sp${color.replace("#", "")})"/>
    <path d="${d}" fill="none" stroke="${color}" stroke-width="1.7" stroke-linecap="round"/>
  </svg>`;
}

