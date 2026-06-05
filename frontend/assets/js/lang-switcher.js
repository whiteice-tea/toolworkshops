(function () {
  const LANG_KEY = "tw_lang";
  const path = window.location.pathname || "/";
  const switcher = document.querySelector("[data-global-lang-switch]");
  const runtimeSelect = document.getElementById("langSelect");

  const translations = {
    navHome: "首页",
    navTools: "工具",
    navRun: "开始转换",
    navResult: "结果规则",
    navPrivacy: "隐私政策",
    navTerms: "服务条款",
    navCookies: "Cookie 政策",
    cookieSettings: "Cookie 设置",
    homeBrandTitle: "ToolWorkshop 导航",
    homeBrandSub: "文档、视频、音频转换工具箱",
    homeHeroKicker: "热门工具",
    homeHeroTitle: "用工具，查说明，完成转换。",
    homeHeroDesc:
      "ToolWorkshop 把文件转换工具、工具说明和结果规则分开展示。选择文档、视频或音频工具，上传文件后等待任务完成并下载结果。",
    homePrimaryCta: "打开转换中心",
    homeSecondaryCta: "查看支持格式",
    homeSideHot: "热门工具",
    homeSideDocs: "文档转换",
    homeSideVideo: "视频工具",
    homeSideAudio: "音频提取",
    homeSideRules: "下载规则",
    homeBoardTitle: "热门转换工具",
    homeBoardMore: "更多",
    cardDocTitle: "Word 转 PDF",
    cardDocDesc: "将 DOC/DOCX 转换为便于提交和分享的 PDF 文件。",
    cardPdfTitle: "PDF 转 Word",
    cardPdfDesc: "把 PDF 转为可编辑 DOCX，适合继续修改内容。",
    cardVideoTitle: "视频格式转换",
    cardVideoDesc: "支持 mp4、mkv、mov、avi、webm 等常见格式。",
    cardAudioTitle: "提取音频",
    cardAudioDesc: "从视频中提取 mp3 或 wav，便于整理素材。",
    cardRulesTitle: "结果与过期",
    cardRulesDesc: "了解临时文件保留、下载时机和过期后的处理方式。",
    cardPrivacyTitle: "隐私与 Cookie",
    cardPrivacyDesc: "查看隐私政策、服务条款与 Cookie 设置。",
    homeFlowTitle: "推荐流程",
    homeFlowStep1: "选择合适的转换工具。",
    homeFlowStep2: "上传文件并创建任务。",
    homeFlowStep3: "任务完成后及时下载结果。",
    toolsBrandTitle: "工具中心",
    toolsBrandSub: "转换工作流在这里，说明文档单独整理。",
    toolsHeroKicker: "转换工作台",
    toolsHeroTitle: "选择需要的文件转换工具。",
    toolsHeroDesc: "文档、视频和音频流程分开展示，输入格式、输出格式和任务状态都更清楚。",
    toolsPrimaryCta: "开始转换",
    toolsSecondaryCta: "查看结果规则",
    toolsBoardTitle: "支持的工作流",
    toolsDocKicker: "文档",
    toolsDocTitle: "DOC / DOCX / PDF",
    toolsDocDesc: "适合提交版 PDF、可编辑文档恢复和常规办公文件转换。",
    toolsDocItem1: "DOC/DOCX 转 PDF",
    toolsDocItem2: "PDF 转 DOCX",
    toolsDocItem3: "建议使用结构清晰、字体标准的源文件",
    toolsVideoKicker: "视频",
    toolsVideoTitle: "常见视频格式转换",
    toolsVideoDesc: "根据速度、体积和输出需求选择质量档位。",
    toolsVideoItem1: "mp4 / m4v / mkv / mov / avi / webm",
    toolsVideoItem2: "FAST、MEDIUM、HIGH 质量档位",
    toolsVideoItem3: "适合浏览器和设备兼容场景",
    toolsAudioKicker: "音频",
    toolsAudioTitle: "从视频提取 MP3 或 WAV",
    toolsAudioDesc: "无需离开同一个工具界面，即可提取音频用于整理、复盘或后期处理。",
    toolsAudioItem1: "mp3 和 wav 输出",
    toolsAudioItem2: "支持视频文件作为输入",
    toolsAudioItem3: "适合课程、访谈和剪辑素材",
    resultBrandTitle: "结果规则",
    resultBrandSub: "下载、临时保存与任务过期说明",
    resultDownloadTitle: "下载规则",
    resultDownloadSub: "转换结果只做短期保存，请在任务完成后及时下载。",
    resultRule1: "任务完成后，请在有效期内下载转换结果。",
    resultRule2: "临时文件用于交付本次结果，不作为长期网盘保存。",
    resultRule3: "如果任务已经过期，请重新上传文件并创建新任务。",
    resultNextTitle: "下一步",
    resultNextSub: "回到转换中心重新上传文件，或继续创建新的转换任务。",
    resultBackCta: "返回转换中心",
    runSupportTitle: "使用提示",
    runSupport1: "上传前先确认源文件扩展名与当前工具匹配。",
    runSupport2: "任务处理期间保持页面打开，方便状态轮询完成。",
    runSupport3: "阅读结果规则，了解下载时间和过期行为。",
    runSupportedWorkflows: "支持的工作流",
    runResultRules: "结果规则",
  };

  const zhPageMap = {
    "/privacy.html": "/privacy-zh.html",
    "/terms.html": "/terms-zh.html",
    "/cookies.html": "/cookies-zh.html",
  };

  function applyChinese() {
    document.documentElement.lang = "zh-CN";
    localStorage.setItem(LANG_KEY, "zh");

    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const value = translations[el.dataset.i18n];
      if (value) {
        el.textContent = value;
      }
    });

    if (runtimeSelect && runtimeSelect.value !== "zh") {
      runtimeSelect.value = "zh";
      runtimeSelect.dispatchEvent(new Event("change", { bubbles: true }));
    }

    if (switcher) {
      switcher.querySelectorAll("[data-lang-choice]").forEach((button) => {
        const isChinese = button.dataset.langChoice === "zh";
        button.hidden = !isChinese;
        button.classList.toggle("is-active", isChinese);
      });
    }
  }

  const zhTarget = zhPageMap[path];
  if (zhTarget) {
    window.location.replace(zhTarget);
    return;
  }

  applyChinese();
})();
