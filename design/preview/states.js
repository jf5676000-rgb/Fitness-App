/* Secondary states: loading / empty / error / permission denied / offline — same tokens. */
const S = {
  loading(t) {
    return `<div class="scroll">
      <div class="skeleton" style="width:96px;height:12px;margin-bottom:16px"></div>
      <div class="skeleton" style="width:100%;height:132px;border-radius:16px;margin-bottom:12px"></div>
      <div class="row" style="gap:8px"><div class="skeleton" style="flex:1;height:76px;border-radius:12px"></div>
        <div class="skeleton" style="flex:1;height:76px;border-radius:12px"></div></div>
      <div class="skeleton" style="width:56%;height:12px;margin:20px 0 12px"></div>
      ${[1, 2, 3].map(() => `<div class="skeleton" style="width:100%;height:64px;border-radius:16px;margin-bottom:8px"></div>`).join("")}
      <div class="caption muted" style="margin-top:8px">Chargement de ${t}…</div>
    </div>`;
  },
  empty(title, body, action) {
    return `<div class="scroll" style="display:flex;flex-direction:column;justify-content:center;align-items:center;text-align:center;padding:0 40px">
      <svg width="120" height="120" viewBox="0 0 120 120" fill="none">
        <circle cx="60" cy="60" r="44" stroke="#2A2A2A" stroke-width="2" stroke-dasharray="3 7"/>
        <path d="M38 74V56l12-11 12 11v18" stroke="#3A3A3A" stroke-width="2" stroke-linecap="round"/>
        <path d="M54 74V62h8v12" stroke="#FF5A1F" stroke-width="2" stroke-linecap="round"/>
        <circle cx="88" cy="40" r="5" fill="#FF5A1F"/>
      </svg>
      <div class="title" style="margin-top:20px">${title}</div>
      <div class="body muted" style="margin-top:8px;font-size:14px">${body}</div>
      ${action ? `<div class="btn primary" style="margin-top:24px;width:100%">${action}</div>` : ""}
    </div>`;
  },
  error(message) {
    return `<div class="scroll" style="display:flex;flex-direction:column;justify-content:center;padding:0 32px">
      <div class="card" style="background:#1A0F0C;border-color:#3A1E16;text-align:center;padding:24px">
        <div style="display:flex;justify-content:center">${icon("alert", 28, "#FF3B30")}</div>
        <div class="title" style="margin-top:12px">Impossible de charger vos données</div>
        <div class="body muted" style="margin-top:8px;font-size:14px">${message}</div>
        <div class="btn primary" style="margin-top:20px">Réessayer</div>
        <div class="caption" style="margin-top:12px;color:#A8A8A8">Vos données locales restent disponibles.</div>
      </div>
    </div>`;
  },
  permission() {
    return `<div class="scroll" style="display:flex;flex-direction:column;justify-content:center;padding:0 32px;text-align:center">
      <div style="display:flex;justify-content:center">${icon("shield", 40, "#FFB020")}</div>
      <div class="title" style="margin-top:16px">Accès à la localisation requis</div>
      <div class="body muted" style="margin-top:8px;font-size:14px">PulseFit utilise votre position uniquement pendant une séance, pour tracer l'itinéraire. Aucune position n'est enregistrée en dehors.</div>
      <div class="btn primary" style="margin-top:24px">Ouvrir les réglages</div>
      <div class="caption" style="margin-top:12px;color:#A8A8A8">Paramètres → Applications → PulseFit → Autorisations</div>
    </div>`;
  },
  offline(title) {
    return `<div class="scroll">
      <div class="row" style="gap:8px;background:#171717;border:1px solid #2A2A2A;border-radius:12px;padding:10px 12px;margin-bottom:12px">
        ${icon("offline", 16, "#A8A8A8")}<span class="caption" style="color:#A8A8A8">Hors-ligne · synchronisation en attente</span>
      </div>
      ${title}
    </div>`;
  },
};
