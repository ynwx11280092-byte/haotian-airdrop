# 更新日志

只记录修复过的问题和原因，不再按功能迭代展开。

## v2.0.2 - 2026-12-26

- 修复小米搜不到 Apple 设备：mDNS 自建查询未设置组播 TTL/HOPS，默认 1 不符合 mDNS 的 255 要求，被 iPhone 丢弃；现显式设为 255。
- 修复发送页侧边返回不可用：用户主动返回（返回键、侧滑、predictive back）放行 finish；MiShare 空闲自动 finish 仍被拦截。

只记录修复过的问题和原因，不再按功能迭代展开。

## v2.0.1 - 2026-12-26

- 修复分享面板找不到发送入口：MiShare 空闲时把 `AirDropShareTrampolineActivity` 禁用，导致「与Apple设备互传」消失。
- 新增分享面板入口「与iPhone隔空投送」（ShareSendActivity），MiShare 入口被禁用时仍可直接投送，并用 root 重新启用 trampoline。
- Hook 拦截 MiShare 禁用 trampoline 的操作；MiShare 进程启动、mdns 会话启动时自动重新启用；开机服务也执行一次 pm enable。

只记录修复过的问题和原因，不再按功能迭代展开。

## v2.0.0 - 2026-12-25

- 去掉「投送/接收」选择通知和压暗层：分享面板点「与 Apple 设备互传」直接进 MiShare 发送页；仅保留 MiShare 传输过程通知。
- 修复主动投送被自动关闭的问题：发送页 finish/finishAfterTransition 在投送模式中被拦截，发送发现持续到用户关闭磁贴。
- 修复关闭磁贴不能结束全部 AirDrop 进程的问题：root 停止 MiShareService/AirDropService、force-stop 小米互传、结束无线电并恢复 Wi-Fi。
- 等待被搜索的接收模式改为 60 秒无传输才自动关闭（原 30 秒）。
- 搜索提速：mDNS 30/60/100/180ms 阶梯，QU 单播每个节拍发送，扇出 50 次/秒、重复抑制 400ms，唤醒锁 30 分钟。
- 传输提速：TCP 缓冲 32MB、limit_output 4MB、BBR+fq；保持 Wi-Fi 省电关闭、txqueuelen 4000、OWLY 合并 50µs。
- 修复打包校验：runtime 脚本按 LF 计算 hash，避免 Windows CRLF 导致 installation.sha256 校验失败。
- 修复旧校准时间被反复加引号的问题：normalize 改成幂等，安装后校准恢复为单层引号。
- 修复 build.ps1 在 Windows PowerShell 5.1 下被 javac stderr 中断的问题。
- 移除不再使用的 ChoiceDimActivity、ChoiceReceiver、FocusNotifier、AirDropActionActivity、PendingShare、AirDropNotifier、HyperIslandCompat、WarmupReceiver。

只记录修复过的问题和原因，不再按功能迭代展开。

## v1.9.5 - 2026-12-20

- 修复 MiShare 未运行时短按磁贴无法开启的问题：root 改用 `start-foreground-service`，Hook 在 `MiShareService.onStartCommand` 统一登记 AirDrop 启动、唤醒锁和 30 秒空闲监控。
- 修复一次点击被控制中心下发两次导致刚开就关的问题：磁贴加 800ms 去抖。
- 修复发现阶段唤醒锁被 mDNS 等待循环提前释放的问题。
- 兼容小米互传 50502。
- 修复旧 `calibration.env` 时间戳未加引号导致 `09:10:08: not found` 的问题；读取前自动补引号。
- 修复 `verify.sh` 固件路径、binder 服务名误报；binder 实际注册名是 `IDomesticXOsComm`。
- 自动关闭后加 36 秒空闲 Alarm 兜底（`PageStateReceiver` + `AlarmManager`），MiShare 先退出时也能把磁贴熄灭。
- 实测关闭状态：无 MiShare 进程、无 xos0、`sys.xos.exclusive=0`；开启后进入会话，30 秒无传输自动关闭并清理磁贴。

只记录修复过的问题和原因，不再按功能迭代展开。

## v1.9.2 - 2026-12-20

- 修复蓝牙耳机连接后搜索明显变慢：旧逻辑 2 秒后把 mDNS 查询降到 1–5 秒一次、扇出降到 4 次/秒。现在取消降速，前 2 秒 40ms、2–5 秒 80ms、5–15 秒 150ms、之后 250ms，扇出上限 30 次/秒。
- 修复缓存过 iPhone 地址后仍等组播轮询的问题：每个节拍都向缓存地址发 QU 单播。
- 修复页面打开瞬间发现节奏没有立刻重置的问题：页面 resume 立即触发 burst。
- 修复搜索阶段 CPU 容易休眠的问题：搜索期间持有 10 分钟唤醒锁，关闭或 30 秒空闲自动释放。
- 修复 MiShare BLE 扫描/广播使用均衡间隔导致发现慢的问题：扫描强制 LOW_LATENCY + aggressive，广播强制 LOW_LATENCY、高功率、100ms 间隔；Hook 失败时保持原生行为。
- 修复 radio 合并延迟偏高的问题：`OWLY_COALESCE_US` 250 → 50。
- 开关关闭后 MiShare 停止广播，这些策略不产生后台任务。

只记录修复过的问题和原因，不再按功能迭代展开。

## v1.9.1 - 2026-12-07

- 修复 XosBridge 起不来：HyperOS 4 双开环境会返回 `uid:10129,1010129`，旧代码只匹配行尾单个数字，解析为空后 supervisor 每 60 秒退出。现在按 `cmd package list -U`、`dumpsys package userId=`、应用数据目录所有者三级解析。
- 修复分享面板点击「与 Apple 设备互传」崩溃：旧代码在 trampoline 的 `onCreate` 前直接 finish 并跳过原方法，MiShare 5.5.1 上抛 `SuperNotCalledException`。现在先执行原生命周期，再在 after 钩子里关闭。
- 修复小米互传 50402 被判定为不支持：兼容列表补到 50401/50402/50500/50501。
- 新增 `verify.sh` 使用前检查，覆盖机型、profile、内核、校准、UID、supervisor、XosBridge、LSPosed 和小米互传版本。

## v1.9.0 - 2026-12-07

- 修复换机型时可能把 haotian 的 profile 和内核模块硬套上去的问题：增加 profile 自动检测，找不到当前机型配置时安全停用。
- 修复不同机型固件文件名、AWDL 频点写死的问题，改为 profile 配置。
- 修复部分 root 管理器缺少 `set_perm` / `set_perm_recursive` 时安装失败的问题。

## v1.8.1 - 2026-12-02

- 修复没有主动使用 AirDrop 时磁贴自己亮、离开页面不灭的问题：磁贴改为跟随接收/发送页面生命周期，重启后强制关闭。
- 修复打开页面 30 秒没有传输时仍保持接收会话的问题：按 xos0 字节数判断，无真实流量自动关闭磁贴、会话和页面。
- 修复蓝牙耳机播放时打开页面搜索变慢的问题：前 2 秒保持满速发现，之后才降低后台查询频率。

## v1.8 - 2026-12-01

- 修复 OS4.0.5 OTA 后原厂 WLAN 驱动变化导致模块直接停用的问题：同内核 OTA 改为自动重新校准。
- 修复短按关闭磁贴误报“小米互传无响应、请授权 root”：不再用 `am` 退出码判断，改为读取固定成功标记。
- 修复长按接收页偶尔打不开、会话没真正启动的问题：同时匹配 `topResumedActivity` 和 `ResumedActivity`，确认页面在前台后再结束。
- 修复磁贴莫名自动开启的问题：页面生命周期驱动，并清理开机状态。

## v1.55 - 2026-11-25

- 修复 QS 磁贴全彩图标被系统着色异常的问题，改为透明背景单色图案。
- 修复分享面板「与 Apple 设备互传」跳转生硬的问题，增加压暗层和投送/接收选择通知。
- 修复 HyperIsland 下选择通知不显示的问题，增加标准通知渠道兼容。
- 兼容 OS4.0.4.0 和 OS4.0.5.0 的驱动/固件差异。

## v1.0.5 - 2026-11-23

- 修复首次安装时模块和兼容 APK 需要分别手动安装的问题，改为一个组合 ZIP。
- 修复小米互传版本不匹配时 Hook 直接失效的问题，增加版本白名单和基础 Hook 回退。

## v1.0.0 - 2026-11-22

- 完成小米 15 Pro 上 iPhone 隔空投送接收和发送的首次可用版本。
