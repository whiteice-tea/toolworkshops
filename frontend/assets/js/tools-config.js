window.TW_TOOLS = [
  {
    id: "doc-to-pdf",
    task: "DOC_TO_PDF",
    category: "文档工具",
    title: "Word 转 PDF",
    description: "将 DOC/DOCX 转换为便于提交和分享的 PDF 文件。",
    docUrl: "/tools/doc-to-pdf.html",
    runUrl: "/run.html?tool=doc-to-pdf",
    accept: ".doc,.docx",
    multiple: false,
    minFiles: 1,
    maxFiles: 1,
    resultType: "pdf",
    color: "blue",
    fields: []
  },
  {
    id: "pdf-to-docx",
    task: "PDF_TO_DOCX",
    category: "文档工具",
    title: "PDF 转 Word",
    description: "把 PDF 转为可编辑 DOCX，适合继续修改内容。",
    docUrl: "/tools/pdf-to-docx.html",
    runUrl: "/run.html?tool=pdf-to-docx",
    accept: ".pdf",
    multiple: false,
    minFiles: 1,
    maxFiles: 1,
    resultType: "docx",
    color: "green",
    fields: []
  },
  {
    id: "video-convert",
    task: "VIDEO_CONVERT",
    category: "视频工具",
    title: "视频格式转换",
    description: "支持 mp4、mkv、mov、avi、webm 等常见格式。",
    docUrl: "/tools/video-convert.html",
    runUrl: "/run.html?tool=video-convert",
    accept: ".mp4,.m4v,.mkv,.mov,.avi,.webm,.flv",
    multiple: false,
    minFiles: 1,
    maxFiles: 1,
    resultType: "video",
    color: "coral",
    fields: [
      {
        name: "videoConvertPreset",
        label: "转换预设",
        type: "preset",
        fullWidth: true,
        skipParam: true,
        defaultValue: "mp4-medium",
        targets: ["targetFormat", "quality"],
        options: [
          { value: "mp4-medium", label: "通用 MP4 / 标准质量", targetFormat: "mp4", quality: "MEDIUM" },
          { value: "mp4-fast", label: "快速 MP4 / 较快处理", targetFormat: "mp4", quality: "FAST" },
          { value: "mp4-high", label: "高清 MP4 / 高质量", targetFormat: "mp4", quality: "HIGH" },
          { value: "webm-medium", label: "网页 WebM / 标准质量", targetFormat: "webm", quality: "MEDIUM" },
          { value: "mov-high", label: "剪辑 MOV / 高质量", targetFormat: "mov", quality: "HIGH" },
          { value: "custom", label: "自定义参数" }
        ]
      },
      { name: "targetFormat", label: "输出格式", type: "select", options: ["mp4", "m4v", "mkv", "mov", "avi", "webm"], defaultValue: "mp4", submitAs: "targetFormat" },
      { name: "quality", label: "质量档位", type: "select", options: ["FAST", "MEDIUM", "HIGH"], defaultValue: "MEDIUM", submitAs: "quality" }
    ]
  },
  {
    id: "audio-extract",
    task: "VIDEO_CONVERT",
    category: "音频工具",
    title: "提取音频",
    description: "从视频中提取 mp3 或 wav，便于整理素材。",
    docUrl: "/tools/audio-extract.html",
    runUrl: "/run.html?tool=audio-extract",
    accept: ".mp4,.m4v,.mkv,.mov,.avi,.webm,.flv",
    multiple: false,
    minFiles: 1,
    maxFiles: 1,
    resultType: "audio",
    color: "violet",
    fields: [
      {
        name: "audioExtractPreset",
        label: "音频预设",
        type: "preset",
        fullWidth: true,
        skipParam: true,
        defaultValue: "mp3-medium",
        targets: ["targetFormat", "quality"],
        options: [
          { value: "mp3-medium", label: "MP3 / 标准质量", targetFormat: "mp3", quality: "MEDIUM" },
          { value: "mp3-fast", label: "MP3 / 快速提取", targetFormat: "mp3", quality: "FAST" },
          { value: "mp3-high", label: "MP3 / 高质量", targetFormat: "mp3", quality: "HIGH" },
          { value: "wav-high", label: "WAV / 高保真", targetFormat: "wav", quality: "HIGH" },
          { value: "custom", label: "自定义参数" }
        ]
      },
      { name: "targetFormat", label: "音频格式", type: "select", options: ["mp3", "wav"], defaultValue: "mp3", submitAs: "targetFormat" },
      { name: "quality", label: "质量档位", type: "select", options: ["FAST", "MEDIUM", "HIGH"], defaultValue: "MEDIUM", submitAs: "quality" }
    ]
  },
  {
    id: "image-resize",
    task: "IMAGE_RESIZE",
    category: "图片工具",
    title: "图片修改分辨率",
    description: "在线批量修改 JPG、PNG 图片尺寸。",
    docUrl: "/tools/image-resize.html",
    runUrl: "/run.html?tool=image-resize",
    accept: ".jpg,.jpeg,.png",
    multiple: true,
    minFiles: 1,
    maxFiles: 100,
    resultType: "zip",
    color: "blue",
    fields: [
      {
        name: "resizePreset",
        label: "尺寸预设",
        type: "preset",
        fullWidth: true,
        skipParam: true,
        defaultValue: "1280x720",
        targets: ["width", "height"],
        options: [
          { value: "1280x720", label: "横图 1280 × 720", width: 1280, height: 720 },
          { value: "1920x1080", label: "高清 1920 × 1080", width: 1920, height: 1080 },
          { value: "1080x1080", label: "方图 1080 × 1080", width: 1080, height: 1080 },
          { value: "512x512", label: "头像 512 × 512", width: 512, height: 512 },
          { value: "custom", label: "自定义尺寸" }
        ]
      },
      { name: "width", label: "宽度", type: "number", min: 1, placeholder: "例如 1280" },
      { name: "height", label: "高度", type: "number", min: 1, placeholder: "例如 720" },
      { name: "keepRatio", label: "保持比例", type: "checkbox", defaultValue: true },
      { name: "outputFormat", label: "输出格式", type: "select", options: ["jpg", "png"], defaultValue: "jpg" },
      {
        name: "imageQualityPreset",
        label: "质量预设",
        type: "preset",
        fullWidth: true,
        skipParam: true,
        defaultValue: "balanced",
        targets: ["quality"],
        options: [
          { value: "compact", label: "小体积 / 68", quality: 68 },
          { value: "balanced", label: "推荐 / 82", quality: 82 },
          { value: "high", label: "高质量 / 92", quality: 92 },
          { value: "custom", label: "自定义质量" }
        ]
      },
      { name: "quality", label: "图片质量", type: "number", min: 1, max: 100, defaultValue: 82 }
    ]
  },
  {
    id: "images-to-pdf",
    task: "IMAGES_TO_PDF",
    category: "图片工具",
    title: "图片转 PDF",
    description: "将多张图片按顺序合成为一个 PDF 文件。",
    docUrl: "/tools/images-to-pdf.html",
    runUrl: "/run.html?tool=images-to-pdf",
    accept: ".jpg,.jpeg,.png",
    multiple: true,
    sortable: true,
    minFiles: 1,
    maxFiles: 100,
    resultType: "pdf",
    color: "green",
    fields: [
      {
        name: "pdfLayoutPreset",
        label: "版式预设",
        type: "preset",
        fullWidth: true,
        skipParam: true,
        defaultValue: "a4-portrait-10",
        targets: ["pageSize", "orientation", "marginMm"],
        options: [
          { value: "a4-portrait-10", label: "A4 竖版 / 10 mm 边距", pageSize: "A4", orientation: "portrait", marginMm: 10 },
          { value: "a4-portrait-0", label: "A4 竖版 / 无边距", pageSize: "A4", orientation: "portrait", marginMm: 0 },
          { value: "a4-landscape-10", label: "A4 横版 / 10 mm 边距", pageSize: "A4", orientation: "landscape", marginMm: 10 },
          { value: "letter-portrait-10", label: "Letter 竖版 / 10 mm 边距", pageSize: "LETTER", orientation: "portrait", marginMm: 10 },
          { value: "custom", label: "自定义版式" }
        ]
      },
      { name: "pageSize", label: "页面尺寸", type: "select", options: ["A4", "LETTER"], defaultValue: "A4" },
      { name: "orientation", label: "方向", type: "select", options: ["portrait", "landscape"], defaultValue: "portrait" },
      { name: "marginMm", label: "边距 mm", type: "number", min: 0, max: 50, defaultValue: 10 }
    ]
  },
  {
    id: "pdf-to-images",
    task: "PDF_TO_IMAGES",
    category: "PDF 工具",
    title: "PDF 文件页面图片化",
    description: "将 PDF 每一页导出为 PNG 图片并打包下载。",
    docUrl: "/tools/pdf-to-images.html",
    runUrl: "/run.html?tool=pdf-to-images",
    accept: ".pdf",
    multiple: true,
    minFiles: 1,
    maxFiles: 20,
    resultType: "zip",
    color: "gray",
    fields: [
      {
        name: "dpiPreset",
        label: "清晰度预设",
        type: "preset",
        fullWidth: true,
        skipParam: true,
        defaultValue: "balanced",
        targets: ["dpi"],
        options: [
          { value: "fast", label: "快速预览 / 96 DPI", dpi: 96 },
          { value: "balanced", label: "推荐 / 144 DPI", dpi: 144 },
          { value: "sharp", label: "清晰 / 200 DPI", dpi: 200 },
          { value: "max", label: "最高 / 300 DPI", dpi: 300 },
          { value: "custom", label: "自定义 DPI" }
        ]
      },
      { name: "dpi", label: "清晰度 DPI", type: "number", min: 72, max: 300, defaultValue: 144 },
      { name: "outputFormat", label: "输出格式", type: "select", options: ["png"], defaultValue: "png" }
    ]
  },
  {
    id: "video-reverse",
    task: "VIDEO_REVERSE",
    category: "视频工具",
    title: "视频倒放",
    description: "将视频画面倒放，可选择是否保留倒放音频。",
    docUrl: "/tools/video-reverse.html",
    runUrl: "/run.html?tool=video-reverse",
    accept: ".mp4,.m4v,.mkv,.mov,.avi,.webm,.flv",
    multiple: true,
    minFiles: 1,
    maxFiles: 20,
    resultType: "zip",
    color: "slate",
    fields: [
      {
        name: "videoReversePreset",
        label: "倒放预设",
        type: "preset",
        fullWidth: true,
        skipParam: true,
        defaultValue: "mp4-silent-balanced",
        targets: ["keepAudio", "outputFormat", "quality"],
        options: [
          { value: "mp4-silent-balanced", label: "MP4 / 不保留音频 / 推荐质量", keepAudio: false, outputFormat: "mp4", quality: 82 },
          { value: "mp4-audio-balanced", label: "MP4 / 保留音频 / 推荐质量", keepAudio: true, outputFormat: "mp4", quality: 82 },
          { value: "mp4-silent-high", label: "MP4 / 不保留音频 / 高质量", keepAudio: false, outputFormat: "mp4", quality: 92 },
          { value: "webm-silent-balanced", label: "WebM / 不保留音频 / 推荐质量", keepAudio: false, outputFormat: "webm", quality: 82 },
          { value: "custom", label: "自定义参数" }
        ]
      },
      { name: "keepAudio", label: "保留音频", type: "checkbox", defaultValue: false },
      { name: "outputFormat", label: "输出格式", type: "select", options: ["mp4", "m4v", "mkv", "mov", "avi", "webm"], defaultValue: "mp4" },
      { name: "quality", label: "质量", type: "number", min: 1, max: 100, defaultValue: 82 }
    ]
  },
  {
    id: "audio-speed",
    task: "AUDIO_SPEED",
    category: "音频工具",
    title: "音频变速工具",
    description: "调整音频播放速度，支持批量处理。",
    docUrl: "/tools/audio-speed.html",
    runUrl: "/run.html?tool=audio-speed",
    accept: ".mp3,.wav,.m4a,.aac,.ogg,.flac",
    multiple: true,
    minFiles: 1,
    maxFiles: 100,
    resultType: "zip",
    color: "cyan",
    fields: [
      {
        name: "speedPreset",
        label: "速度预设",
        type: "preset",
        fullWidth: true,
        skipParam: true,
        defaultValue: "faster",
        targets: ["speed"],
        options: [
          { value: "slower", label: "慢放 / 0.75×", speed: 0.75 },
          { value: "faster", label: "稍快 / 1.25×", speed: 1.25 },
          { value: "fast", label: "快放 / 1.5×", speed: 1.5 },
          { value: "double", label: "倍速 / 2×", speed: 2 },
          { value: "custom", label: "自定义速度" }
        ]
      },
      { name: "speed", label: "速度倍率", type: "number", min: 0.25, max: 4, step: 0.05, defaultValue: 1.25 },
      { name: "outputFormat", label: "输出格式", type: "select", options: ["mp3", "wav"], defaultValue: "mp3" }
    ]
  },
  {
    id: "audio-merge",
    task: "AUDIO_MERGE",
    category: "音频工具",
    title: "音频拼接工具",
    description: "按顺序拼接多个音频文件并导出一个音频。",
    docUrl: "/tools/audio-merge.html",
    runUrl: "/run.html?tool=audio-merge",
    accept: ".mp3,.wav,.m4a,.aac,.ogg,.flac",
    multiple: true,
    sortable: true,
    minFiles: 2,
    maxFiles: 100,
    resultType: "audio",
    color: "violet",
    fields: [
      { name: "outputFormat", label: "输出格式", type: "select", options: ["mp3", "wav"], defaultValue: "mp3" }
    ]
  },
  {
    id: "audio-cut",
    task: "AUDIO_CUT",
    category: "音频工具",
    title: "音频剪切工具",
    description: "按开始时间和结束时间截取音频。",
    docUrl: "/tools/audio-cut.html",
    runUrl: "/run.html?tool=audio-cut",
    accept: ".mp3,.wav,.m4a,.aac,.ogg,.flac",
    multiple: true,
    minFiles: 1,
    maxFiles: 100,
    resultType: "zip",
    color: "purple",
    fields: [
      {
        name: "audioCutPreset",
        label: "截取预设",
        type: "preset",
        fullWidth: true,
        skipParam: true,
        defaultValue: "first-10",
        targets: ["startSeconds", "endSeconds"],
        options: [
          { value: "first-10", label: "开头 10 秒", startSeconds: 0, endSeconds: 10 },
          { value: "first-30", label: "开头 30 秒", startSeconds: 0, endSeconds: 30 },
          { value: "first-60", label: "开头 60 秒", startSeconds: 0, endSeconds: 60 },
          { value: "intro-15-45", label: "15 秒到 45 秒", startSeconds: 15, endSeconds: 45 },
          { value: "custom", label: "自定义时间" }
        ]
      },
      { name: "startSeconds", label: "开始秒数", type: "number", min: 0, step: 0.1, defaultValue: 0 },
      { name: "endSeconds", label: "结束秒数", type: "number", min: 0.1, step: 0.1, defaultValue: 10 },
      { name: "outputFormat", label: "输出格式", type: "select", options: ["mp3", "wav"], defaultValue: "mp3" }
    ]
  }
];
