(function () {
  const board = document.getElementById("toolDirectory");
  const tools = Array.isArray(window.TW_TOOLS) ? window.TW_TOOLS : [];
  const categoryAnchors = {
    "文档工具": "document-tools",
    "视频工具": "video-tools",
    "音频工具": "audio-tools",
    "图片工具": "image-tools",
    "PDF 工具": "pdf-tools"
  };

  if (!board) {
    return;
  }

  if (!tools.length) {
    renderEmptyState("工具配置加载失败", "请刷新页面，或先返回首页再进入工具目录。");
    return;
  }

  const groups = tools.reduce((acc, tool) => {
    const category = tool.category || "其他工具";
    if (!acc[category]) {
      acc[category] = [];
    }
    acc[category].push(tool);
    return acc;
  }, {});

  board.innerHTML = "";
  Object.entries(groups).forEach(([category, items]) => {
    const section = document.createElement("section");
    section.className = "tool-category-section";
    section.id = categoryAnchors[category] || categoryToAnchor(category);
    section.tabIndex = -1;

    const head = document.createElement("div");
    head.className = "section-head";
    const heading = document.createElement("h3");
    heading.textContent = category;
    head.appendChild(heading);
    section.appendChild(head);

    const grid = document.createElement("div");
    grid.className = "tool-card-grid";
    items.forEach((tool) => {
      grid.appendChild(toolCard(tool));
    });
    section.appendChild(grid);
    board.appendChild(section);
  });

  window.addEventListener("hashchange", scrollToHashTarget);
  requestAnimationFrame(scrollToHashTarget);

  function toolCard(tool) {
    const link = document.createElement("a");
    link.className = "tool-card-item";
    link.href = tool.docUrl || tool.runUrl || "/tools.html";

    const icon = document.createElement("span");
    icon.className = `tool-card-icon tool-card-icon--${tool.color || "blue"}`;
    icon.textContent = (tool.title || "工具").slice(0, 2);
    link.appendChild(icon);

    const body = document.createElement("span");
    const title = document.createElement("strong");
    title.textContent = tool.title || "未命名工具";
    const desc = document.createElement("small");
    desc.textContent = tool.description || "工具说明暂不可用。";
    const formats = document.createElement("em");
    formats.textContent = formatAccept(tool.accept);

    body.appendChild(title);
    body.appendChild(desc);
    body.appendChild(formats);
    link.appendChild(body);
    return link;
  }

  function formatAccept(accept) {
    if (!accept) {
      return "查看说明";
    }
    return accept
      .split(",")
      .map((item) => item.trim())
      .filter(Boolean)
      .join(" ");
  }

  function categoryToAnchor(category) {
    return String(category || "tools")
      .trim()
      .toLowerCase()
      .replace(/\s+/g, "-")
      .replace(/[^\w-]/g, "") || "tools";
  }

  function scrollToHashTarget() {
    const hash = window.location.hash;
    if (!hash) {
      return;
    }

    const id = decodeURIComponent(hash.slice(1));
    const target = document.getElementById(id);
    if (!target) {
      return;
    }

    const stickyHeaderOffset = 68;
    const top = target.getBoundingClientRect().top + window.scrollY - stickyHeaderOffset;
    window.scrollTo({ top: Math.max(0, top), behavior: "auto" });
    target.focus({ preventScroll: true });
  }

  function renderEmptyState(title, message) {
    board.innerHTML = "";
    const empty = document.createElement("section");
    empty.className = "tool-directory-empty";

    const heading = document.createElement("h3");
    heading.textContent = title;
    const copy = document.createElement("p");
    copy.textContent = message;
    const link = document.createElement("a");
    link.href = "/";
    link.textContent = "返回首页";

    empty.appendChild(heading);
    empty.appendChild(copy);
    empty.appendChild(link);
    board.appendChild(empty);
  }
})();
