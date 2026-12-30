# 暮江藏锋（单人）· PICO Vibe Lab 独立发布工程

本目录是**独立 GitHub 仓库的内容**：仓库根即 Gradle 根、仅一个 `com.android.application` 模块，符合 PICO Vibe Lab「一仓一应用」的云打包规则。请勿把整个主项目仓库推送到 Vibe Lab。

## 1. 架构与当前能力边界

- **承载方式**：Android Spatial（Kotlin + PICO Spatial BOM 6.3.4）宿主应用，内置仅绑定 `127.0.0.1` 的本地静态服务，加载 `app/src/main/assets/web/index.html`。`127.0.0.1` 属安全上下文，PICO OS 6 WebView 属于官方三种 Web Runtime 之一，支持 WebXR Device API / Gamepads / Hand Input / Layers。
- **云构建红线**：Gradle 8.13、AGP 8.13.2、JDK 17 目标、compile/targetSdk 35、minSdk 32、仅 `arm64-v8a`、16 KB 页对齐、release 无签名配置（平台统一签名）、无 `mavenLocal()` 与密钥。Web 产物已预构建入库，云构建不调用 Node。
- **首版能力**：当前游戏引擎处于 `docs/VR基础-架构域-v1.md` 的 S0 阶段，**尚未实装 `renderer.xr.enabled` 与手柄控制器**。因此首版为平面大屏可玩版本，`vibelab.yaml` 的 `features` 如实声明 `none`，页面内 `__VIBELAB__` 仅做 `navigator.xr.isSessionSupported('immersive-vr')` 能力探测，不主动请求沉浸式会话。
- **待实装**：按 S1→S4 完成 VR 剔除策略、双目分眼计数、HMD 姿态提供器、控制器意图适配与 diegetic HUD 后，在同一仓库更新 Web 产物与 `vibelab.yaml`、推送新 Commit，即可提交 V0.2.0 沉浸 VR 版本。

## 2. 更新 Web 产物（仅在主项目 `pnpm build` 之后）

在主项目根目录 `F:/doodlewar.1photo.top` 执行：

```bash
pnpm build
node vibelab/tools/pack-web.mjs --game=mujiang-solo
python3 vibelab/tools/make-store-assets.py --game=mujiang-solo
python3 vibelab/tools/check_vibelab.py vibelab/mujiang-solo
```

`pack-web.mjs` 会排除 `.gz` / `.br` 冗余副本（约 20.7 MiB），注入 WebXR 能力桥，并输出 `vibelab-bundle-manifest.json`。

## 3. 填写真实发布信息

`vibelab.yaml` 中的 `build.repo_url` 与 `build.ai_model` 已按本次实际发布信息填写：

1. `build.repo_url`：`https://github.com/filwu8/mujiang-zangfeng-vibelab`
2. `build.ai_model`：`claude-opus-6`（`ai_tool: WorkBuddy (CodeBuddy Code)`；如平台申报口径不同，提交前请改为本人实际使用的模型名）。

其余字段（`app.name`、`slogan`、`description`、`version.notes`、`features: [none]`）已经按暮江藏锋单人版写好，可按需要调整。特性标签必须与真机能力一致，不得虚标。

## 4. 本地构建验证（可选，需 JDK 17 + Android SDK 35）

当前准备环境**未安装 JDK 与 Android SDK**，因此未执行 APK 构建；云打包会执行等价构建校验。若本机具备环境，可在发布前运行：

```bash
cd F:/doodlewar.1photo.top/vibelab/mujiang-solo
./gradlew assembleRelease
# 产物：app/build/outputs/apk/release/app-release-unsigned.apk
# 本地头显调试安装：./gradlew assembleRelease -Pvibelab.localDebugSigning=true
```

静态合规检查（不依赖 JDK）：

```bash
python3 F:/doodlewar.1photo.top/vibelab/tools/check_vibelab.py . --json
```

仅当 `FAIL = 0`（含真实 `repo_url` 与 `ai_model`）后提交。

## 5. 推送到 GitHub（由您在本机执行）

在 `F:/doodlewar.1photo.top/vibelab/mujiang-solo` 目录执行。先在 GitHub 网页创建一个**空仓库** `mujiang-zangfeng-vibelab`（不要勾选初始化 README / .gitignore / License，以免首次推送冲突）。

```bash
cd F:/doodlewar.1photo.top/vibelab/mujiang-solo
git init -b main
git add .
git commit -m "chore(release): publish mujiang zangfeng solo to vibelab"
git remote add origin https://github.com/filwu8/mujiang-zangfeng-vibelab.git
git push -u origin main
git status --short
git rev-parse HEAD
```

**记录 `git rev-parse HEAD` 输出的完整 40 位 Commit ID**，网页提交表单需要它。

若使用私有仓库：在 Vibe Lab 表单选择「私有仓库」，复制平台提供的 Deploy Key（标题为 `PICO Vibe Lab`），到 GitHub `Settings → Deploy keys → Add deploy key` 粘贴并保存，不授予写权限；切勿把私钥写入仓库。

## 6. 提交审核（必须由本人登录完成）

### 路线 A：创作者平台网页表单（推荐）

1. 登录中国大陆创作者平台：<https://developer-cn.picoxr.com/vibelab/myapp>（非中国大陆不含美国：<https://developer-global.picoxr.com/vibelab/myapp>）。
2. 点击「发布作品」，填写：
   - GitHub 仓库地址：与 `build.repo_url` 一致
   - GitHub Commit ID：上一步的完整 40 位 SHA
   - 仓库可见性：公开 / 私有
   - 技术栈：`Android Spatial`
   - 内容分类：`游戏`
   - 特性标签：`不支持上述特性`（与 `features: [none]` 一致）
   - 内容标签：`动作射击`
   - 版本名称：`V0.1.0`；版本说明：与 `version.notes` 一致
   - AI IDE / 创作工具与主要 AI 模型：按本人实际使用的工具与模型填写
3. 上传素材（`store/` 目录已生成且符合规格）：
   - 作品图标 `icon-1024.jpg`：1024×1024，84 KiB
   - 宣传海报 `poster-2560x1440.jpg`：2560×1440，228 KiB
   - 详情页截图 `detail-1.jpg`、`detail-2.jpg`：各 2560×1440
4. 保存草稿 → 预览确认 → 提交审核。云端按锁定 Commit 拉取并打包校验，通过后进入人工审核；结果通过站内信通知，拒绝原因含构建日志。

### 路线 B：PICO Release CLI（需 Node ≥ 20 并登录 PICO Auth CLI）

```bash
npm install -g @picoxr/pico-release-cli-cn@latest --registry https://registry.npmjs.org
pico-cli tool list --format json
pico-cli tool exec pico-release --json init
pico-cli tool exec pico-release --json add      # 创建草稿并回写 app.id 到 vibelab.yaml
# 若 app.id 变更，重新 commit/push 后再继续
pico-cli tool exec pico-release --json commit   # 保存草稿并返回 preview_url
pico-cli tool exec pico-release --json state '<应用ID>'
pico-cli tool exec pico-release --json push --wait --interval 10s --timeout 30m
pico-cli tool exec pico-release --json state '<应用ID>'
```

每次更新代码或介绍时：推送新 Commit → 修改 `version.name` → 重新 `add`/`commit`/`push`。仅改仓库地址或 Commit ID 且版本号不变不会触发新版本审核。

## 7. 其他子游戏分别发布

Vibe Lab 不支持同仓多作品，其余子游戏按同一套独立仓库发布：

```bash
cd F:/doodlewar.1photo.top
node vibelab/tools/new-game.mjs --game=kejian-battle      # 或 sunken-cathedral
node vibelab/tools/pack-web.mjs --game=kejian-battle
python3 vibelab/tools/make-store-assets.py --game=kejian-battle
python3 vibelab/tools/check_vibelab.py vibelab/kejian-battle
```

每个 `vibelab/<game>/` 目录独立 `git init`、独立 GitHub 仓库、独立提交审核。注意：课间大作战与沉没圣堂的联机/世界榜依赖服务端，离线单作品包需先做降级处理，否则仅单人部分可用。

## 8. 风险与边界

- Vibe Lab 是轻量空间作品社区，云打包为单 APK 且审核周期与规则会变；**「天国拯救式」开放世界 VR 应先把 Vibe Lab 当作技术验证与用户反馈入口**，长期架构按 `docs/VR基础-架构域-v1.md` 的 S1–S4 推进，真机 72/90Hz p95 达标后再声明沉浸能力。
- 静态检查为 28 PASS / 0 WARN / 0 FAIL；本环境无 JDK / Android SDK，未构建 APK，PICO 平台提交须由本人登录完成。
