const API_BASE = "/api";
const LANG_KEY = "tw_lang";

const I18N = {
  zh: {
    brandSub: "\u4fbf\u643a\u5de5\u574a",
    langLabel: "\u8bed\u8a00",
    langOptionZh: "\u4e2d\u6587",
    langOptionEn: "\u82f1\u6587",
    navDoc: "\u6587\u6863\u8f6c\u6362",
    navVideo: "\u89c6\u9891\u8f6c\u6362",
    navAudio: "\u97f3\u9891\u63d0\u53d6",
    heroTitle: "\u5728\u7ebf\u8f6c\u6362\u4e2d\u5fc3",
    heroDesc: "\u5de6\u4fa7\u9009\u62e9\u5de5\u5177\u3002\u6587\u6863\u3001\u89c6\u9891\u3001\u97f3\u9891\u6d41\u7a0b\u5df2\u5206\u79bb\u3002",
    guideTitle: "\u4f7f\u7528\u6307\u5357",
    guideDesc: "\u8bf7\u5148\u9605\u8bfb\u6b65\u9aa4\u8bf4\u660e\uff0c\u518d\u5f00\u59cb\u6587\u4ef6\u8f6c\u6362\u3002",
    guideStep1: "\u5728\u5de6\u4fa7\u9009\u62e9\u5de5\u5177\u5206\u7c7b\uff1a\u6587\u6863\u3001\u89c6\u9891\u6216\u97f3\u9891\u63d0\u53d6\u3002",
    guideStep2: "\u6839\u636e\u9700\u6c42\u8bbe\u7f6e\u8f6c\u6362\u65b9\u5411\u3001\u8f93\u51fa\u683c\u5f0f\u548c\u8d28\u91cf\u3002",
    guideStep3: "\u4e0a\u4f20\u6587\u4ef6\u540e\u521b\u5efa\u4efb\u52a1\uff0c\u7cfb\u7edf\u4f1a\u81ea\u52a8\u8f6e\u8be2\u8fdb\u5ea6\u3002",
    guideStep4: "\u4efb\u52a1\u5b8c\u6210\u540e\u5c3d\u5feb\u4e0b\u8f7d\uff0c\u4e34\u65f6\u6587\u4ef6\u4f1a\u5728\u65e0\u64cd\u4f5c TTL \u5230\u671f\u540e\u81ea\u52a8\u6e05\u7406\u3002",
    faqTitle: "\u5e38\u89c1\u95ee\u9898",
    faqQ1: "\u8fd9\u4e2a\u5de5\u5177\u6709\u4ec0\u4e48\u4f18\u52bf\uff1f\u7edf\u4e00\u5165\u53e3\u652f\u6301\u6587\u6863\u3001\u89c6\u9891\u548c\u97f3\u9891\u4efb\u52a1\uff0c\u6d41\u7a0b\u66f4\u9ad8\u6548\u3002",
    faqQ2: "PDF -> DOCX \u4e3a\u4ec0\u4e48\u6709\u65f6\u6548\u679c\u4e0d\u540c\uff1f\u4e0d\u540c PDF \u7ed3\u6784\u548c\u5b57\u4f53\u4f1a\u5f71\u54cd\u8f6c\u6362\u6392\u7248\u3002",
    faqQ3: "\u6587\u4ef6\u4f1a\u4fdd\u5b58\u591a\u4e45\uff1f\u9ed8\u8ba4 10 \u5206\u949f\u65e0\u64cd\u4f5c\u81ea\u52a8\u8fc7\u671f\u5e76\u5220\u9664\u3002",
    adComplianceNote: "\u5de5\u5177\u63d0\u793a\uff1a\u8bf7\u4f18\u5148\u4f7f\u7528\u6807\u51c6\u683c\u5f0f\u6587\u4ef6\uff0c\u53ef\u4ee5\u83b7\u5f97\u66f4\u7a33\u5b9a\u7684\u8f6c\u6362\u6548\u679c\u3002",
    docTitle: "\u6587\u6863\u8f6c\u6362",
    docSub: "\u652f\u6301\uff1aDOC/DOCX -> PDF\uff0cPDF -> DOCX\u3002",
    docTaskLabel: "\u8f6c\u6362\u65b9\u5411",
    docTaskOpt1: "DOC/DOCX -> PDF",
    docTaskOpt2: "PDF -> DOCX",
    docFileLabel: "\u4e0a\u4f20\u6587\u4ef6",
    docSubmit: "\u521b\u5efa\u6587\u6863\u8f6c\u6362\u4efb\u52a1",
    videoTitle: "\u89c6\u9891\u8f6c\u6362",
    videoSub:
      "\u53ef\u8f93\u5165\uff1amp4 / m4v / mkv / mov / avi / webm / flv\u3002\u53ef\u8f93\u51fa\uff1amp4 / m4v / mkv / mov / avi / webm\u3002",
    videoTargetLabel: "\u8f93\u51fa\u683c\u5f0f",
    videoQualityLabel: "\u8d28\u91cf\u6863\u4f4d",
    videoFileLabel: "\u4e0a\u4f20\u89c6\u9891",
    videoSubmit: "\u521b\u5efa\u89c6\u9891\u8f6c\u6362\u4efb\u52a1",
    audioTitle: "\u97f3\u9891\u63d0\u53d6",
    audioSub:
      "\u53ef\u8f93\u5165\uff1amp4 / m4v / mkv / mov / avi / webm / flv\u3002\u53ef\u8f93\u51fa\uff1amp3 / wav\u3002",
    audioTargetLabel: "\u97f3\u9891\u683c\u5f0f",
    audioQualityLabel: "\u8d28\u91cf\u6863\u4f4d",
    audioFileLabel: "\u4e0a\u4f20\u89c6\u9891",
    audioSubmit: "\u521b\u5efa\u97f3\u9891\u63d0\u53d6\u4efb\u52a1",
    statusTitle: "\u4efb\u52a1\u72b6\u6001",
    statusJobLabel: "Job ID:",
    statusStateLabel: "\u72b6\u6001:",
    statusMsgLabel: "\u8bf4\u660e:",
    statusExpLabel: "\u8fc7\u671f\u65f6\u95f4:",
    statusRemLabel: "\u5269\u4f59\u65f6\u95f4:",
    footerPrivacyLink: "\u9690\u79c1\u653f\u7b56",
    footerTermsLink: "\u670d\u52a1\u6761\u6b3e",
    footerCookiesLink: "Cookie \u653f\u7b56",
    cookieSettingsBtn: "Cookie \u8bbe\u7f6e",
    privacyHref: "/privacy-zh.html",
    termsHref: "/terms-zh.html",
    cookiesHref: "/cookies-zh.html",
    downloadText: "\u4e0b\u8f7d\u7ed3\u679c",
    expired: "\u5df2\u8fc7\u671f",
    statusReqFailed: "\u72b6\u6001\u8bf7\u6c42\u5931\u8d25",
    networkError: "\u7f51\u7edc\u5f02\u5e38",
    creating: "\u521b\u5efa\u4e2d...",
    uploading: "\u6b63\u5728\u4e0a\u4f20\u6587\u4ef6",
    createFailed: "\u521b\u5efa\u4efb\u52a1\u5931\u8d25",
    queuedMsg: "\u4efb\u52a1\u5df2\u521b\u5efa\uff0c\u7b49\u5f85\u5904\u7406",
    chooseDocFirst: "\u8bf7\u5148\u9009\u62e9\u6587\u6863\u6587\u4ef6",
    docExtNotAllowed: "\u5f53\u524d\u4efb\u52a1\u4e0d\u652f\u6301\u8be5\u6269\u5c55\u540d",
    chooseVideoFirst: "\u8bf7\u5148\u9009\u62e9\u89c6\u9891\u6587\u4ef6",
    videoExtNotAllowed: "\u4e0d\u652f\u6301\u7684\u89c6\u9891\u8f93\u5165\u683c\u5f0f",
    audioExtNotAllowed: "\u97f3\u9891\u63d0\u53d6\u4ec5\u652f\u6301\u89c6\u9891\u8f93\u5165",
  },
  en: {
    brandSub: "Portable Workshop",
    langLabel: "Language",
    langOptionZh: "Chinese",
    langOptionEn: "English",
    navDoc: "Document Conversion",
    navVideo: "Video Conversion",
    navAudio: "Audio Extraction",
    heroTitle: "Online Conversion Center",
    heroDesc: "Select tools on the left. Document, video, and audio workflows are separated.",
    guideTitle: "Usage Guide",
    guideDesc: "Read the steps first, then start the conversion.",
    guideStep1: "Choose a tool category from the left side menu.",
    guideStep2: "Select task direction/output format and quality level.",
    guideStep3: "Upload file, create job, and wait for status polling to complete.",
    guideStep4: "Download result in time. Temporary files are auto-deleted after inactivity TTL.",
    faqTitle: "FAQ",
    faqQ1: "What are the advantages? One unified workflow for documents, video, and audio tasks.",
    faqQ2: "Why does PDF -> DOCX vary? Different PDF structures can produce different layout quality.",
    faqQ3: "How long are files kept? Jobs expire after 10 minutes of inactivity by default.",
    adComplianceNote: "Tip: using standard source files usually gives more stable conversion quality.",
    docTitle: "Document Conversion",
    docSub: "Supported: DOC/DOCX -> PDF, PDF -> DOCX.",
    docTaskLabel: "Direction",
    docTaskOpt1: "DOC/DOCX -> PDF",
    docTaskOpt2: "PDF -> DOCX",
    docFileLabel: "Upload File",
    docSubmit: "Create Document Job",
    videoTitle: "Video Conversion",
    videoSub:
      "Input: mp4 / m4v / mkv / mov / avi / webm / flv. Output: mp4 / m4v / mkv / mov / avi / webm.",
    videoTargetLabel: "Output Format",
    videoQualityLabel: "Quality",
    videoFileLabel: "Upload Video",
    videoSubmit: "Create Video Job",
    audioTitle: "Audio Extraction",
    audioSub: "Input: mp4 / m4v / mkv / mov / avi / webm / flv. Output: mp3 / wav.",
    audioTargetLabel: "Audio Format",
    audioQualityLabel: "Quality",
    audioFileLabel: "Upload Video",
    audioSubmit: "Create Audio Job",
    statusTitle: "Task Status",
    statusJobLabel: "Job ID:",
    statusStateLabel: "Status:",
    statusMsgLabel: "Message:",
    statusExpLabel: "Expires At:",
    statusRemLabel: "Remaining:",
    footerPrivacyLink: "Privacy Policy",
    footerTermsLink: "Terms of Service",
    footerCookiesLink: "Cookie Policy",
    cookieSettingsBtn: "Cookie Settings",
    privacyHref: "/privacy.html",
    termsHref: "/terms.html",
    cookiesHref: "/cookies.html",
    downloadText: "Download Result",
    expired: "Expired",
    statusReqFailed: "Status request failed",
    networkError: "Network error",
    creating: "Creating...",
    uploading: "Uploading file",
    createFailed: "Failed to create job",
    queuedMsg: "Job created. Waiting for processing",
    chooseDocFirst: "Please choose a document file first",
    docExtNotAllowed: "Extension is not supported for this task",
    chooseVideoFirst: "Please choose a video file first",
    videoExtNotAllowed: "Unsupported video input format",
    audioExtNotAllowed: "Audio extraction only supports video inputs",
  },
};

const navButtons = Array.from(document.querySelectorAll(".tool-btn"));
const panels = Array.from(document.querySelectorAll(".tool-panel"));

const langSelect = document.getElementById("langSelect");

const docForm = document.getElementById("docForm");
const videoForm = document.getElementById("videoForm");
const audioForm = document.getElementById("audioForm");

const statusCard = document.getElementById("statusCard");
const jobIdText = document.getElementById("jobIdText");
const jobStatusText = document.getElementById("jobStatusText");
const jobMessageText = document.getElementById("jobMessageText");
const expiresAtText = document.getElementById("expiresAtText");
const remainingText = document.getElementById("remainingText");
const downloadLink = document.getElementById("downloadLink");

const docRules = {
  DOC_TO_PDF: [".doc", ".docx"],
  PDF_TO_DOCX: [".pdf"],
};

const videoInputExt = [".mp4", ".m4v", ".mkv", ".mov", ".avi", ".webm", ".flv"];

const textIds = [
  "brandSub",
  "langLabel",
  "langOptionZh",
  "langOptionEn",
  "navDoc",
  "navVideo",
  "navAudio",
  "heroTitle",
  "heroDesc",
  "guideTitle",
  "guideDesc",
  "guideStep1",
  "guideStep2",
  "guideStep3",
  "guideStep4",
  "faqTitle",
  "faqQ1",
  "faqQ2",
  "faqQ3",
  "adComplianceNote",
  "docTitle",
  "docSub",
  "docTaskLabel",
  "docTaskOpt1",
  "docTaskOpt2",
  "docFileLabel",
  "docSubmit",
  "videoTitle",
  "videoSub",
  "videoTargetLabel",
  "videoQualityLabel",
  "videoFileLabel",
  "videoSubmit",
  "audioTitle",
  "audioSub",
  "audioTargetLabel",
  "audioQualityLabel",
  "audioFileLabel",
  "audioSubmit",
  "statusTitle",
  "statusJobLabel",
  "statusStateLabel",
  "statusMsgLabel",
  "statusExpLabel",
  "statusRemLabel",
  "footerPrivacyLink",
  "footerTermsLink",
  "footerCookiesLink",
  "cookieSettingsBtn",
];

let currentLang = "zh";
let currentJobId = null;
let pollTimer = null;
let countdownTimer = null;
let currentExpiresAt = null;
let currentJobMeta = { tool: "unknown", task: "unknown" };
let trackedTerminalState = null;

function t(key) {
  const dict = I18N[currentLang] || I18N.zh;
  return dict[key] || key;
}

function trackEvent(eventName, payload) {
  if (typeof window.gtag !== "function") {
    return;
  }
  try {
    window.gtag("event", eventName, payload || {});
  } catch (_) {
    // Ignore analytics runtime errors so conversion flow is not interrupted.
  }
}

function applyLanguage(lang) {
  currentLang = I18N[lang] ? lang : "zh";
  document.documentElement.lang = currentLang === "zh" ? "zh-CN" : "en";

  textIds.forEach((id) => {
    const el = document.getElementById(id);
    if (el) {
      el.textContent = t(id);
    }
  });

  downloadLink.textContent = t("downloadText");
  const privacyLink = document.getElementById("footerPrivacyLink");
  const termsLink = document.getElementById("footerTermsLink");
  const cookiesLink = document.getElementById("footerCookiesLink");
  if (privacyLink) {
    privacyLink.href = t("privacyHref");
  }
  if (termsLink) {
    termsLink.href = t("termsHref");
  }
  if (cookiesLink) {
    cookiesLink.href = t("cookiesHref");
  }
  localStorage.setItem(LANG_KEY, currentLang);
  window.dispatchEvent(new CustomEvent("tw:langchange", { detail: { lang: currentLang } }));
}

function switchPanel(panelId) {
  navButtons.forEach((btn) => {
    btn.classList.toggle("is-active", btn.dataset.panel === panelId);
  });
  panels.forEach((panel) => {
    panel.classList.toggle("is-visible", panel.id === panelId);
  });
}

navButtons.forEach((btn) => {
  btn.addEventListener("click", () => switchPanel(btn.dataset.panel));
});

if (langSelect) {
  langSelect.addEventListener("change", () => {
    applyLanguage(langSelect.value);
  });
}

function getFileExtension(name) {
  const idx = name.lastIndexOf(".");
  if (idx < 0) {
    return "";
  }
  return name.slice(idx).toLowerCase();
}

function parseErrorPayload(obj, fallback) {
  if (!obj || typeof obj !== "object") {
    return fallback;
  }
  return obj.message || obj.detail || obj.error || fallback;
}

function setStatus(status, message) {
  jobStatusText.className = "";
  jobStatusText.textContent = status || "-";

  if (status === "DONE") {
    jobStatusText.classList.add("status-done");
  } else if (status === "ERROR") {
    jobStatusText.classList.add("status-error");
  }

  jobMessageText.textContent = message || "-";
}

function stopTimers() {
  if (pollTimer) {
    clearInterval(pollTimer);
    pollTimer = null;
  }
  if (countdownTimer) {
    clearInterval(countdownTimer);
    countdownTimer = null;
  }
}

function startCountdown() {
  if (!currentExpiresAt) {
    remainingText.textContent = "-";
    return;
  }

  if (countdownTimer) {
    clearInterval(countdownTimer);
  }

  countdownTimer = setInterval(() => {
    const expireMs = new Date(currentExpiresAt).getTime();
    const nowMs = Date.now();
    const remain = Math.floor((expireMs - nowMs) / 1000);

    if (Number.isNaN(remain)) {
      remainingText.textContent = "-";
      return;
    }

    remainingText.textContent = remain > 0 ? `${remain}s` : t("expired");
  }, 1000);
}

async function pollJobStatus() {
  if (!currentJobId) {
    return;
  }

  try {
    const resp = await fetch(`${API_BASE}/jobs/${currentJobId}`);
    if (!resp.ok) {
      let detail = `${t("statusReqFailed")} (${resp.status})`;
      try {
        detail = parseErrorPayload(await resp.json(), detail);
      } catch (_) {
        // ignore
      }
      setStatus("ERROR", detail);
      if (trackedTerminalState !== "ERROR") {
        trackEvent("job_failed", {
          job_id: currentJobId,
          tool: currentJobMeta.tool || "unknown",
          task: currentJobMeta.task || "unknown",
          stage: "status_http",
          http_status: resp.status,
        });
        trackedTerminalState = "ERROR";
      }
      stopTimers();
      return;
    }

    const data = await resp.json();
    setStatus(data.status, data.message);
    expiresAtText.textContent = data.expiresAt || "-";
    currentExpiresAt = data.expiresAt || null;
    startCountdown();

    if (data.status === "DONE" && data.downloadUrl) {
      downloadLink.hidden = false;
      downloadLink.href = data.downloadUrl;
      if (trackedTerminalState !== "DONE") {
        trackEvent("job_succeeded", {
          job_id: currentJobId,
          tool: currentJobMeta.tool || "unknown",
          task: currentJobMeta.task || "unknown",
        });
        trackedTerminalState = "DONE";
      }
      stopTimers();
      startCountdown();
      return;
    }

    if (data.status === "ERROR") {
      if (trackedTerminalState !== "ERROR") {
        trackEvent("job_failed", {
          job_id: currentJobId,
          tool: currentJobMeta.tool || "unknown",
          task: currentJobMeta.task || "unknown",
          stage: "status_payload",
          message: data.message || "",
        });
        trackedTerminalState = "ERROR";
      }
      stopTimers();
      startCountdown();
    }
  } catch (err) {
    setStatus("ERROR", `${t("networkError")}: ${err}`);
    if (trackedTerminalState !== "ERROR") {
      trackEvent("job_failed", {
        job_id: currentJobId,
        tool: currentJobMeta.tool || "unknown",
        task: currentJobMeta.task || "unknown",
        stage: "status_network",
      });
      trackedTerminalState = "ERROR";
    }
    stopTimers();
  }
}

async function createJob(payload, jobMeta) {
  stopTimers();
  statusCard.hidden = false;
  downloadLink.hidden = true;
  jobIdText.textContent = t("creating");
  setStatus("QUEUED", t("uploading"));
  expiresAtText.textContent = "-";
  remainingText.textContent = "-";
  currentJobMeta = jobMeta || { tool: "unknown", task: "unknown" };
  trackedTerminalState = null;
  trackEvent("upload_started", {
    tool: currentJobMeta.tool || "unknown",
    task: currentJobMeta.task || "unknown",
    file_ext: currentJobMeta.fileExt || "unknown",
    file_size_bytes: Number(currentJobMeta.fileSize || 0),
    target_format: currentJobMeta.targetFormat || "",
    quality: currentJobMeta.quality || "",
    lang: currentLang,
  });

  try {
    const resp = await fetch(`${API_BASE}/jobs`, {
      method: "POST",
      body: payload,
    });

    if (!resp.ok) {
      let detail = `${t("createFailed")} (${resp.status})`;
      try {
        detail = parseErrorPayload(await resp.json(), detail);
      } catch (_) {
        // ignore
      }
      setStatus("ERROR", detail);
      trackEvent("job_create_failed", {
        tool: currentJobMeta.tool || "unknown",
        task: currentJobMeta.task || "unknown",
        http_status: resp.status,
      });
      trackedTerminalState = "ERROR";
      return false;
    }

    const data = await resp.json();
    currentJobId = data.jobId;
    jobIdText.textContent = data.jobId;
    setStatus(data.status || "QUEUED", t("queuedMsg"));
    trackEvent("job_created", {
      job_id: data.jobId || "",
      tool: currentJobMeta.tool || "unknown",
      task: currentJobMeta.task || "unknown",
      status: data.status || "QUEUED",
    });

    await pollJobStatus();
    pollTimer = setInterval(pollJobStatus, 2000);
    return true;
  } catch (err) {
    setStatus("ERROR", `${t("networkError")}: ${err}`);
    trackEvent("job_create_failed", {
      tool: currentJobMeta.tool || "unknown",
      task: currentJobMeta.task || "unknown",
      stage: "create_network",
    });
    trackedTerminalState = "ERROR";
    return false;
  }
}

docForm.addEventListener("submit", async (event) => {
  event.preventDefault();

  const submitBtn = document.getElementById("docSubmit");
  const task = document.getElementById("docTask").value;
  const fileInput = document.getElementById("docFile");
  const file = fileInput.files[0];

  if (!file) {
    alert(t("chooseDocFirst"));
    return;
  }

  const allowed = docRules[task] || [];
  const ext = getFileExtension(file.name);
  if (!allowed.includes(ext)) {
    alert(`${t("docExtNotAllowed")}: ${ext || "(none)"}`);
    return;
  }

  submitBtn.disabled = true;
  try {
    const formData = new FormData();
    formData.append("file", file);
    formData.append("task", task);
    await createJob(formData, {
      tool: "document",
      task,
      fileExt: ext,
      fileSize: file.size,
    });
  } finally {
    submitBtn.disabled = false;
  }
});

videoForm.addEventListener("submit", async (event) => {
  event.preventDefault();

  const submitBtn = document.getElementById("videoSubmit");
  const targetFormat = document.getElementById("videoTarget").value;
  const quality = document.getElementById("videoQuality").value;
  const fileInput = document.getElementById("videoFile");
  const file = fileInput.files[0];

  if (!file) {
    alert(t("chooseVideoFirst"));
    return;
  }

  const ext = getFileExtension(file.name);
  if (!videoInputExt.includes(ext)) {
    alert(`${t("videoExtNotAllowed")}: ${ext || "(none)"}`);
    return;
  }

  submitBtn.disabled = true;
  try {
    const formData = new FormData();
    formData.append("file", file);
    formData.append("task", "VIDEO_CONVERT");
    formData.append("targetFormat", targetFormat);
    formData.append("quality", quality);
    await createJob(formData, {
      tool: "video",
      task: "VIDEO_CONVERT",
      fileExt: ext,
      fileSize: file.size,
      targetFormat,
      quality,
    });
  } finally {
    submitBtn.disabled = false;
  }
});

audioForm.addEventListener("submit", async (event) => {
  event.preventDefault();

  const submitBtn = document.getElementById("audioSubmit");
  const targetFormat = document.getElementById("audioTarget").value;
  const quality = document.getElementById("audioQuality").value;
  const fileInput = document.getElementById("audioFile");
  const file = fileInput.files[0];

  if (!file) {
    alert(t("chooseVideoFirst"));
    return;
  }

  const ext = getFileExtension(file.name);
  if (!videoInputExt.includes(ext)) {
    alert(`${t("audioExtNotAllowed")}: ${ext || "(none)"}`);
    return;
  }

  submitBtn.disabled = true;
  try {
    const formData = new FormData();
    formData.append("file", file);
    formData.append("task", "VIDEO_CONVERT");
    formData.append("targetFormat", targetFormat);
    formData.append("quality", quality);
    await createJob(formData, {
      tool: "audio",
      task: "VIDEO_CONVERT",
      fileExt: ext,
      fileSize: file.size,
      targetFormat,
      quality,
    });
  } finally {
    submitBtn.disabled = false;
  }
});

downloadLink.addEventListener("click", () => {
  trackEvent("download_clicked", {
    job_id: currentJobId || "",
    tool: currentJobMeta.tool || "unknown",
    task: currentJobMeta.task || "unknown",
  });
});

localStorage.setItem(LANG_KEY, "zh");
if (langSelect) {
  langSelect.value = "zh";
}
applyLanguage("zh");
