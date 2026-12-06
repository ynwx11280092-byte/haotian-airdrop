# 更新日志

## v1.9.1 — 2026-12-07

**模块版本：`1.9.1`，versionCode `19001`**

面向“同型号但系统/小米互传版本不同的 15 Pro”的稳定性修复。

- 修复 bridge-supervisor 的 uid 解析：
  - HyperOS 4 / 双开可能输出 `uid:10129,1010129`；
  - 旧正则锚定行尾，解析为空，supervisor 每 60 秒 exit 1，XosBridge 永远起不来；
  - 新逻辑三级兜底：`cmd package list -U` → `dumpsys package userId=` → `/data/user/0/<pkg>` 所有者；
- 修复分享面板「与 Apple 设备互传」在 MiShare 5.5.1 上的 `SuperNotCalledException`：
  - 不再用 `setResult(null)` 跳过原 `onCreate`；
  - 先让原生命周期正常执行，再在 after 钩子里立即 finish；
- 支持小米互传 50402（5.4.2 系统底包），兼容列表为 50401/50402/50500/50501；
- 新增 `module/verify.sh` 使用前自检：
  - 机型/profile/内核/SDK；
  - 校准、原厂驱动/固件；
  - uid 解析、supervisor、XosBridge、binder 服务；
  - LSPosed、兼容 APK、小米互传版本、wonder 状态；
- 安装器会把 `verify.sh` 放到模块目录并设置可执行；
- 保留 1.9.0 的 profile 自动检测、未适配机型安全停用、通用固件/频点配置。

## v1.9.0 — 2026-12-07

**模块版本：`1.9.0`，versionCode `19000`**

这版主要做“框架通用化”，不是把 haotian 内核模块变成全机型通用。

- profile 自动选择：
  - `XOS_PROFILE`；
  - 包内 `device/profile`；
  - 当前 `ro.product.device` 对应的 `device/<codename>.env`；
  - 都没有则安全停用，不再硬套默认机型；
- 未适配机型安装/开机时明确提示，不加载任何未知内核模块；
- 固件文件名（`FW_FILE_NAME`）、固件描述（`FW_DESC`）、AWDL 频点（`AWDL_FREQ`）改为 profile 配置；
- 安装器兼容 Magisk 等可能缺少 `set_perm` / `set_perm_recursive` 的环境；
- 新增 `device/README.md`，写清新机型 profile、内核模块、固件和打包流程；
- 保留 haotian 1.8.1 的全部功能：短按服务/长按接收页、30 秒无传输自动关闭、蓝牙音频保护、搜索速度保护。

## v1.8.1 — 2026-12-02

**模块版本：`1.8.1`，versionCode `18001`**

- 磁贴操作按需求调整：
  - 短按：开启后台接收服务，不打开页面；
  - 长按：打开接收页；
  - 实测后台服务路径下 `receive AWDL pre-start` 可能返回 `SERVICE_UNAVAILABLE`；
    需要稳定被苹果发现时，长按进入接收页；
  - 30 秒没有真实传输自动关闭磁贴/接收服务；
- 磁贴改为页面驱动：
  - 只有主动进入小米互传接收/发送页面才点亮；
  - 离开页面自动熄灭；
  - 重启强制关闭；
  - 页面进程被杀时，打开控制中心会用会话状态兜底熄灭；
- 蓝牙音频保护增加搜索速度保护：
  - 耳机播放时，前 2 秒仍保持满速 mDNS 查询和 60 秒唤醒锁；
  - 2 秒后才降低后台查询/扇出，避免一开始搜 iPhone 变慢；
- 打开接收/发送页面后 30 秒内没有真实传输流量：
  - 自动关闭磁贴；
  - 停止 AirDrop 接收会话；
  - 关闭接收/发送页面；
  - 用 xos0 的 tx/rx 字节数判断，mDNS 小包不会误触发，真正传文件会重置 30 秒计时；
- 重新打包 1.8.1 组合包。

这份日志按版本倒序记录，旧内容不删。中间有一些同版本号下的测试构建，也在这里归到对应版本里。

## v1.8 — 2026-12-01

**模块版本：`1.8`，versionCode `18000`**

这版主要是为了 OS4.0.5 和磁贴/长按稳定性。

### 适配 OS4.0.5 OTA

- 目标系统从 OS4.0.4.0 更新到 **OS4.0.5.0.XOBCNXM**；
- 原厂 WLAN 驱动文件在 OTA 后变了：
  - 驱动 SHA：`86d56305…94d197` → `c7eecbb8…09f4d`；
  - build-id：`ece9daf2…62f80` → `3a3a5f71…f809f`；
  - 原厂 amss 固件未变。
- 旧逻辑检测到驱动哈希变化会直接“自动停用”，这是之前的保护机制；
- 1.8 改成：
  - 同机型、同内核、同 SDK 的 OTA：安装器刷新校准后继续，不再直接中止；
  - 开机服务发现校准不一致但内核仍匹配时：自动重新写校准，不再永久停用；
  - `device/haotian.env` 的 `KNOWN_STOCK_*` 更新为 OS4.0.5 实机值；
  - `EXPECTED_BUILD_PREFIX` 更新为 `OS4.0.5.0.XOBCNXM`。

### 短按关闭磁贴：修复误报 root

- 旧代码用 `am startservice` 的退出码判断 root 是否成功；
- 小米互传 service 即使执行了也可能返回非 0，导致误报「小米互传无响应，请在 KernelSU 中允许本应用 root」；
- 改为 root 命令输出固定标记 `HAOTIAN_ROOT_OK`，只要读到标记就算 root 执行成功，不再看 `am` 的退出码。

### 长按接收页：保证页面真的打开并启动会话

- 旧 Activity 发完广播立刻 `finish()`，延迟 1.2 秒 root 兜底，但没有检查页面是否真的在前台；
- 并且这个 ROM 的 `dumpsys activity` 只有 `ResumedActivity`，旧判断只找 `topResumedActivity`，永远匹配失败；
- 1.8 改成：
  - 长按 Activity 保持存活，先广播，再 root 检查；
  - 同时匹配 `topResumedActivity` 和 `ResumedActivity`；
  - 页面没开就拉起 `MiShareAirDropSettingActivity`；
  - 然后再补发 `AIRDROP_FORCE_START_RECEIVE`，确保接收会话真的起来；
  - 确认页面在前台后才结束 Activity；
  - Activity 加透明主题，避免闪白；
  - 失败时明确提示「打开接收页失败，请重试或检查 root 授权」。

### 磁贴不再“自己开”

- 磁贴状态改为由小米互传接收/发送页面的生命周期驱动：
  - 主动进入接收页/发送页 → 点亮；
  - 离开页面 → 熄灭；
  - 页面进程被杀、收不到暂停广播时，打开控制中心会检查会话状态并强制熄灭；
- 新增开机广播：重启后清掉“磁贴开启”状态，不会开机自动点亮；
- 保留短按手动开关后台接收的能力；
- 解决“没主动用 AirDrop，磁贴却总莫名自动开”的问题。

### 蓝牙音频保护

- 新增蓝牙音频检测（A2DP / HFP-SCO / LE Audio 输出设备）；
- 检测到耳机正在播放时：
  - **前 2 秒保持满速发现**（60ms/200ms、扇出 10 次/秒、唤醒锁 60 秒）；
  - 2 秒之后才降速到 1s/5s、扇出 4 次/秒、线程优先级 DEFAULT；
  - 这样打开页面时搜 iPhone 的速度不变，只有长时间后台接收时降低蓝牙干扰；
- 不关闭 AirDrop、不改变传输路径，收发功能保持正常；
- 注意：WLAN/蓝牙硬件共存造成的音质下降无法靠软件完全消除，只能降低 AirDrop 后台额外负载。

### 其他

- 模块版本升到 1.8；
- 清理上一次调试用的临时诊断入口；
- 保留之前所有版本的功能和优化。

## v1.55 — 2026-11-25 ~ 2026-11-29

**模块版本：`1.55`，versionCode `15500`**

这一版是功能堆得最多的一版，下面按模块记录。

### 模块与组合包

- 模块改名为 **Xiaomi-iPhone_Airdrop隔空投送**；
- 版本定为 1.55；
- 组合 ZIP：一个包同时包含 KernelSU 模块 + LSPosed 兼容 APK；
- 安装器会自动：
  - 部署模块；
  - `pm install` 兼容 APK；
  - 首次仍需要在 LSPosed 里手动启用作用域。

### 磁贴

- 短按开关后台静默接收；
- 短按 Toast：「与iPhone隔空投送已开启 / 已关闭」；
- 长按打开接收页；
- 无桌面图标；
- 磁贴图标迭代多次：
  - 最初用 MiShare 蓝色方块矢量；
  - 发现 QS 对全彩图标着色异常，改成单色白色 AirDrop 图案；
  - 后来按用户截图重绘：中心圆点 + 三圈同心弧 + 下方留缺口；
  - 最终只保留透明背景白色图案，由系统着色；
- 清理旧图标资源，只保留 `ic_airdrop_mishare` 和 `ic_airdrop_tile_pattern`。

### 通知与交互

- 选择通知改成 **MIUI 焦点通知**；
- 通知内容只显示：**数量 · 文件名 · 文件类型**；
- 「投送 / 接收」按钮用 PendingIntent 指向无界面中转 Activity；
- 点击分享面板「与 Apple 设备互传」时：
  - 不跳小米互传页面；
  - 当前页面压暗；
  - 弹出选择通知；
  - 选择后压暗层消失；
  - 10 秒不操作或按返回自动消失，同时取消通知；
- 修复第二次分享仍发送第一张图片/旧文件：
  - 每次分享使用新的 PendingIntent requestCode；
  - 新增 `PendingShare` 保存最新分享内容；
  - 焦点通知 action key 每次唯一；
  - 打开新分享页前取消残留的 `AirDropShareDialogActivity`；
  - 发新通知前不再无脑 cancel 旧通知，避免焦点通知注册状态丢失。

### HyperIsland 兼容

- 检测到 HyperIsland 安装时，选择通知改走标准高优先级通知（渠道 `haotian_choice_std`），让 HyperIsland 转成超级岛；
- 没有 HyperIsland 时仍走 MIUI 焦点通知；
- 原来 HyperIsland 会跳过带 `miui.focus.param` 的焦点通知，所以会出现“不悬浮、只在通知中心”的问题。

### 设备发现与传输

- mDNS 主动查询：
  - 前 800ms 每 60ms 一次；
  - 3 秒内每 200ms；
  - 之后每 1 秒；
- 开启接收、打开发送页时立即触发查询爆发；
- 700ms 后再补一次，覆盖 XOS/BLE/AWDL 刚启动的窗口；
- 缓存上一次 iPhone 的 mDNS 地址，下次优先发 QU 单播；
- 开启磁贴后持有 60 秒 CPU 唤醒锁，加快搜索建立；
- 磁贴广播增加重发，避免小米互传冷启动丢广播；
- 无线侧：
  - `VHT80 2SS MCS9 SGI` 最高稳定档；
  - 关闭 `wonder0/xos0` 省电；
  - `txqueuelen=4000`；
  - TCP 收发缓冲 16MB；
  - `tcp_slow_start_after_idle=0`、MTU 探测、BBR（内核支持时）；
  - `OWLY_COALESCE_US=250`。

### 清理

- 删除 BLE 靠近检测相关代码和权限；
- 删除旧自定义选择卡片和旧通知 RemoteViews；
- 删除 `TranscodeTest.java`；
- 删除旧图标资源；
- 合并通知渠道，只保留 `haotian_choice_std`；
- 首次弹出选择通知时自动删除旧渠道 `haotian_proximity_focus`、`haotian_choice_focus_v2`。

## v1.0.5 — 2026-11-23

**模块版本：`v1.0.5`，versionCode `10005`**

- 把 pandora-airdrop 移植到小米 15 Pro 的第一个可用稳定版；
- 5 个内核模块全部按 haotian 的 6.6.118 内核重新编译；
- 修复 Wi-Fi 状态伪装、5GHz STA handoff、小米互传版本门控；
- MiShare 进程内 mDNS 主动查询 + 单播响应扇出；
- 缓存上一次 iPhone 的 mDNS 源地址，下次发 QU 单播；
- 组合包安装方式：KernelSU 模块 + LSPosed APK；
- 文档补全。

## v1.0.0 — 2026-11-22 ~ 2026-11-23

- 初始移植工程；
- 设备参数采集：内核、驱动、固件、PCI、小米互传版本；
- 驱动/bridge/MHI 模块从 pandora 6.12 移植到 haotian 6.6；
- 打通 iPhone ↔ 小米双向发现和传输；
- 验证 Wi-Fi 恢复/回滚正常。
