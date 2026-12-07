# 轻译 · Android 中英翻译

一个只做中英互译的轻量 Android 应用。输入在上、结果在下，支持免费必应和自定义大模型两路翻译引擎，可从系统文本选择菜单唤起同款浮窗。

## 界面截图

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/main.png" width="260" alt="主界面"><br>主界面</td>
    <td align="center"><img src="docs/screenshots/floating.png" width="260" alt="划词浮窗"><br>划词浮窗</td>
    <td align="center"><img src="docs/screenshots/engine-settings.png" width="260" alt="引擎设置"><br>引擎设置</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/app-settings.png" width="260" alt="软件设置"><br>软件设置</td>
    <td align="center"><img src="docs/screenshots/history.png" width="260" alt="翻译历史"><br>翻译历史</td>
    <td></td>
  </tr>
</table>

## 功能

- **自动识别方向**：输入中文译为英文，输入英文译为中文，目标语言随输入自动切换。
- **双引擎**：免费必应接口（无需密钥）+ OpenAI 兼容大模型接口（接口地址、模型、Key、系统提示词可配置）。
- **多结果卡片**：所有启用引擎的译文同时展示，可复制、发送到输入、独占显示。
- **结果独占**：独占后结果撑满结果区，新翻译只调用该引擎；独占状态会保存，下次打开继续生效。
- **大模型结果可编辑**：单独独占大模型时，可直接修改译文，再点翻译右侧的 ↑ 按钮，让模型反推原文应该怎么改。
- **真正的交换**：交换按钮把第一条成功译文与输入内容互换，旧输入写回该结果卡片。
- **翻译历史**：最多 50 条，去重置顶，可回填、可清空。
- **浮窗与主界面同款**：划词菜单唤起后是同一套界面，可编辑、交换、查看多卡片；浮窗会避让键盘，输入/引擎激活时自动调整上下区域。
- **可调外观**：5 种主题色、深色模式、字体缩放、浮窗宽高。
- **紧凑布局**：方向文字与标题同行，状态栏使用小号胶囊。

## 构建

要求：

- JDK 17
- Android SDK Platform 34、Build Tools 34.0.0

```bash
git clone https://github.com/viyiviyi/qingyi-translator.git
cd qingyi-translator
./gradlew assembleRelease
```

APK 输出：`app/build/outputs/apk/release/app-release.apk`。

> 工程里的 release 变体使用 debug 签名，方便直接侧载体验；正式发布请换成自己的签名配置。

## 使用大模型

在「引擎设置 → 大模型接口」填写任意 OpenAI 兼容服务：

- 接口地址：例如 `https://api.openai.com/v1`、`https://api.deepseek.com`
- 模型名称：例如 `gpt-4o-mini`、`deepseek-chat`
- API Key
- 系统提示词（可选，留空使用内置中英翻译提示词）

点「测试连接」成功后再打开大模型引擎开关。

## 说明

- 必应使用网页端免费翻译接口，不是官方商用 API；接口结构变化时可能失效，应用会在状态栏显示失败原因。
- 大模型输出质量取决于所配置的模型与提示词。
- 应用不收集、不上传除待翻译文本之外的任何数据；设置与历史仅保存在本机。

## 代码结构

```
app/src/main/java/com/dsh/translator/
  MainActivity.java            主界面（加载 TranslatorScreen）
  ProcessTextActivity.java     划词菜单唤起，浮窗内加载同一套界面
  TranslatorScreen.java        输入/自动方向/多引擎调度/状态栏/卡片区域
  ResultBoard.java             多引擎结果卡片（复制、发送、独占、编辑）
  HistoryStore.java            翻译历史存储
  HistoryDialog.java           历史列表、回填与清空
  Langs.java                   中英文方向识别
  EngineSettingsActivity.java  引擎启停/排序/并发/大模型配置
  AppSettingsActivity.java     配色/字体/浮窗尺寸
  Settings.java / Palette.java / Ui.java
  engine/
    Engine.java                引擎接口
    BingEngine.java            免费必应（cn.bing.com token 流程）
    LlmEngine.java             OpenAI 兼容 chat/completions，含反推原文
    Http.java                  轻量 HTTP（Cookie、gzip）
    TranslationRunner.java     固定线程池 + 选中优先调度
```

## 版本

当前版本：1.0.12。安装包同时发布在 GitHub Releases。
