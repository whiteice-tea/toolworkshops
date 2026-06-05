(function () {
  const tools = Array.isArray(window.TW_TOOLS) ? window.TW_TOOLS : [];
  const toolId = document.body ? document.body.dataset.toolId : "";
  const tool = tools.find((item) => item.id === toolId);
  if (!tool) {
    renderFallback();
    return;
  }

  document.querySelectorAll("[data-tool-title]").forEach((el) => {
    setText(el, tool.title);
  });
  document.querySelectorAll("[data-tool-desc]").forEach((el) => {
    setText(el, tool.description);
  });
  document.querySelectorAll("[data-tool-run]").forEach((el) => {
    el.href = safeRunUrl(tool);
  });

  const formats = document.querySelector("[data-tool-formats]");
  if (formats) {
    formats.textContent = formatAccept(tool.accept);
  }

  const params = document.querySelector("[data-tool-params]");
  if (params) {
    params.replaceChildren();
    const fields = Array.isArray(tool.fields) ? tool.fields : [];
    if (!fields.length) {
      const item = document.createElement("li");
      item.textContent = "无需额外参数，上传后即可创建任务。";
      params.appendChild(item);
    }
    fields.forEach((field) => {
      const item = document.createElement("li");
      item.textContent = fieldHelp(field);
      params.appendChild(item);
    });
  }

  const result = document.querySelector("[data-tool-result]");
  if (result) {
    result.textContent = resultLabel(tool.resultType);
  }

  function fieldHelp(field) {
    if (!field || typeof field !== "object") {
      return "参数信息以运行页实际表单为准。";
    }
    const label = nonEmpty(field.label) || nonEmpty(field.name) || "参数";
    if (field.type === "select") {
      const options = Array.isArray(field.options) ? field.options.filter(Boolean).join(" / ") : "";
      return options ? `${label}：${options}` : `${label}：可在运行页选择`;
    }
    if (field.type === "preset" || field.type === "dimensionPreset") {
      const options = Array.isArray(field.options)
        ? field.options
            .map((option) => option && (option.label || option.value))
            .filter(Boolean)
            .join(" / ")
        : "";
      return options ? `${label}：${options}` : `${label}：可在运行页选择推荐配置`;
    }
    if (field.type === "checkbox") {
      return `${label}：可按需开启或关闭`;
    }
    const range = [field.min !== undefined ? `最小 ${field.min}` : "", field.max !== undefined ? `最大 ${field.max}` : ""]
      .filter(Boolean)
      .join("，");
    return range ? `${label}：${range}` : label;
  }

  function setText(el, value) {
    const text = nonEmpty(value);
    if (text) {
      el.textContent = text;
    }
  }

  function safeRunUrl(item) {
    return nonEmpty(item.runUrl) || nonEmpty(item.docUrl) || "/tools.html";
  }

  function nonEmpty(value) {
    return typeof value === "string" && value.trim() ? value.trim() : "";
  }

  function formatAccept(accept) {
    if (!accept) {
      return "请以运行页提示为准";
    }
    return accept
      .split(".")
      .join("")
      .split(",")
      .map((item) => item.trim())
      .filter(Boolean)
      .join(" / ");
  }

  function resultLabel(resultType) {
    return {
      audio: "输出一个音频文件",
      docx: "输出一个 DOCX 文件",
      pdf: "输出一个 PDF 文件",
      video: "输出一个视频文件",
      zip: "输出 ZIP 压缩包"
    }[resultType] || "根据文件数量输出单文件或 ZIP 压缩包";
  }

  function renderFallback() {
    const heroTitle = document.querySelector("[data-tool-title]");
    const heroDesc = document.querySelector("[data-tool-desc]");
    if (heroTitle) {
      heroTitle.textContent = "工具说明暂不可用";
    }
    if (heroDesc) {
      heroDesc.textContent = "当前工具配置没有加载成功，请返回工具列表重新选择。";
    }

    document.querySelectorAll("[data-tool-run]").forEach((el) => {
      el.href = "/tools.html";
      el.textContent = "返回工具列表";
    });

    const board = document.querySelector(".tool-board--full");
    if (board) {
      board.replaceChildren();
      const fallback = document.createElement("article");
      fallback.className = "content-card tool-doc-fallback";
      const heading = document.createElement("h3");
      heading.textContent = "工具说明暂不可用";
      const copy = document.createElement("p");
      copy.textContent = "页面没有找到对应工具配置，可能是链接已变更或资源尚未加载完成。";
      const link = document.createElement("a");
      link.href = "/tools.html";
      link.textContent = "返回工具列表";
      fallback.appendChild(heading);
      fallback.appendChild(copy);
      fallback.appendChild(link);
      board.appendChild(fallback);
    }
  }
})();
