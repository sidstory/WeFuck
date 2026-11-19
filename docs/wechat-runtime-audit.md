# 微信运行时可观察面审计

## 范围与限制

- 2026-11-19；基于手机实际安装的微信 8.0.79 / 3182 Play base APK，以及当前 WeFuck 源码。
- 只读静态审查；未修改微信检查结果、未拦截上报、未安装新包。
- Java 字符串命中不等于反模块检测；未覆盖 native 安全组件、动态配置及服务端决策，不能据此承诺不可检测或防封。
- 提取源码在 `/tmp/opencode/wechat8079-security-analysis/`；JADX 部分方法存在控制流恢复警告，应区分明确调用与异常反编译伪代码。

## 已核实的微信代码

### Tinker 崩溃兼容处理

`com.tencent.mm.app.j3.b(Throwable)`：先检查 Tinker 是否已加载，遍历异常 cause 的栈，搜索 `de.robv.android.xposed.XposedBridge` 或 ZTE FrameworkBridge。只有特定 `IllegalAccessError` 及 pre-verified class 错误文本满足条件时才调用 Tinker 清理方法。

这一段是崩溃恢复逻辑，不能据此认定微信在正常启动时主动搜索模块或执行封禁。

### 微信自己的诊断 Hook

`fw0.t0.a()` 的 `#checkHook` 日志属于 SignalHookHandler，配置开启时加载 matrix-signaledhook，读取 maps 定位 libwechatxlog，再配置微信自己的 SignaledHook。它不是看到第三方 Hook 就判定异常的检查。

`nx3.c.run()` 从 maps 中查找 `[stack]` 地址并进行地址范围分类；从当前方法看是内存诊断，不是匹配模块名称。

`com.tencent.mm.feature.performance.l2.run()` 从 maps 收集包含 `com.tencent.mm` 且以 `.so` 结尾的映射文件名，拼入 `loaded so:` 并传给性能记录接口。这说明性能诊断也可能携带额外库名称，但不等于该接口直接作安全判定。方法存在 JADX 循环恢复异常，不依赖异常伪代码推断精确执行次数。

### 服务端触发的客户端检查

`l51.w.hasKey()` 注册 ClientCheckConsistency、ClientCheckHook、ClientCheckGetAppList、ClientCheckGetExtInfo 等系统命令。

`l51.u` 的系统消息处理分支：

- `ClientCheckConsistency`：读取指定路径（或以 `@` 指定宿主 APK 内条目）的文件片段，计算 MD5 与文件长度，连同额外状态字段放入类型 61 的队列项。
- `ClientCheckHook`：调用 `aw3.q.INSTANCE.Hb(false)`，连同 seq、`F6()` 状态及 `bq.p1.a()` 返回值组装类型 62 的队列项。
- `ClientCheckGetAppList`：调用 `aw3.q.INSTANCE.hg()`，组装类型 63 的队列项。
- `ClientCheckGetExtInfo`：调度 `l51.q` 后台任务。

这些调用证实了命令处理和检查结果入队路径；具体采集内容、触发频率、上传成功与服务端用途尚未确定。继续追踪上述接口，不修改/伪造返回值。

进一步解析：`aw3.q` 是服务代理，`Hb`/`F6`/`hg` 均转发到 `kj5.n0.c(aw3.h.class)`。DEX 接口实现表定位到 `com.tencent.mm.plugin.normsg.t`（以及代理 enum 自身）；正提取实现，不能把代理层当作最终检测算法。`bq.p1.a()` 已确认只是网络类型分类（无网络/Wi-Fi/蜂窝子类型），不是额外的模块检测位。`l51.q.run()` 根据 ReportContext、Basic、Cellular 命令字段调用 `ea4.l.INSTANCE.ab(...)`，仍需后续追踪具体扩展信息内容。

### Normsg 实现核实

- `com.tencent.mm.plugin.normsg.t.Hb(boolean)` 直接调用 `WCProbe$Info.o(",", flag)`，后者转发到 `com.tencent.mm.normsg.c.p.ac(String, boolean)`；已确认 ac 是 native 声明。
- `t.F6()` → `WCProbe$Info.q()` → `c.p.ab()`；ab 同样为 native，不能凭布尔类型推断成 root 或模块检测位。
- `LoadNormsgJNIService.onCreate()` 加载 stlport_shared、wechatxlog、wechatnormsg。调用链已到 native 边界，尚未解析 JNI 注册和 native 方法体，不能认定最终实现位置或算法细节。
- **更正应用列表分支的含义**：当前 base APK 的 `t.hg()` 实现直接返回空字符串。虽然有 ClientCheckGetAppList 命令和入队路径，这条具体 Java 实现并未枚举应用。不能用历史接口名证明此版本在这里扫描模块安装状态，也不能据此推断所有其他路径都不查询应用。
- 当前无证据支持直接修改、屏蔽 normsg 检查或上报。后续工程建议限定为日志数据最小化、可选组件按需初始化、载荷与资源生命周期审查及兼容性验证，而不是把检查返回值伪造成正常。

## 模块自身的可观察面

- `wefuck-zygisk/native/src/lifecycle.rs` 将 APK/DEX 复制到宿主 files/mmkv，并创建 InMemoryDexClassLoader。
- ADB 只读检查确认宿主 UID 所有的 `.wefuck-bootstrap.apk`、`.wefuck-bootstrap-classes.dex` 与 `.wefuck-native-arm64-v8a` 存在。权限 0600/0700 限制其他 UID，不阻止微信自身访问；点号文件不代表对宿主不可见。
- `NativeLoader.kt` 从载荷中提取并加载 native 库；内存 DEX 加载不消除落盘载荷、类对象或运行时 Hook 状态。
- `HideModuleFromAppList.kt` 只处理部分 PackageManager 查询；Zygisk-only 且不安装独立 APK 时，需要评估这些框架 Hook 的实际必要性及稳定性，而非盲目扩大拦截。
- `so_hider.rs` 的映射重映射不等价于消除所有加载、内存或 ART 修改痕迹；当前审查不据此追加通用 maps 过滤或检查结果伪造。

## 后续优先级

### 当前设备 maps 实证补充

只读抓取微信主进程 PID 3334 的 `/proc/<pid>/maps`，保存 `/tmp/opencode/wefuck-runtime-maps-audit.txt`。可见：

- `.wefuck-native-arm64-v8a/libandroidx.graphics.path.so (deleted)`；当前 remap 名单只覆盖 dexkit/wefuck_native/mmkv，不能覆盖后来由 UI 依赖加载的所有库。
- `.wefuck-bootstrap.apk (deleted)` 的资源文件映射。
- `files/mmkv/wefuck_prefs` 及 `.crc` 的共享映射。
- 12 条 `/memfd:wk (deleted)` 映射；so_hider.rs 确实使用固定 memfd 名称 wk。该特征本身不独属于本模块，但与其他路径可组合观察。deleted 表示映射的目录项已被移除，不表示映射内容或路径不可见；本轮没有主动删除文件。

这证明当前方案存在进程内可观察特征，不证明微信 normsg 已使用这些特征进行判断或已上报。应用自身通常可读取自己的 maps；本次使用 root 采集只是外部诊断手段，并不意味着宿主必须拥有 root 才能看到自身映射。

源码还表明 ART runtime 会备份并修改 ArtMethod、入口/flags，Java 侧安装 LoadedApk/AppComponentFactory 生命周期 Hook。此类运行时修改不是靠移除 Xposed 类名或重命名载荷就能消除的。未在本轮对微信执行方法完整性检测，也未验证 normsg 是否检查这些目标。

1. 追踪检查接口的真实实现，标注证据与未知项。
2. 评估日志中的路径/身份信息泄露、载荷生命周期及无关进程初始化；以数据最小化、权限正确性和稳定性为目标。
3. 审核过时隐藏功能是否仍有实际用途，避免新增全局查询 Hook 和破坏宿主诊断。
4. 任何代码修改另行确定范围，保留当前已验证的 UI 修正，不以改名或清理文件冒充不可检测。
