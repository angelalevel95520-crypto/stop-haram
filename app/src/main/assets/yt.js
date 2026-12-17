// Stop Haram - pubs YouTube. Tourne dans la page YouTube (monde "MAIN").
(function () {
  if (window.__shYT) return; window.__shYT = 1;
  const off = () => document.documentElement.getAttribute('data-sh-ads') === 'off';
  const AD_KEYS = ['adPlacements','playerAds','adSlots','adBreakHeartbeatParams','adBreakParams'];
  function clean(o, d) {
    if (!o || typeof o !== 'object' || d > 6) return o;
    for (const k of AD_KEYS) if (k in o) { try { delete o[k]; } catch (e) {} }
    if (o.playerResponse) clean(o.playerResponse, d + 1);
    if (o.response) clean(o.response, d + 1);
    if (Array.isArray(o)) o.forEach(x => clean(x, d + 1));
    // pubs dans les listes (accueil, recherche, suggestions)
    if (o.contents && Array.isArray(o.contents)) o.contents = o.contents.filter(x => !(x && (x.adSlotRenderer || (x.richItemRenderer && x.richItemRenderer.content && x.richItemRenderer.content.adSlotRenderer))));
    if (o.items && Array.isArray(o.items)) o.items = o.items.filter(x => !(x && x.adSlotRenderer));
    return o;
  }
  window.__shClean = clean;
  // 1) données de la page au chargement
  try {
    let v;
    Object.defineProperty(window, 'ytInitialPlayerResponse', {
      configurable: true,
      get() { return v; },
      set(x) { v = off() ? x : clean(x, 0); }
    });
  } catch (e) {}
  // 2) réponses JSON de YouTube
  const jp = JSON.parse;
  JSON.parse = function () {
    const r = jp.apply(this, arguments);
    try { if (!off() && r && typeof r === 'object') clean(r, 0); } catch (e) {}
    return r;
  };
  const rj = Response.prototype.json;
  Response.prototype.json = function () {
    return rj.apply(this, arguments).then(r => { try { if (!off()) clean(r, 0); } catch (e) {} return r; });
  };
  // 3) filet de sécurité : si une pub passe, on la saute tout de suite
  function tick() {
    if (off()) return;
    const p = document.querySelector('.html5-video-player');
    const v = document.querySelector('video.html5-main-video, .html5-video-player video');
    const isAd = p && (p.classList.contains('ad-showing') || p.classList.contains('ad-interrupting'));
    if (isAd && v) {
      try { v.muted = true; if (isFinite(v.duration) && v.duration > 0) v.currentTime = v.duration; v.playbackRate = 16; } catch (e) {}
      const b = document.querySelector('.ytp-skip-ad-button, .ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-ad-skip-button-container button');
      if (b) b.click();
      const c = document.querySelector('.ytp-ad-overlay-close-button');
      if (c) c.click();
    } else if (v && v.muted && p && p.__shMuted) { v.muted = false; p.__shMuted = false; }
    if (isAd && p) p.__shMuted = true;
  }
  setInterval(tick, 150);
  new MutationObserver(tick).observe(document.documentElement, { childList: true, subtree: true, attributes: true, attributeFilter: ['class'] });
  // 4) cacher les emplacements de pub
  const css = document.createElement('style');
  css.textContent = `
  html:not([data-sh-ads="off"]) ytd-ad-slot-renderer, html:not([data-sh-ads="off"]) ytd-in-feed-ad-layout-renderer,
  html:not([data-sh-ads="off"]) ytd-banner-promo-renderer, html:not([data-sh-ads="off"]) ytd-statement-banner-renderer,
  html:not([data-sh-ads="off"]) ytd-display-ad-renderer, html:not([data-sh-ads="off"]) ytd-promoted-sparkles-web-renderer,
  html:not([data-sh-ads="off"]) ytd-promoted-video-renderer, html:not([data-sh-ads="off"]) ytd-companion-slot-renderer,
  html:not([data-sh-ads="off"]) ytd-player-legacy-desktop-watch-ads-renderer, html:not([data-sh-ads="off"]) #masthead-ad,
  html:not([data-sh-ads="off"]) #player-ads, html:not([data-sh-ads="off"]) .ytp-ad-module, html:not([data-sh-ads="off"]) .ytp-ad-overlay-container,
  html:not([data-sh-ads="off"]) .video-ads, html:not([data-sh-ads="off"]) ytd-merch-shelf-renderer,
  html:not([data-sh-ads="off"]) tp-yt-paper-dialog:has(ytd-enforcement-message-view-model) { display: none !important; }`;
  (document.head || document.documentElement).appendChild(css);
})();
