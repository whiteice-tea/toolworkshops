(function () {
  const API_BASE = "/api";
  const tools = Array.isArray(window.TW_TOOLS) ? window.TW_TOOLS : [];
  const query = new URLSearchParams(window.location.search);
  const requestedToolId = query.get("tool") || "doc-to-pdf";
  const tool = tools.find((item) => item.id === requestedToolId);

  let selectedFiles = [];
  let currentJobId = null;
  let pollTimer = null;

  const title = document.getElementById("toolRunTitle");
  const desc = document.getElementById("toolRunDesc");
  const meta = document.getElementById("toolRunMeta");
  const form = document.getElementById("toolRunForm");
  const fileInput = document.getElementById("toolFiles");
  const fileList = document.getElementById("toolFileList");
  const fieldsWrap = document.getElementById("toolFields");
  const submitButton = document.getElementById("toolSubmit");
  const docLink = document.getElementById("toolDocLink");
  const statusCard = document.getElementById("statusCard");
  const jobIdText = document.getElementById("jobIdText");
  const jobStatusText = document.getElementById("jobStatusText");
  const jobMessageText = document.getElementById("jobMessageText");
  const downloadLink = document.getElementById("downloadLink");

  if (!tool) {
    title.textContent = "未找到工具";
    desc.textContent = "请返回工具目录重新选择。";
    meta.textContent = requestedToolId ? `未知工具：${requestedToolId}` : "缺少工具参数";
    docLink.href = "/tools.html";
    form.hidden = true;
    return;
  }

  title.textContent = tool.title;
  desc.textContent = tool.description;
  meta.textContent = `${tool.category} / ${resultLabel(tool.resultType)}`;
  fileInput.accept = tool.accept;
  fileInput.multiple = Boolean(tool.multiple);
  submitButton.textContent = `开始处理：${tool.title}`;
  docLink.href = tool.docUrl;
  renderFields();
  renderFileList();

  fileInput.addEventListener("change", () => {
    selectedFiles = Array.from(fileInput.files || []);
    renderFileList();
  });

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!validateBeforeSubmit()) {
      return;
    }

    const formData = new FormData();
    selectedFiles.forEach((file) => formData.append("files", file));
    formData.append("task", tool.task);
    const params = readParams();
    appendLegacyFields(formData, params);
    formData.append("params", JSON.stringify(params));

    submitButton.disabled = true;
    await createJob(formData);
  });

  downloadLink.addEventListener("click", () => {
    if (pollTimer) {
      clearInterval(pollTimer);
      pollTimer = null;
    }
  });

  function renderFields() {
    fieldsWrap.innerHTML = "";
    getFields().forEach((field) => {
      const row = document.createElement("div");
      row.className = field.type === "checkbox" ? "row row--check" : "row";
      if (field.fullWidth) {
        row.classList.add("field-grid__full");
      }

      const label = document.createElement("label");
      label.htmlFor = `field-${field.name}`;
      label.textContent = field.label;

      const input = createFieldInput(field);
      input.id = `field-${field.name}`;
      input.name = field.name;

      if (field.type === "checkbox") {
        row.appendChild(input);
        row.appendChild(label);
      } else {
        row.appendChild(label);
        row.appendChild(input);
      }
      fieldsWrap.appendChild(row);
    });
    applyDefaultPresets();
    wirePresetTargetSync();
  }

  function createFieldInput(field) {
    if (isPresetField(field)) {
      const select = document.createElement("select");
      (field.options || []).forEach((optionConfig) => {
        const option = document.createElement("option");
        option.value = optionConfig.value;
        option.textContent = optionConfig.label || optionConfig.value;
        option.selected = optionConfig.value === field.defaultValue;
        select.appendChild(option);
      });
      select.addEventListener("change", () => {
        applyFieldPreset(field, select.value);
      });
      return select;
    }

    if (field.type === "select") {
      const select = document.createElement("select");
      (field.options || []).forEach((optionValue) => {
        const option = document.createElement("option");
        option.value = optionValue;
        option.textContent = optionValue;
        option.selected = optionValue === field.defaultValue;
        select.appendChild(option);
      });
      return select;
    }

    const input = document.createElement("input");
    input.type = field.type;
    if (field.min !== undefined) input.min = field.min;
    if (field.max !== undefined) input.max = field.max;
    if (field.step !== undefined) input.step = field.step;
    if (field.placeholder) input.placeholder = field.placeholder;
    if (field.type === "checkbox") {
      input.checked = Boolean(field.defaultValue);
    } else if (field.defaultValue !== undefined) {
      input.value = field.defaultValue;
    }
    return input;
  }

  function renderFileList() {
    fileList.innerHTML = "";
    if (selectedFiles.length === 0) {
      const empty = document.createElement("li");
      empty.className = "file-list-empty";
      empty.textContent = "尚未选择文件";
      fileList.appendChild(empty);
      return;
    }

    selectedFiles.forEach((file, index) => {
      const item = document.createElement("li");
      item.className = "file-list-item";

      const name = document.createElement("span");
      name.textContent = file.name;
      item.appendChild(name);

      const size = document.createElement("small");
      size.textContent = formatBytes(file.size);
      item.appendChild(size);

      if (tool.sortable) {
        item.appendChild(orderButton("上移", index, -1));
        item.appendChild(orderButton("下移", index, 1));
      }
      fileList.appendChild(item);
    });
  }

  function orderButton(text, index, delta) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = "small-action";
    button.textContent = text;
    button.disabled = index + delta < 0 || index + delta >= selectedFiles.length;
    button.addEventListener("click", () => {
      const nextIndex = index + delta;
      const next = selectedFiles.slice();
      [next[index], next[nextIndex]] = [next[nextIndex], next[index]];
      selectedFiles = next;
      renderFileList();
    });
    return button;
  }

  function readParams() {
    const values = {};
    getFields().forEach((field) => {
      const input = document.getElementById(`field-${field.name}`);
      if (!input) {
        return;
      }
      if (field.skipParam || isPresetField(field)) {
        return;
      }
      if (field.type === "checkbox") {
        values[field.name] = input.checked;
      } else if (field.type === "number") {
        if (input.value !== "") {
          values[field.name] = Number(input.value);
        }
      } else {
        values[field.name] = input.value;
      }
    });
    if (tool.sortable) {
      values.order = selectedFiles.map((_, index) => index);
    }
    return values;
  }

  function getFields() {
    return Array.isArray(tool.fields) ? tool.fields : [];
  }

  function isPresetField(field) {
    return field.type === "preset" || field.type === "dimensionPreset";
  }

  function applyDefaultPresets() {
    getFields()
      .filter((field) => isPresetField(field) && field.defaultValue)
      .forEach((field) => {
        applyFieldPreset(field, field.defaultValue);
      });
  }

  function applyFieldPreset(field, value) {
    const option = (field.options || []).find((item) => item.value === value);
    if (!option) {
      return;
    }
    (field.targets || []).forEach((targetName) => {
      if (option[targetName] === undefined) {
        return;
      }
      const target = document.getElementById(`field-${targetName}`);
      if (target) {
        if (target.type === "checkbox") {
          target.checked = Boolean(option[targetName]);
        } else {
          target.value = option[targetName];
        }
      }
    });
  }

  function wirePresetTargetSync() {
    getFields()
      .filter((field) => isPresetField(field))
      .forEach((field) => {
        (field.targets || []).forEach((targetName) => {
          const target = document.getElementById(`field-${targetName}`);
          if (!target) {
            return;
          }
          const sync = () => syncFieldPreset(field);
          target.addEventListener("input", sync);
          target.addEventListener("change", sync);
        });
      });
  }

  function syncFieldPreset(field) {
    const select = document.getElementById(`field-${field.name}`);
    if (!select) {
      return;
    }
    const match = (field.options || []).find((option) => {
      if (!(field.targets || []).every((targetName) => option[targetName] !== undefined)) {
        return false;
      }
      return (field.targets || []).every((targetName) => {
        const target = document.getElementById(`field-${targetName}`);
        if (!target) {
          return false;
        }
        if (target.type === "checkbox") {
          return Boolean(option[targetName]) === target.checked;
        }
        return String(option[targetName]) === target.value;
      });
    });
    select.value = match ? match.value : "custom";
  }

  function appendLegacyFields(formData, params) {
    getFields().forEach((field) => {
      if (!field.submitAs) {
        return;
      }
      const value = params[field.name];
      if (value === undefined || value === null || value === "") {
        return;
      }
      formData.append(field.submitAs, String(value));
    });
  }

  function validateBeforeSubmit() {
    if (selectedFiles.length === 0) {
      showInlineError("请先选择文件");
      return false;
    }
    if (tool.minFiles && selectedFiles.length < tool.minFiles) {
      showInlineError(`这个工具至少需要 ${tool.minFiles} 个文件`);
      return false;
    }
    if (tool.maxFiles && selectedFiles.length > tool.maxFiles) {
      showInlineError(`这个工具最多支持 ${tool.maxFiles} 个文件`);
      return false;
    }
    if (tool.id === "image-resize") {
      const current = readParams();
      if (!current.width && !current.height) {
        showInlineError("请至少填写宽度或高度");
        return false;
      }
    }
    if (tool.id === "audio-cut") {
      const current = readParams();
      if (current.startSeconds >= current.endSeconds) {
        showInlineError("开始秒数必须小于结束秒数");
        return false;
      }
    }
    return true;
  }

  async function createJob(payload) {
    statusCard.hidden = false;
    downloadLink.hidden = true;
    jobIdText.textContent = "创建中...";
    setStatus("QUEUED", "正在上传文件");

    let resp;
    try {
      resp = await fetch(`${API_BASE}/jobs`, { method: "POST", body: payload });
    } catch (error) {
      setStatus("ERROR", `网络请求失败：${error}`);
      submitButton.disabled = false;
      return;
    }

    if (!resp.ok) {
      setStatus("ERROR", await errorText(resp));
      submitButton.disabled = false;
      return;
    }

    let data;
    try {
      data = await readJsonOrError(resp, "任务响应不是有效 JSON");
    } catch (error) {
      setStatus("ERROR", error.message);
      submitButton.disabled = false;
      return;
    }
    currentJobId = data.jobId;
    jobIdText.textContent = data.jobId;
    setStatus(data.status || "QUEUED", "任务已创建，等待处理");
    if (pollTimer) clearInterval(pollTimer);
    await pollJobStatus();
    pollTimer = setInterval(pollJobStatus, 2000);
  }

  async function pollJobStatus() {
    if (!currentJobId) return;
    let resp;
    try {
      resp = await fetch(`${API_BASE}/jobs/${currentJobId}`);
    } catch (error) {
      setStatus("ERROR", `状态请求失败：${error}`);
      clearPoll();
      submitButton.disabled = false;
      return;
    }

    if (!resp.ok) {
      setStatus("ERROR", await errorText(resp));
      clearPoll();
      submitButton.disabled = false;
      return;
    }

    let data;
    try {
      data = await readJsonOrError(resp, "状态响应不是有效 JSON");
    } catch (error) {
      setStatus("ERROR", error.message);
      clearPoll();
      submitButton.disabled = false;
      return;
    }
    setStatus(data.status, data.message || "-");
    if (data.status === "DONE" && data.downloadUrl) {
      downloadLink.hidden = false;
      downloadLink.href = data.downloadUrl;
      clearPoll();
      submitButton.disabled = false;
    }
    if (data.status === "ERROR") {
      clearPoll();
      submitButton.disabled = false;
    }
  }

  function setStatus(status, message) {
    jobStatusText.className = "";
    jobStatusText.textContent = status || "-";
    if (status === "DONE") jobStatusText.classList.add("status-done");
    if (status === "ERROR") jobStatusText.classList.add("status-error");
    jobMessageText.textContent = message || "-";
  }

  function showInlineError(message) {
    statusCard.hidden = false;
    downloadLink.hidden = true;
    jobIdText.textContent = "-";
    setStatus("ERROR", message);
  }

  async function errorText(resp) {
    try {
      const data = await resp.json();
      return data.message || data.detail || data.error || `请求失败 (${resp.status})`;
    } catch (_) {
      return `请求失败 (${resp.status})`;
    }
  }

  async function readJsonOrError(resp, message) {
    try {
      return await resp.json();
    } catch (_) {
      throw new Error(message);
    }
  }

  function clearPoll() {
    if (pollTimer) {
      clearInterval(pollTimer);
      pollTimer = null;
    }
  }

  function resultLabel(resultType) {
    return {
      audio: "输出音频",
      docx: "输出 DOCX",
      pdf: "输出 PDF",
      video: "输出视频",
      zip: "打包下载"
    }[resultType] || "单文件或打包下载";
  }

  function formatBytes(bytes) {
    if (!Number.isFinite(bytes)) return "-";
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
  }
})();
