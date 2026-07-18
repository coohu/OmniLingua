# OmniLingua - 智能多模态外语学习与对话式交互引擎

OmniLingua 是一款基于 **Kotlin** 和 **Jetpack Compose** 打造的多模态、多大语言模型（LLM）驱动的现代化外语学习与对话实验室应用。系统提供拟真、情境化的对话互动环境，深度集成了智能语音输入、即时翻译、语法自动纠偏诊断以及艾宾浩斯/莱特纳（Leitner）卡片记忆算法，旨在解决传统外语学习者在口语交际、语法精进和词汇积累方面的核心痛点。

---

## 🌟 核心特色与功能模块

### 1. 聊天实验室 (Chat Lab) —— 浸润式语言对抗交际
*   **全模态交互体验**：内置高度集成的语音识别（STT）和自然语音合成（TTS）状态流，支持实时口语对练，同时支持流式多维气泡对话。
*   **智能旁白翻译**：支持点击触发母语微弱提示或常驻双语翻译，让学习者在大胆表达的同时能随时获取翻译兜底。
*   **CUI 命令行联动**：整合了交互式对话指令（Conversational User Interface），使得会话环境能够响应特殊功能与指令。

### 2. 词汇与莱特纳记忆库 (Leitner Vocab & Flashcards)
*   **自动难词捕捉**：在与 OmniLingua 进行情境会话期间，系统能够通过上下文智能化甄别高难词汇并自动翻译、提取音标和例句，一键流转为生词卡。
*   **艾宾浩斯-莱特纳分箱算法**：构建科学的 1-5 阶段 Leitner 复习算法。根据学习者的“忘记”或“记住”反馈，动态计算并重新安排卡片的下一次到期时间。
*   **灵活的手动维护**：支持词汇手动增加、音标拼读、翻译及例句维护，并支持多语言字典管理与卡片一键删除。

### 3. 语法与表达诊断报告 (Grammar Correction Reports)
*   **语言能力雷达图**：动态评估并生成语法准确度、会话流畅度、词汇复杂度等三维能力指标和总得分（Grade）。
*   **精细纠错对比**：提供直观的红色划线错误原句（Original Error）与绿色高亮修正后表达（Corrected Expression）对比。
*   **专业导师解析**：提供详细的错误归因解析（Tutor Explanation）以及一键听取标准语法修正发音。

### 4. 语言情境会话沙盒 (Conversational Sessions)
*   **多语言自定义目标**：支持英语、日语、法语、西班牙语等多语种切换。
*   **三级难度精准匹配**：提供 Beginner、Intermediate、Advanced 难度，动态干预 LLM 产生的语法复杂度与表达。
*   **情境定义与历史留档**：可自主输入模拟情境（如“咖啡店点餐”、“面试”），建立独立沙盒档案，历史对话随查随看。

### 5. 开发者工具与高级配置 (Developer Settings)
*   **全界面双语无缝切换**：应用完整适配中英双语，一键转换所有导航、按钮和表单标签。
*   **多 LLM 节点热切换及容灾机制**：
    *   内置 Google Gemini、OpenAI、Anthropic Claude、本地 Ollama 节点。
    *   **高可用灾备方案（High-Availability Fallback Node）**：支持当主模型节点发生速率限制（Rate Limit）或异常时，自动无感漂移至备选模型，确保口语练习无阻断。
*   **语音引擎定制**：支持无级调节 TTS 语速（Speed）和音调（Pitch）。

---

## 🛠️ 核心技术架构与技术栈

本应用严格按照现代 Android 开发的最佳实践构建，确保高内聚、低耦合以及极佳的界面流畅度：

*   **UI 框架**：100% **Jetpack Compose** 声明式 UI 编写，全面遵循 Material Design 3 (M3) 设计规范。采用优雅的暗色卡片流（Slate Dark Theme）搭配动态霓虹发光边框，强化交互高级感。
*   **应用架构**：遵循官方 **MVVM (Model-View-ViewModel)** 和 **单向数据流 (UDF)** 模式。
*   **数据持久化**：采用 **Room Database (SQLite)** 管理和存储高并发词汇卡、语法报告、情景会话及对话上下文。
*   **异步机制**：全面使用 Kotlin **Coroutines** 和 **SharedFlow / StateFlow** 响应式流处理机制，确保语音合成与界面数据的零卡顿协同。
*   **密钥管理安全规范**：使用 **Secrets Gradle Plugin** 通过 `.env` 配置文件注入 API 密钥，代码中全面通过 `BuildConfig` 进行安全获取，不硬编码。
*   **国际化模块**：定制化设计了轻量级、全覆盖的 `LocaleStrings` 国际化翻译池。

---

## 📂 项目结构简述

```text
/
├── app/
│   ├── src/main/java/com/example/
│   │   ├── MainActivity.kt               # 主活动，管理根布局和标签栏导航
│   │   ├── data/
│   │   │   ├── db/                      # Room 实体 (Flashcard, Session, Message 等) 及 DAO
│   │   │   └── pref/                    # AppPreferences 本地首选项及密钥获取
│   │   └── ui/
│   │       ├── localization/            # LocaleStrings (中英双语字典及分流)
│   │       ├── screens/                 # 界面实现 (Chat, Flashcards, Reports, Settings, History)
│   │       └── viewmodel/               # MainViewModel 业务核心、状态中心与多 LLM 编排
│   └── build.gradle.kts                 # 模块级 Gradle 构建配置
├── metadata.json                        # AI Studio 平台标识与能力声明
└── settings.gradle.kts                  # 项目根构建管理
```

---

## 🚀 编译与调试指南

由于本项目运行在容器化或特定的开发集成环境中，请根据以下指示进行快速编译和部署：

1.  **准备环境**
    确保配置了支持的 Java Development Kit (JDK 17+) 及 Android SDK。

2.  **密钥配置 (可选)**
    在 AI Studio 的 Secrets 选项卡中注入您的 API Keys，或在本地创建并填写 `/app/src/main/assets/.env`：
    ```env
    GEMINI_API_KEY=your_key_here
    OPENAI_API_KEY=your_key_here
    ```

3.  **构建与运行**
    若使用自带构建系统，可通过控制台快捷键或直接运行：
    ```bash
    gradle :app:assembleDebug
    ```
    完成构建后，APK 将通过 Streaming Emulator 自动安装和渲染。

---

## 💎 设计哲学

OmniLingua 相信，真正的外语练习工具不应该仅仅提供死板的选择题。通过**真实情境交际（沙盒）**结合**即时诊断反馈（语法纠错）**与**长期记忆闭环（Leitner 词卡）**，本系统力求构建一个能与学习者共同成长的终身第二母语助教。
