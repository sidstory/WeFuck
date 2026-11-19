# WeKit 美化功能移植进度

## 最新调整（2026-11-19）

- 4.04 移除滚动自动隐藏版完整 release 构建成功，module.prop 确认为 4.04-release；ZIP/内部 APK CRC、20 个 SHA256 旁车及双 ABI ELF 检查通过。产物 `wefuck-zygisk/release/WeFuck-1230-4.04-release.zip`，9,172,065 字节，SHA256 `bf1a435c439905a62937411c14df35ed5324c1724cd8c813905f720008a05aac`。未安装。
- 按用户要求删除“滚动会话列表自动隐藏”功能：移除设置项、偏好读取、首页与通讯录滚动 Hook、滚动状态与隐藏判据；旧偏好即便仍存于 MMKV 也不再使用。保留下拉小程序面板隐藏/恢复底栏及当前两页留白、高光描边修正。版本 4.03 → 4.04，身份检查通过，完整 Zygisk release 构建中，未安装。
- 首页扣除一个栏高的候选完整 release 构建通过，ZIP/内部 APK CRC、20 个 SHA256 旁车及双 ABI ELF 校验通过。最新同名 4.03 ZIP 为 9,175,051 字节，SHA256 `2f3c3e2a9cd1357dfc823db887a3ad0bb27ee9a82851d264f569e48a89db9411`；未安装，待用户确认首页高度，通讯录保持上一版实现。
- 用户确认通讯录留白已生效，要求首页减去一个底栏高度，以抵消原有留白。仅对 page=0 的目标新增 padding 从 H+2G 改为 2G（仍不低于宿主原 padding）；通讯录 H+2G 不变。底栏高度沿用 56dp，描边等其他逻辑不变。修正版完整构建中，未安装；原有留白具体来源未额外断言为已追踪确认。
- WxRecyclerView 支持及底栏尺寸计算候选完整 release 构建成功，ZIP/内部 APK CRC、20 个 SHA256 旁车、双 ABI ELF 校验通过。最新 `wefuck-zygisk/release/WeFuck-1230-4.03-release.zip` 为 9,174,599 字节，SHA256 `7dcf147b6b3e4a3d82d55ca797c84240ed3c5e77905f58ddb3ecef77cc0e268e`。未安装，通讯录命中与首页留白高度均待真机验证。
- 用户反馈 Fragment 方案首页生效但留白近两倍、通讯录无效。只读 Activity 树 `/tmp/opencode/wefuck-clearance-activity.txt` 确认实际通讯录为 MvvmAddressUIFragment + WxRecyclerView，旧版 AddressUI/ListView 不能代表当前布局。补充 page=1 下 RecyclerView 基类识别；首页仍只匹配 ConversationListView。不再用 getLocationInWindow 推算 G，改为底栏 WRAP_CONTENT 实测高度减固定胶囊 H（此布局高度由 H+12dp+导航 inset 构成），从尺寸排除所有父级/自身动画位移，仍使用 H+2G 而非盲目减半。首页过量是否完全由坐标推算导致尚待验证；修正版构建中，未安装。
- Fragment 根视图定位修正版完整 release 构建通过，ZIP/内部 APK CRC、20 个 SHA256 旁车及双 ABI ELF 校验通过。最新同名 4.03 ZIP 为 9,174,613 字节，SHA256 `c78b27ee32e3611cc761e8c741bebc78a47da4c8fa062cfb8b2cdc6e7f86a42e`。未安装，待用户验证两页末尾留白；如仍异常，通过 Floating list clearance 日志核实列表命中与 H/G/目标 padding。
- 用户反馈两页底部留白均未生效。提取实际 8.0.79 `androidx.viewpager.widget.ViewPager` 确认 LayoutParams 页码字段为 `f13166e`，而非 ItemInfo 中仍保留名称的 `position`；上一版按 LayoutParams.position 筛选时静默跳过了全部页面。改通过 MainTabUI.TabsAdapter.getItem(0/1) → Fragment.getView() 获取实际根视图，仅处理属于当前 pager 的列表，并添加每个列表一次的命中/几何值日志与一次性异常诊断。描边与 H+2G 公式保持不变，修正版构建中，尚未安装。
- 悬浮底栏微调完整 release 构建通过；ZIP/内部 APK CRC、20 个 SHA256 旁车、内部 native 与 Zygisk 双 ABI ELF 检查通过。产物 `wefuck-zygisk/release/WeFuck-1230-4.03-release.zip`，9,174,164 字节，SHA256 `2daf515b268956095ad9df65730568473618444cc436581160e48d46870d1f7f`；版本仍为 4.03，覆盖同名旧包，未安装，待真机验证描边与两页列表末尾留白。
- 悬浮底栏微调：液态玻璃外沿与按压滑块的高光描边均以库默认宽度换算成物理像素后减 1px（下限 0），不减少 1dp。首页/通讯录列表末尾预留改为栏高 H + 2G，G 按窗口中栏下沿至底部的距离计算，包含导航区域；排除底栏自动隐藏 translationY，避免滚动时留白跳动。仅悬浮模式安装，脱离窗口时释放监听并恢复原 padding/clipToPadding。身份检查通过，完整构建进行中，待真机验证。
- 用户确认 title boundary Paint 候选生效，标题下线已消失且小程序返回无黑屏；保留当前实现。后续任务转为微信检测相关代码与模块可观察面的只读审计，暂不修改隐藏策略。
- title boundary Paint 候选完整 Zygisk release 构建成功，ZIP/内部 APK CRC、20 个 SHA256 旁车及 native ABI 检查通过。最新 `wefuck-zygisk/release/WeFuck-1230-4.03-release.zip` 为 9,172,147 字节，SHA256 `443ad913d78e9aa8f9e8b97217a4f5762b470b5c991c3c5e62d094170df82656`。仍为 4.03，覆盖此前 overlay 候选同名包；未安装，待首页边框及小程序返回回归。
- 用户保持首页静止后，抓到 `/tmp/opencode/wefuck-title-ready.png`、`wefuck-title-ready-activity.txt`、`wefuck-title-ready-layout.zip`。依据 SDK ViewHierarchyEncoder 解码为 `wefuck-title-ready-layout.json`。静止细线 y=268、外围 RGB 219，邻行 RGB 237；首页 ActionBarContainer bottom=268、elevation=0、shadow=false，Toolbar elevation=0，TaskBarContainer bottom=268。标题子树无独立一像素线。结合此前回弹线 y=324，当前最匹配源码 `ConversationListView.dispatchDraw` 在标题高度+偏移处绘制的专用线（视觉上是 title border，不是会话行 divider）；仍需抑制后验证，不将布局推断写作已证实绘制归属。编码树中另一个 ActionBarContainer elevation=1 属其他嵌套页面，不能全局清除。
- 撤下无效 AppCompat overlay 候选；改在 BeautifyConversationList 中定位专用 title boundary Paint（dispatchDraw 读取且构造函数赋值），仅圆角岛屿开启时在单次绘制前 alpha=0、after 恢复。不改原始 Drawable、不跳过原 dispatchDraw、不碰 taskbar 黑遮罩 Paint、不碰行分割线。完整构建进行中，未刷机。
- 用户反馈 title 边框候选无效并授权 ADB 抓布局。保存 `/tmp/opencode/wefuck-title-border{,-stable}-activity.txt`、截图、window 及模块日志。PID 23228，首次 LauncherUI 有焦点。模块文件日志确认 `Title bottom overlay resolved: androidx.appcompat.widget.ActionBarOverlayLayout.i`，所以不是 Dex 字段解析失败（尚无逐 draw 命中证据）。首次截图像素检查：横线 y=324，外围由 RGB 237 变为单行 RGB 219；同轮 Activity 树 ActionBarContainer bottom=268，TaskBarContainer bottom=324。该轮处于下拉回弹过程，截图/树非原子采集，不能据此直接断言线来源，但值得检查是否随下拉偏移移动。标题子树未出现独立细线 View。随后手机切换到其他应用，第二组截图不是首页；`cmd window dump-visible-window-views` 中也无微信，不能用来判定微信绘制属性。待首页静止再采编码布局及截图，不据非同步坐标盲改。
- 用户确认独立副本取色修正版已解决圆角岛屿开启时的小程序返回黑屏。保留该修正，后续去线不修改宿主标题背景。
- 标题 bottom overlay 候选完整 Zygisk release 构建成功；身份检查、ZIP/内部 APK CRC、20 个包内 SHA256 旁车及双 ABI native 检查通过。产物 `wefuck-zygisk/release/WeFuck-1230-4.03-release.zip`，9,172,399 字节，SHA256 `8933823edcd04cdd05a0bc4c6b5c626defc183a13e30ba73703ef89ba71db201`。版本号仍 4.03，覆盖同名旧包；未刷机，标题底边框实际效果及下拉返回仍需真机回归。
- 标题边框候选首次构建暴露构建工具遗漏：`GenerateMethodHashesTask` 的 inline delegate 正则未包含 `dexField`，导致只声明字段委托的 `IResolveDex` 被误报为空，已有其他功能的字段规则也未进入缓存哈希。已将 Field 加入识别，重新执行完整构建；不以空 resolveDex 绕过校验。
- 用户进一步指出截图目标是首页 title 的 bottom border，而非列表分割线。撤下本轮列表 Paint 候选，不修改列表 `dispatchDraw`。改为在 `BeautifyConversationList` 中用 DexKit 精确定位 AppCompat `ActionBarOverlayLayout.draw(Canvas)` 使用的唯一 Drawable（Play 8.0.79 为 `f10063i`，来自 `windowContentOverlay`，在 ActionBarContainer.bottom 处绘制）。仅圆角岛屿启用、且该 overlay 为首页会话列表祖先时，在一次 draw 内暂置该字段为 null，after 恢复；不修改 Drawable bounds/alpha，不清标题背景，不跳过原绘制，不扫描/隐藏 View，不更改 elevation。候选实现待构建及真机确认该边框来源。
- 用户单项测试确认：开启“圆角岛屿布局”会触发小程序界面返回黑屏；液态玻璃未开启。排查重心转向岛屿独有路径，不再将底栏背景采样作为主因。
- 上述取色候选修正版完整 Zygisk release 构建通过（Kotlin/KSP/R8、双 ABI native），身份检查、ZIP/内部 APK CRC、20 个包内 SHA256 旁车及 native ABI 检查通过。覆盖 `wefuck-zygisk/release/WeFuck-1230-4.03-release.zip`，9,171,320 字节，SHA256 `97a2e583841455034cf813ba897cc2231c42a2540fb4e969ff0b6fd85e501628`。版本号保持 4.03；此前同名文件的校验值不再适用。未刷入手机，尚待开启岛屿后的下拉返回回归。
- 候选修正：`BeautifyConversationList.headerBackgroundColor` 不再对宿主正在使用的标题背景调用 `setBounds(1×1)` / `draw()`。改为只采样 `ConstantState.newDrawable(...).mutate()` 产生的独立副本，并复制 state/level/alpha/colorFilter；无可复制状态的背景（例如关联真实 ActionBarContainer 的代理 Drawable）跳过，沿父视图查找，最终回退微信默认标题底色。避免在 ListView 绑定及小程序返回布局过程中改变真实背景的 bounds、动画或 View callback 状态。该风险修正**尚未证实为黑屏根因，待构建及真机回归**。不同时修改行高、footer 或底栏，以便保留单项验证价值。

- 用户实测 header 去底线无效，按要求完全移除 `removeHeaderDivider` 及调用，不再隐藏标题细线、修改 elevation 或清空宿主 Drawable；此前相关实现/收紧方案记录仅为历史。保留 header 背景取色、圆角岛屿和底栏修改。
- 回滚版 4.03 完整 release 构建及身份、差异、ZIP CRC、包内 SHA256、内部 APK、双 ABI ELF 校验通过。覆盖 `wefuck-zygisk/release/WeFuck-1230-4.03-release.zip`，9,171,291 字节，SHA256：`9a49b0b0c2cfea52b788cc3cdc56cf40030a5404080423d43d9606849f0ecc23`。用户随后确认小程序返回黑屏依旧，不能将 header 去线认定为根因。

### 官网宿主代码分析（尚未确认根因）

### 手机 Play 版与黑屏现场（2026-11-19）

- 重新连接后提取 `/tmp/opencode/wechat8079-play-base.apk`，aapt 确认 8.0.79 / 3182；关键类输出 `/tmp/opencode/wechat8079-analysis/`。该版本 `FrostedContentView` 同样在关闭毛玻璃时正常调用 `super.dispatchDraw`。
- 用户确认黑屏时主进程 PID 18292，Activity resumed、有窗口焦点，输入通道 `NORMAL / responsive=true`，无待处理输入；首页列表、标题及 Compose 底栏均仍在树中。下拉 TaskBarContainer 已回到 `top=-2354 / bottom=268`，watcher 于 13:54:34.862 恢复 dock。不能将“用户感觉无响应”等同于已证实的输入线程死锁。
- `/tmp/opencode/wefuck-black-live-{activity,window,input,surfaces,logcat}.txt` 与 `wefuck-black-live.png` 保存现场。SurfaceFlinger 可见合成层中没有独立的小程序 SurfaceView/全屏遮罩盖住 LauncherUI，窗口层 alpha=1；不排除窗口内部绘制/透明度异常。截图为黑屏，但普通 Activity dump 不包含所有 View 的 alpha/RenderNode 状态，尚不足以定位具体节点。
- 后续继续时手机进程已变为 PID 12177，旧黑屏现场不能当作当前状态；需要新一轮受控对照，不将新进程日志与旧现场混用。
- 明确找到首页线的遗漏来源：Play 版 `ConversationListView.dispatchDraw()` 在 `super.dispatchDraw` 后，以专用 Paint `f228238q` 在 `scrollOffset + I` 处 `canvas.drawLine(0, y, width, y, paint)`；初始化为 FG_3 色和细线宽度。隐藏细小 View、清除 header background/elevation 不会去除这条列表自绘线。另有 AppCompat windowContentOverlay 绘制路径，需要现场位置区分。当前去线已按先前要求回滚，尚未重新添加。
- 下一项隔离实验：只关闭底栏设置的“启用液态玻璃效果”，其余设置不动，重启微信后重试下拉返回。`ViewBackdrop.recordSource()` 在 Compose 绘制中再次 `viewPager.draw(nativeCanvas)`，会遍历含宿主 RenderNode 的整棵页面；这是需验证的绘制状态风险，不是已证实根因。关闭该效果会避开 `drawBackdrop` 的采样执行；仅把模糊半径调到 0 不等价。
- 用户随后明确液态玻璃本来就未启用，仍然黑屏；排除背景采样作为故障的必要条件，不据此改写 ViewBackdrop。下一轮应关闭整个“美化首页底部导航栏”功能并重启，仅保留其他开关，以隔离共用的原生底栏清空/隐藏、宿主毛玻璃抑制和 Compose overlay。不能以关闭液态玻璃代替关闭该功能。最新只读采集时前台为其他应用，不将其当作新的黑屏现场。

### 官网 APK 基线记录

- 2026-11-19 从 `https://weixin.qq.com/` 提取 Android 主下载链接：`https://dldir1v6.qq.com/weixin/android/weixin8080android3220_0x28005032_arm64.apk`。
- APK：8.0.80 / versionCode 3220 / arm64，保存于 `/tmp/opencode/weixin-official-latest.apk`；SHA256 `9d9b6c516e8e07e437c81485fde21fe13ce4f61b37d19e793fff40c71be39c0e`。`apksigner verify --print-certs` 验证通过，Tencent 证书 SHA256 `0fe4ff85c215918396dadc7cd8ce6963339af33d37751a56e54c7206b63a3c7c`。
- 手机日志中的版本为 8.0.79.3182 Google Play 版，**不能将官网 8.0.80 的实现直接视为故障版本的实现**。当前 ADB 无设备，尚未提取安装包；未安装官网包、清除数据或重启手机微信。
- JADX 1.5.6 输出保存在 `/tmp/opencode/wechat8080-analysis/`；毛玻璃类单独保存在 `/tmp/opencode/wechat8080-FrostedContentView.java`。反编译器的复杂方法报错不等同于手机运行异常。
- 官网 `FrostedContentView.dispatchDraw` 在 `frostedEnabled=false` 时清空三个 RenderNode 后直接 `super.dispatchDraw(canvas)`，并不停止绘制子视图；`dispatchTouchEvent` 也不依赖该开关。因此本地旧注释中“禁用毛玻璃必然导致面板黑屏”的解释并未得到官网源码支持，不应当作已证实根因。
- 本地毛玻璃 Hook 的 decor 全树实例名单及主页子树规则仍需核查：其“名单只包含底栏”和“下拉面板绝不在主页子树”均为未经新版实际布局验证的假设。下拉 watcher 自身只修改模块 dock 的透明度、位移和可见性，不直接隐藏宿主内容。
- 当前仅分析与记录，未据此修改运行逻辑，也未生成新的修复 ZIP。后续需对照 8.0.79 Play 包和返回前后的真实 View 树/触摸状态。
- 补查返回回调：官网 `TaskBarAnimController`（`com.tencent.mm.plugin.taskbar.ui.b0`）的底部视图返回动画监听器 `n0` 在 cancel/end 时均清空 listener 并归零 translationY；单纯动画取消不应使该视图永久停留在偏移位置。`ConversationListView.onCloseHeader` 中 `l42.a.Ok(..., false)` 实际仅设置数据上报 `page_is_filter` 标记，不是输入/绘制解锁 API，不能误判为触摸恢复点。

## 上游基线与边界

- 来源：<https://github.com/Ujhhgtg/WeKit>
- 用户选择：以 **dev 最新美化实现为目标，分批移植并编译验证**。
- 本轮固定基线：`af7a994f`（2026-11-14），不是 master 的 `b51532bf`。
- 保留上游版权/许可；源码移植沿用仓库现有许可。
- 保留 WeFuck 包名 `com.smice.wefuck`、Zygisk-only 入口、MMKV 配置及现有主题开关。
- 不为了移植 UI 整体引入上游的新 DexSQL、KvStore、Xposed 入口、Python 或 AI 系统。
- 不执行整仓 cherry-pick，以免覆盖此前尚未提交的重命名与用户改动。

## 第一批：会话岛屿与独立视觉功能

### 已适配的源码

1. **美化对话列表**：基于 `aa267690` 引入、dev 后续修正的圆角岛屿算法。
   - 置顶与普通会话形成独立圆角岛屿；每次读取已绑定模型的 `field_flag`，不逐行查询数据库。
   - 岛屿间距、行复用时的 padding 重置、固定行高补偿、原生背景重写拦截。
   - 可选未读高亮、岛内细分割线、明暗涟漪、底部空白填充颜色。
   - 配色接入本仓 `SeedResolver`，严格遵循“自定义颜色 + 同时对微信生效”开关；不替换现有 MonetEngine。
   - 设置界面改写为本仓 Compose 组件；默认不自动启用此功能。
2. **会话列表绑定服务**：适配本仓 DexKit，协调旧版/MVVM ListView 及上游可选 RecyclerView 绑定路径。
   - 新旧美化功能共同拥有分割线隐藏请求；关闭其中一个不会覆盖另一个的请求。
   - 保留本仓按视图尺寸识别分割线的逻辑，不退回上游固定子索引方案。
   - 缺少可选 RecyclerView 架构时不影响 ListView 路径。
3. **禁用聊天背景压暗**：移植 dev 的已知遮罩识别算法，仅隐藏背景色为 `#99000000` 的 ImageView。
4. **美化组件按下效果**：移植 dev 涟漪背景算法，额外限定为微信自定义视图，保留已有 RippleDrawable；适配深色涟漪。
5. **照片过渡稳定性修复**：上游 `9667ca8b`，在本仓 `ImmersiveChatUi` 的状态栏偏移计算中使用 `getInsetsIgnoringVisibility`，防止全屏照片过渡导致悬浮标题/列表上跳。

### 与上游的有意差异

- 本仓没有 ConversationGrouping / SwipeConversationOperations：不引入分组页签推荐弹窗或侧滑菜单裁剪联动。以后移植这两项时再补齐。
- 不把上游 MonetEngine 的 SurfaceColors 监听 API 塞进旧引擎；当前按绑定时的本仓主题生成并缓存配色。修改主题后可刷新列表或重启微信查看。
- RecyclerView 绑定以宿主类反射获取模型访问器，不混用模块自身 AndroidX 类。

## 后续批次（尚未移植）

### 当前用户优先项：标题栏细线 + 底部导航栏（2026-11-19）

- 暂缓气泡/全局背景/主题/侧面板，相关草稿保存在 `/tmp/opencode/wefuck-deferred-beautify/`，不进入本批 APK。
- 岛屿开启时，对关联的首页标题栏底边进行细线几何识别（不可点击、最多 2dp、至少标题宽度的 2/3、贴底），并清除标题及 AppCompat ActionBarContainer 的 elevation。
- 底栏以本地 `ReplaceNavigationBar` 为基础，适配 dev `NavBarConfig` / `NavBarSession.NativeTab.readIcons` / 会话滚动跟踪算法：
  - 原生 TabIconView 的 `onDraw` 双状态采样；失败回退 Material 图标；默认保留原有图标设置。
  - 可编辑按钮顺序，持久化并实时刷新；**不重排宿主 ViewPager 页面**。
  - 主页、通讯录与发现角标独立开关；贴底/悬浮模式均支持显示或隐藏标签。
  - ListView 会话滚动自动隐藏（默认关闭），保留上游回弹过滤；与现有下拉小程序隐藏合并判定。
  - 图标、按钮顺序、标签、角标、模糊参数可实时更新；悬浮/贴底切换及页面切换动画仍需重启微信。
- **仍未移植**：完整原位拖拽编辑器、原生/隐藏底栏模式、标签禁用与 ViewPager 页集合重建、动态重力高光、整体缩放、RecyclerView 滚动自动隐藏。不能将当前子批次称作完整上游导航栏移植。
- 真机待测：标题细线实际来源；原生图标采样；排序后点击/滑动高亮/液态指示器/发现长按/主页双击；滚动隐藏与下拉面板组合；保存设置后即时刷新。
- 本子批次最终完整 release 构建通过，ZIP CRC、内部 APK、包内 SHA256 和双 ABI ELF 校验通过。
- 最新产物（覆盖同名旧包）：`wefuck-zygisk/release/WeFuck-1230-4.02-release.zip`，9,170,479 字节；SHA256：`14858a9267eeff1ca56ee86735e9cd8e3d8507d4ad1c3c607c14af93f7446f63`。尚未真机验证。
- 后续用户反馈：标题底线仍在。补充清除关联 `ActionBarOverlayLayout` 自身的 Drawable 字段（AppCompat `windowContentOverlay` 是在子视图之后绘制的独立阴影，与 elevation 无关）；细线识别同时支持包裹布局、紧邻标题下边的 sibling。不拦截整个窗口的 draw/dispatchDraw。此次效果仍需真机确认。
- 原生底栏图标模式补充采样 TabIconView 的 Paint 颜色过滤器，标签选中/未选中颜色跟随图标实际颜色；贴底模式按页面滑动插值，悬浮模式跟随已落定页面。非原生图标模式保留既有配色。
- 上述底线/原生标签颜色修正版完整 release 构建通过；ZIP CRC、包内 SHA256、内部 APK 和双 ABI ELF 校验通过。最新同名 ZIP 为 9,170,044 字节，SHA256：`582d8bcfbb37b7ae4840f20c8d69413d3f6438296e5fdd745db80b80e23eb1c2`。待用户真机回归确认。
- 4.03：按用户要求，将悬浮底栏的滚动自动隐藏扩展到通讯录 ListView。监听框架 AbsListView 的滚动通知，限定为已管理 WxViewPager 的逻辑第 1 页且当前处于通讯录，不替换宿主监听器、不影响搜索页或覆盖层列表。首页与通讯录共享方向/回弹过滤逻辑；切换标签清除隐藏状态；首页小程序下拉检测保持独立。RecyclerView 通讯录不在本次支持范围，需真机确认列表布局兼容性。
- 4.03 完整 release 构建通过；ZIP CRC、内部 APK、包内 SHA256 和双 ABI ELF 校验通过。产物 `wefuck-zygisk/release/WeFuck-1230-4.03-release.zip`，9,173,434 字节；SHA256：`0a6b1c096e55826305d71a605d3335bb8e231c7eb1b6383555d36fb667bcd26a`。通讯录自动隐藏尚待真机验证。
- 2026-11-19 下拉小程序返回黑屏排查：实时 logcat 中主进程 PID 10989 持续存活，无对应 fatal；SIGQUIT 线程栈主线程停在 MessageQueue.nativePollOnce，未显示主线程死锁。用户明确现象为返回后黑屏无响应。发现上一版 header 去线会递归扫描 ActionBarOverlayLayout 的整棵内容树，并可按瞬时高度隐藏 ViewGroup，存在过渡动画误伤风险。现限制为标题子树/直接相邻叶子、layoutParams 固定细线高度，禁止隐藏容器；移除祖先全树扫描和未知 Drawable 字段清空。该风险修正尚待真机确认，不能仅凭现有日志认定为黑屏根因。保留 4.03 版本号，重新构建将覆盖同名 ZIP，旧 SHA256 不再适用。

1. **首页与导航栏**：BeautifyHome、原位导航栏编辑器、原生图标、排序、液态玻璃、自动隐藏和小程序最近页联动；保留本仓已验证的下拉面板隐藏策略，逐项比对。
2. **背景与气泡**：全局背景、自定义消息气泡、对话框背景模糊、个人资料卡、首页 FAB 和“我”页项目管理。
3. **主题与侧面板**：Themes、MonetEngine 新配色/Flutter 适配、HomeSidePanel；先梳理资源、隐藏 API 和 DEX 依赖，不能直接覆盖旧引擎。

## 验证

- 用户反馈第一批真机测试无问题（未提供微信版本/设备信息）。随后按反馈调整圆角岛屿外侧与列表底部填充区域：从会话列表关联的微信原生标题栏背景取色，包含 drawable tint/filter，不再使用独立的岛屿页面底色；卡片底色保持不变。此次调整需重新构建并回归测试。
- 第一批完整 release 构建已通过（2026-11-19），包含 KSP、Kotlin/Java、R8、双 ABI native 和 Zygisk ZIP 打包。
- 产物：`wefuck-zygisk/release/WeFuck-1230-4.02-release.zip`（9,160,753 字节）。版本号未递增，与移植前包同名；该路径现已是第一批移植构建。
- ZIP CRC、全部包内 SHA256 旁车文件、内部 APK 完整性及双 ABI ELF 校验通过。
- 本批 ZIP SHA256：`e7833b2aa2f0bf777c672cffccccadbd4fc7fb2a7c616a352df69cc3684b094f`。
- 静态身份检查：`python3 scripts/check_identity.py`。
- 完整构建：`./x zygisk build --apk-release --release`，不直接用 Gradle 打包陈旧 native 库。
- 真机待测：不同微信版本的 ListView/RecyclerView 列表；滚动复用；置顶/取消置顶；已读/未读切换；明暗模式；独立分割线开关组合；背景图片遮罩；全屏照片进入/退出。
- **编译成功不代表 Hook 已真机验证**。移植后的可选功能默认关闭，需由用户按项启用测试。
