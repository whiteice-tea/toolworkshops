# ToolWorkshop（便携工坊）Java 转换后端上线手册

本版本包含：
- Word -> PDF（doc/docx -> pdf）
- PDF -> DOCX
- 视频转换：mp4/m4v/mkv/mov/avi/webm
- 音频提取：mp3/wav
- 临时文件策略：容器临时目录 + 10 分钟未操作自动删除

## 1. 本地开发运行（Docker Compose）

```bash
cd /opt/apps/toolworkshop
cp .env.example .env
# 编辑 .env（至少 CADDY_EMAIL）

docker compose --env-file .env up -d --build
docker compose ps
```

查看日志：

```bash
docker compose logs -f backend
docker compose logs -f caddy
```

## 2. VPS 上运行（Docker Compose + systemd 思路）

```bash
mkdir -p /opt/apps/toolworkshop && cd /opt/apps/toolworkshop
# git clone <repo> .
cp .env.example .env

docker compose --env-file .env up -d --build
```

可选：systemd 托管（思路）

```ini
# /etc/systemd/system/toolworkshop.service
[Unit]
Description=ToolWorkshop Stack
After=docker.service
Requires=docker.service

[Service]
Type=oneshot
WorkingDirectory=/opt/apps/toolworkshop
RemainAfterExit=yes
ExecStart=/usr/bin/docker compose --env-file .env up -d --build
ExecStop=/usr/bin/docker compose down
TimeoutStartSec=0

[Install]
WantedBy=multi-user.target
```

启用：

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now toolworkshop
sudo systemctl status toolworkshop
```

## 3. 环境变量说明

`.env` 关键项：

```env
CADDY_EMAIL=admin@toolworkshop.net
TZ=Asia/Shanghai
APP_JOBS_ROOT=/tmp/toolworkshop/jobs
JOB_TTL_SECONDS=600
CLEANUP_INTERVAL_SECONDS=60
MAX_UPLOAD_MB=300
MAX_CONCURRENT_JOBS=2
```

说明：
- `JOB_TTL_SECONDS`：判断过期的 TTL，默认 600 秒
- `CLEANUP_INTERVAL_SECONDS`：清理任务间隔，默认 60 秒
- `MAX_UPLOAD_MB`：上传体积限制（Spring multipart）
- `MAX_CONCURRENT_JOBS`：转码线程池并发上限（建议 1~2）

## 4. API 使用示例

说明：对外路径是 `/api/...`，由 Caddy 转发到 backend。

### 4.1 DOCX -> PDF

```bash
curl -X POST "https://toolworkshop.net/api/jobs" \
  -F "file=@./sample.docx" \
  -F "task=DOC_TO_PDF"
```

### 4.2 视频 -> WEBM

```bash
curl -X POST "https://toolworkshop.net/api/jobs" \
  -F "file=@./sample.mkv" \
  -F "task=VIDEO_CONVERT" \
  -F "targetFormat=webm" \
  -F "quality=MEDIUM"
```

### 4.3 视频 -> MP3

```bash
curl -X POST "https://toolworkshop.net/api/jobs" \
  -F "file=@./sample.mp4" \
  -F "task=VIDEO_CONVERT" \
  -F "targetFormat=mp3" \
  -F "quality=FAST"
```

查询状态：

```bash
curl "https://toolworkshop.net/api/jobs/{jobId}"
```

下载结果：

```bash
curl -L "https://toolworkshop.net/api/jobs/{jobId}/download?token={token}" -o output.bin
```

## 5. 临时文件策略说明

- 所有任务文件都写入容器内：`/tmp/toolworkshop/jobs/{jobId}`
- `docker compose down` 或容器销毁后，临时文件自然消失（未做 volume 持久化）
- 每次调用以下接口会刷新 `lastAccessAt`：
  - `GET /api/jobs/{jobId}`
  - `GET /api/jobs/{jobId}/download?token=...`
- 清理器每 60 秒扫描一次：
  - `now > lastAccessAt + TTL` 或 `now > createdAt + TTL` 即删除整个任务目录

## 6. 常见问题

1. LibreOffice 转换失败
   - 查看 `docker compose logs -f backend`，确认输入文件非损坏，扩展名与内容一致。

2. ffmpeg 编码报错
   - 部分 WEBM 转码依赖 `libvpx-vp9/libopus`，镜像中不可用时会返回 ERROR message。

3. PDF -> DOCX 效果不理想
   - 复杂版式无法保证完全还原（表格、字体、分栏场景常见）。

4. 上传被拒绝
   - 检查 `MAX_UPLOAD_MB`，并确认反向代理/防火墙无额外限制。

5. 任务很快消失
   - 检查 TTL 与清理逻辑（`createdAt` 和 `lastAccessAt` 条件）。

## 7. 关键架构说明

- Caddy 负责：HTTPS、`www -> 主域名`、`/api` 反向代理、静态资源缓存头
- Backend 负责：任务队列（线程池）、调用 LibreOffice/ffmpeg、meta.json、token 下载、定时清理
- 没有数据库、没有对象存储、没有持久化上传目录（符合临时工具站 MVP）

## Compliance Add-on (Privacy, Terms, Cookies, Consent)

This project now includes:
- Privacy Policy page: `/privacy.html`
- Terms of Service page: `/terms.html`
- Cookie Policy page: `/cookies.html`
- Cookie consent banner + preferences center (can be reopened any time)
- Google Consent Mode v2 signal mapping (`ad_storage`, `ad_user_data`, `ad_personalization`, `analytics_storage`)
- TCF bridge support via `window.__tcfapi` (for certified CMP integration)

### EEA / UK / CH Ad Consent

For AdSense traffic in EEA/UK/CH, use a Google-certified CMP that supports IAB TCF.
When a CMP script is present and exposes `__tcfapi`, this site maps CMP outcomes to Consent Mode v2.

### Optional Hooks

You can optionally set global variables before `consent.js`:
- `window.TW_GA_MEASUREMENT_ID` for GA4 loading after analytics consent
- `window.TW_ADSENSE_CLIENT` for AdSense script loading after ad consent
- Add `data-ad-eligible="true"` to pages that have substantial publisher content and are allowed to load AdSense.
  Pages without this flag (or with `data-ad-eligible="false"`) will not load AdSense scripts.

Without explicit consent, non-essential categories stay denied by default.

## Ad Compliance Remediation (ToolWorkshop)

Implemented page-level ad gating to align with Google Publisher/AdSense policy.

### Page Type Model

The frontend now supports these page types via `data-page-type`:
- `CONTENT_PAGE`
- `TOOL_DOC_PAGE`
- `TOOL_RUN_PAGE`
- `SYSTEM_PAGE`
- `AUTH_PAGE`

### Hard Ad Rules in `consent.js`

Ad script loading is force-disabled for:
- `TOOL_RUN_PAGE`
- `SYSTEM_PAGE`
- `AUTH_PAGE`

Ad script loading is allowed only for:
- `CONTENT_PAGE`
- `TOOL_DOC_PAGE`

And only when:
- user has granted ad consent
- `window.TW_ADSENSE_CLIENT` is present
- page is ad-eligible (`data-ad-eligible` is not explicitly false)

### Current Page Mapping

- `/` (home content): `CONTENT_PAGE`, ads enabled
- `/tools.html` (tool introduction): `TOOL_DOC_PAGE`, ads enabled
- `/run.html` (tool run page): `TOOL_RUN_PAGE`, ads disabled
- `/result.html` (result page): `TOOL_RUN_PAGE`, ads disabled
- `/404.html`: `SYSTEM_PAGE`, ads disabled
- `/privacy.html`, `/terms.html`, `/cookies.html`: `CONTENT_PAGE`, ads disabled

### Layout Safety Notes

- Do not place ads near upload / convert / download controls.
- Do not style ad containers like action buttons.
- Keep clear visual separation between ad blocks and tool operation blocks.

### Pre-Release Checklist

- All system/error pages: no ads
- All auth/account flow pages: no ads
- All pure tool run pages: no ads
- Ads shown only on readable, substantive content pages
