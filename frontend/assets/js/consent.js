(function () {
  const STORAGE_KEY = "tw_consent_v1";
  const LANG_KEY = "tw_lang";
  const VERSION = 1;
  const DEFAULT_PREF = {
    analytics: false,
    ads: false,
    adPersonalization: false,
    adUserData: false,
    ts: 0,
    source: "local",
    version: VERSION,
  };
  const DEFAULT_ADSENSE_CLIENT = "ca-pub-4662394513426267";

  const CMP_VENDOR_ID_GOOGLE = 755;
  const PAGE_TYPES = Object.freeze({
    CONTENT_PAGE: "CONTENT_PAGE",
    TOOL_DOC_PAGE: "TOOL_DOC_PAGE",
    TOOL_RUN_PAGE: "TOOL_RUN_PAGE",
    SYSTEM_PAGE: "SYSTEM_PAGE",
    AUTH_PAGE: "AUTH_PAGE",
  });
  const ADS_DISABLED_PAGE_TYPES = new Set([
    PAGE_TYPES.TOOL_RUN_PAGE,
    PAGE_TYPES.SYSTEM_PAGE,
    PAGE_TYPES.AUTH_PAGE,
  ]);
  const currentLang = detectLang();

  const I18N = {
    zh: {
      bannerText:
        "我们使用 Cookie 提供核心功能；在你同意后，才会启用分析与广告类 Cookie。详见",
      cookiePolicyLabel: "Cookie 政策",
      reject: "拒绝非必要",
      manage: "管理设置",
      acceptAll: "全部同意",
      modalTitle: "Cookie 偏好设置",
      modalDesc: "请选择你允许的可选类别，你可以随时修改。",
      analytics: "分析统计",
      ads: "广告投放",
      adUserData: "广告用户数据",
      adPersonalization: "广告个性化",
      note: "必要/安全类 Cookie 始终启用。",
      save: "保存选择",
      cookiesPath: "/cookies-zh.html",
    },
    en: {
      bannerText:
        "We use cookies for core features and, with consent, for analytics and advertising. See",
      cookiePolicyLabel: "Cookie Policy",
      reject: "Reject Non-essential",
      manage: "Manage",
      acceptAll: "Accept All",
      modalTitle: "Cookie Preferences",
      modalDesc: "Choose which optional categories you allow. You can change this anytime.",
      analytics: "Analytics",
      ads: "Advertising",
      adUserData: "Ad user data",
      adPersonalization: "Ad personalization",
      note: "Strictly necessary/security cookies are always enabled.",
      save: "Save Choices",
      cookiesPath: "/cookies.html",
    },
  };

  function t(key) {
    return (I18N[currentLang] && I18N[currentLang][key]) || I18N.en[key] || key;
  }

  function detectLang() {
    const saved = (localStorage.getItem(LANG_KEY) || "").toLowerCase();
    if (saved === "zh" || saved === "en") {
      return saved;
    }
    const htmlLang = (document.documentElement.lang || "").toLowerCase();
    if (htmlLang.startsWith("zh")) {
      return "zh";
    }
    const navLang = (navigator.language || "").toLowerCase();
    return navLang.startsWith("zh") ? "zh" : "en";
  }

  function ensureGtag() {
    window.dataLayer = window.dataLayer || [];
    window.gtag = window.gtag || function gtag() {
      window.dataLayer.push(arguments);
    };
  }

  function consentModePayload(pref) {
    return {
      analytics_storage: pref.analytics ? "granted" : "denied",
      ad_storage: pref.ads ? "granted" : "denied",
      ad_user_data: pref.adUserData ? "granted" : "denied",
      ad_personalization: pref.adPersonalization ? "granted" : "denied",
      functionality_storage: "granted",
      security_storage: "granted",
    };
  }

  function setConsentDefault() {
    ensureGtag();
    window.gtag("consent", "default", {
      analytics_storage: "denied",
      ad_storage: "denied",
      ad_user_data: "denied",
      ad_personalization: "denied",
      functionality_storage: "granted",
      security_storage: "granted",
      wait_for_update: 500,
    });
  }

  function updateConsent(pref) {
    ensureGtag();
    window.gtag("consent", "update", consentModePayload(pref));
  }

  function parseStored() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) {
        return null;
      }
      const parsed = JSON.parse(raw);
      if (!parsed || typeof parsed !== "object") {
        return null;
      }
      return { ...DEFAULT_PREF, ...parsed };
    } catch (_) {
      return null;
    }
  }

  function savePref(pref) {
    const next = {
      ...DEFAULT_PREF,
      ...pref,
      ts: Date.now(),
      version: VERSION,
    };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
    updateConsent(next);
    loadOptionalScripts(next);
    return next;
  }

  function loadScriptOnce(src, attrs) {
    if (document.querySelector(`script[src="${src}"]`)) {
      return;
    }
    const script = document.createElement("script");
    script.src = src;
    script.async = true;
    if (attrs) {
      Object.keys(attrs).forEach((k) => {
        script.setAttribute(k, attrs[k]);
      });
    }
    document.head.appendChild(script);
  }

  function normalizePageType(raw) {
    const normalized = (raw || "").trim().toUpperCase();
    if (PAGE_TYPES[normalized]) {
      return PAGE_TYPES[normalized];
    }
    return PAGE_TYPES.SYSTEM_PAGE;
  }

  function resolvePageType() {
    const htmlType = document.documentElement.getAttribute("data-page-type");
    const bodyType = document.body && document.body.getAttribute("data-page-type");
    return normalizePageType(bodyType || htmlType);
  }

  function isAdEligiblePage() {
    const pageType = resolvePageType();
    if (ADS_DISABLED_PAGE_TYPES.has(pageType)) {
      return false;
    }
    if (pageType !== PAGE_TYPES.CONTENT_PAGE && pageType !== PAGE_TYPES.TOOL_DOC_PAGE) {
      return false;
    }

    const htmlFlag = (document.documentElement.getAttribute("data-ad-eligible") || "").trim().toLowerCase();
    const bodyFlag = ((document.body && document.body.getAttribute("data-ad-eligible")) || "")
      .trim()
      .toLowerCase();
    const flag = bodyFlag || htmlFlag;
    if (flag === "false" || flag === "0" || flag === "no") {
      return false;
    }
    if (flag === "true" || flag === "1" || flag === "yes") {
      return true;
    }
    return true;
  }

  function loadOptionalScripts(pref) {
    // Optional hook: define measurement ID on window before consent.js
    if (pref.analytics && window.TW_GA_MEASUREMENT_ID) {
      loadScriptOnce(`https://www.googletagmanager.com/gtag/js?id=${window.TW_GA_MEASUREMENT_ID}`);
      ensureGtag();
      window.gtag("js", new Date());
      window.gtag("config", window.TW_GA_MEASUREMENT_ID, { anonymize_ip: true });
    }

    const adsenseClient = window.TW_ADSENSE_CLIENT || DEFAULT_ADSENSE_CLIENT;
    if (pref.ads && adsenseClient && isAdEligiblePage()) {
      const adsenseSrc =
        `https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=${encodeURIComponent(adsenseClient)}`;
      loadScriptOnce(adsenseSrc, {
        crossorigin: "anonymous",
      });
    }
  }

  function createBanner() {
    const banner = document.createElement("div");
    banner.className = "consent-banner";
    banner.innerHTML = `
      <div class="consent-banner__text">
        ${t("bannerText")}
        <a href="${t("cookiesPath")}">${t("cookiePolicyLabel")}</a>.
      </div>
      <div class="consent-banner__actions">
        <button type="button" class="consent-btn" data-consent-action="reject">${t("reject")}</button>
        <button type="button" class="consent-btn consent-btn--secondary" data-consent-action="manage">${t("manage")}</button>
        <button type="button" class="consent-btn consent-btn--primary" data-consent-action="accept">${t("acceptAll")}</button>
      </div>
    `;
    document.body.appendChild(banner);
    return banner;
  }

  function createModal() {
    const modal = document.createElement("div");
    modal.className = "consent-modal";
    modal.hidden = true;
    modal.innerHTML = `
      <div class="consent-modal__backdrop" data-consent-close></div>
      <div class="consent-modal__panel" role="dialog" aria-modal="true" aria-label="Cookie settings">
        <h3>${t("modalTitle")}</h3>
        <p>${t("modalDesc")}</p>
        <label class="consent-toggle">
          <input type="checkbox" data-pref="analytics" />
          <span>${t("analytics")}</span>
        </label>
        <label class="consent-toggle">
          <input type="checkbox" data-pref="ads" />
          <span>${t("ads")}</span>
        </label>
        <label class="consent-toggle">
          <input type="checkbox" data-pref="adUserData" />
          <span>${t("adUserData")}</span>
        </label>
        <label class="consent-toggle">
          <input type="checkbox" data-pref="adPersonalization" />
          <span>${t("adPersonalization")}</span>
        </label>
        <p class="consent-note">${t("note")}</p>
        <div class="consent-modal__actions">
          <button type="button" class="consent-btn" data-consent-save>${t("save")}</button>
          <button type="button" class="consent-btn consent-btn--primary" data-consent-accept-all>${t("acceptAll")}</button>
        </div>
      </div>
    `;
    document.body.appendChild(modal);
    return modal;
  }

  function openModal(modal, pref) {
    modal.hidden = false;
    modal.querySelectorAll("input[data-pref]").forEach((input) => {
      const key = input.getAttribute("data-pref");
      input.checked = !!pref[key];
    });
  }

  function closeModal(modal) {
    modal.hidden = true;
  }

  function buildPrefFromModal(modal) {
    const next = { ...DEFAULT_PREF };
    modal.querySelectorAll("input[data-pref]").forEach((input) => {
      const key = input.getAttribute("data-pref");
      next[key] = !!input.checked;
    });
    return next;
  }

  function initLocalConsentUi(currentPref) {
    const banner = createBanner();
    const modal = createModal();

    function hideBanner() {
      banner.style.display = "none";
    }

    banner.addEventListener("click", (event) => {
      const action = event.target && event.target.getAttribute("data-consent-action");
      if (!action) {
        return;
      }
      if (action === "reject") {
        savePref({
          analytics: false,
          ads: false,
          adUserData: false,
          adPersonalization: false,
          source: "local",
        });
        hideBanner();
      } else if (action === "accept") {
        savePref({
          analytics: true,
          ads: true,
          adUserData: true,
          adPersonalization: true,
          source: "local",
        });
        hideBanner();
      } else if (action === "manage") {
        openModal(modal, parseStored() || currentPref || DEFAULT_PREF);
      }
    });

    modal.addEventListener("click", (event) => {
      if (event.target && event.target.hasAttribute("data-consent-close")) {
        closeModal(modal);
      }
      if (event.target && event.target.hasAttribute("data-consent-save")) {
        const pref = buildPrefFromModal(modal);
        savePref({ ...pref, source: "local" });
        closeModal(modal);
        hideBanner();
      }
      if (event.target && event.target.hasAttribute("data-consent-accept-all")) {
        savePref({
          analytics: true,
          ads: true,
          adUserData: true,
          adPersonalization: true,
          source: "local",
        });
        closeModal(modal);
        hideBanner();
      }
    });

    document.querySelectorAll("[data-open-cookie-settings]").forEach((btn) => {
      btn.addEventListener("click", () => {
        openModal(modal, parseStored() || DEFAULT_PREF);
      });
    });

    if (currentPref) {
      hideBanner();
    }

    window.ToolWorkshopConsent = window.ToolWorkshopConsent || {};
    window.ToolWorkshopConsent.open = function () {
      openModal(modal, parseStored() || DEFAULT_PREF);
    };
  }

  function initTcfBridge() {
    if (typeof window.__tcfapi !== "function") {
      return false;
    }

    window.__tcfapi("addEventListener", 2, function (tcData, success) {
      if (!success || !tcData) {
        return;
      }
      if (tcData.eventStatus !== "tcloaded" && tcData.eventStatus !== "useractioncomplete") {
        return;
      }

      const purposes = (tcData.purpose && tcData.purpose.consents) || {};
      const vendors = (tcData.vendor && tcData.vendor.consents) || {};
      const googleVendorAllowed = vendors[CMP_VENDOR_ID_GOOGLE] !== false;

      const mapped = {
        analytics: !!purposes[7],
        ads: !!purposes[1] && !!purposes[4] && googleVendorAllowed,
        adUserData: !!purposes[1] && !!purposes[7] && googleVendorAllowed,
        adPersonalization: !!purposes[3] && !!purposes[4] && googleVendorAllowed,
        source: "tcf",
      };

      savePref(mapped);
    });

    window.ToolWorkshopConsent = window.ToolWorkshopConsent || {};
    window.ToolWorkshopConsent.open = function () {
      try {
        window.__tcfapi("displayConsentUi", 2, function () {});
      } catch (_) {
        // ignore
      }
    };
    return true;
  }

  setConsentDefault();
  const stored = parseStored();
  if (stored) {
    updateConsent(stored);
    loadOptionalScripts(stored);
  }

  const hasTcf = initTcfBridge();
  if (!hasTcf) {
    initLocalConsentUi(stored);
  } else {
    document.querySelectorAll("[data-open-cookie-settings]").forEach((btn) => {
      btn.addEventListener("click", () => {
        if (window.ToolWorkshopConsent && typeof window.ToolWorkshopConsent.open === "function") {
          window.ToolWorkshopConsent.open();
        }
      });
    });
  }
})();
