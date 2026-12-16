# PhiChartDL

从 [`7aGiven/Phigros_Resource`](https://github.com/7aGiven/Phigros_Resource) 拉取谱面、音频与曲绘，自动打包导出为 **Phira `.pez`** 谱面包的 Android 原生应用（Kotlin + Jetpack Compose + Material 3）。

## 核心特性

- **直连 `chart` 分支并完整保留噪域（`blockAreaList`）**：从 `chart/{songId}.0/{LEVEL}.json` 下载原始官方谱面字节流并直接写入 `.pez`，**不做 RPE 转换、不做有损重序列化**，100% 保留 Phigros 4.0 的 `blockAreaList`（噪域/红区）字段；同时提供只读检测，下载后直接显示该谱面包含的噪域数量。
- **自定义下载难度**：支持在顶栏全局预设默认难度（`EZ` / `HD` / `IN` / `AT` 多选），也支持单曲详情页按实际定数与谱师单独勾选，或批量多选歌曲按自定义难度一键队列导出。
- **标准 Phira `.pez` 导出**：生成完整 `info.txt`、`{id}.json`、`{id}.ogg`、`{id}.png`（自动回退 `{id}_{LEVEL}.png` 差分曲绘），默认写入系统 `Download/PhiChartDL/` 目录（也支持 SAF 自定义导出目录），导出后支持一键分享或直接用 Phira 打开。
- **可配置曲绘质量与 GitHub 源**：支持切换高清曲绘（`illustration`）或低清小体积曲绘（`illustrationLowRes`），支持自定义 GitHub Raw 镜像/代理前缀。
- **Material 3 动态取色**：Android 12+ 自动跟随系统 Monet 动态配色，支持深浅色模式。

## GitHub Actions 自动编译

仓库内置 `.github/workflows/build.yml`：

1. 直接推送至 GitHub 即可触发编译，生成 Debug APK 并在 Actions Artifacts 中下载。
2. 如需自动签名 Release APK，在仓库 `Settings -> Secrets and variables -> Actions` 中配置以下 4 个 Secrets：
   - `KEYSTORE_BASE64`：签名 `.jks` / `.keystore` 文件的 Base64 编码
   - `KEYSTORE_PASSWORD`：Keystore 密码
   - `KEY_ALIAS`：Key 别名
   - `KEY_PASSWORD`：Key 密码
