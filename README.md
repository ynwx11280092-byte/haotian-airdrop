# 小米 15 Pro 原生 AirDrop（Xiaomi-iPhone_Airdrop隔空投送）

在小米 15 Pro（`haotian`）上把 iPhone 隔空投送接到小米互传。需要 KernelSU/SukiSU root 和 LSPosed，刷的是带内核模块的 ZIP，不是单独装一个 App。

## 支持范围

| 项目 | 适配值 |
|---|---|
| 机型 | 小米 15 Pro，型号 2410DPN6CC，代号 haotian |
| 系统 | HyperOS OS4.0.4.0.XOBCNXM / OS4.0.5.0.XOBCNXM |
| Android | 17（SDK 37） |
| 内核 | 6.6.118-android15-8-gf72a02f47f4b-abogki551678766-4k |
| 小米互传 | 50401 / 50402 / 50500 / 50501 / 50502 |
| root | KernelSU / SukiSU；Magisk 安装兼容 |
| LSPosed | 作用域勾选小米互传、系统分享 |

同型号但系统小版本或小米互传版本不同，可以先用 1.9.1 的 profile 和自检脚本确认。换机型不能直接刷，内核模块必须按目标机重新编。

## 安装

1. 打开 Wi-Fi，确认没有正在运行的 AirDrop 会话。
2. 在 KernelSU/SukiSU 里刷入 `release/Xiaomi-iPhone_Airdrop-2.0.2-combined.zip`。
3. 打开 LSPosed，启用「与iPhone隔空投送」，作用域勾选小米互传和系统分享。
4. 重启手机。
5. 安装后先跑一次检查：

```sh
su -c 'sh /data/adb/modules/haotian_airdrop/verify.sh'
```

有 FAIL 先不要用；WARN 按提示处理。

## 使用

- 控制中心磁贴短按：开启后台接收服务，不打开页面。
- 长按磁贴：打开小米互传接收页。页面在前台时苹果发现最稳定。
- 再短按一次关闭；等待被搜索时 60 秒没有真实文件传输自动关闭；主动投送时不自动关闭，直到手动关闭磁贴。
- 分享面板选「与 Apple 设备互传」：直接进入 MiShare 发送页，不再弹投送/接收选择通知。
- 传输过程通知由 MiShare 自己显示；本模块不再额外弹选择通知。

## 2.0.2 搜索与返回修复

- 修复小米搜不到 Apple：自建 mDNS 查询没设组播 TTL/HOPS，默认 1 会被 iPhone 的 mDNSResponder 丢弃；现在设为 255。
- 修复发送页侧边返回无效：保留对 MiShare 空闲自动 `finishAfterTransition` 的拦截，但用户主动返回（返回键/侧滑/predictive back）会放行；实测返回后发送页正常关闭。
- 保留关闭磁贴才结束 AirDrop 进程的逻辑。

## 2.0.1 恢复分享入口

- MiShare 空闲时会把 `AirDropShareTrampolineActivity` 禁用，导致分享面板里看不到「与Apple设备互传」入口。
- 新增分享面板兜底入口「与iPhone隔空投送」（`ShareSendActivity`）：即使 MiShare 入口被禁用也能直接投送；点它时用 root 重新启用 MiShare trampoline。
- Hook 拦截 MiShare 对 `AirDropShareTrampolineActivity` 的禁用操作，并在 MiShare 进程启动后自动重新启用。
- 开机服务也会执行一次 `pm enable` 恢复入口。

## 2.0.0 投送/接收流程与速度

- 分享面板点「与 Apple 设备互传」现在直接进 MiShare 发送页，不再压暗、不再弹「投送/接收」选择通知；只保留 MiShare 自己的传输过程通知。
- 主动投送期间不自动关闭：MiShare 发送页自己的 finish/finishAfterTransition 会被拦截，发送发现保持运行；直到用户关闭磁贴，root 强制停止 MiShare、停止 AirDropService、结束无线电并恢复 Wi-Fi。
- 等待被苹果搜索的接收模式：60 秒没有真实传输流量才自动关闭（原来 30 秒）；关闭磁贴立即结束全部 AirDrop 进程。
- 搜索提速：mDNS 前 3 秒 30ms 一次、3–10 秒 60ms、10–30 秒 100ms、之后 180ms；缓存到 iPhone 后每个节拍发 QU 单播；响应扇出上限 50 次/秒、重复抑制 400ms；搜索唤醒锁延长到 30 分钟。
- 传输提速：TCP 收发缓冲 16MB → 32MB，`tcp_limit_output_bytes` 4MB，BBR + fq；继续关闭 Wi-Fi 省电、txqueuelen 4000、OWLY 合并延迟 50µs。
- 清理旧的 ChoiceDimActivity/ChoiceReceiver/FocusNotifier/AirDropActionActivity/WarmupReceiver；不再启动 App 预热。

## 1.9.5 开关与验证修复

- 短按磁贴冷启动：MiShare 未运行时，root 改用 `start-foreground-service` 拉起 MiShareService，不再被后台限制拦掉；Hook 在 `MiShareService.onStartCommand` 登记 AirDrop 启动、唤醒锁和空闲监控。
- 修复控制中心一次点击下发两次导致“刚开就关”：增加 800ms 点击去抖。
- 搜索阶段唤醒锁启动后不再被 mDNS 等待循环提前释放。
- 兼容小米互传 50502。
- 修复旧校准文件时间戳没加引号导致 `09:10:08: not found`。
- 修复 `verify.sh` 两个误报：固件路径按 `S26U_FW_REL` 检查；binder 服务按实际名称 `IDomesticXOsComm` 检查。
- 自动关闭/会话停止后清理磁贴状态；另加 36 秒空闲 Alarm 兜底，防止 MiShare 先退时磁贴残留开启；关闭状态实测：无 MiShare 进程、无 xos0、`sys.xos.exclusive=0`。XosBridge/supervisor 是常驻的 root binder（让小米互传能申请无线电），不持有无线电、不做发现，属于基础通道，不是 AirDrop 服务。

## 1.9.2 搜索提速

这一版只针对“开着时候搜得慢”，关闭开关后 MiShare 停止广播，不增加后台耗电。

- 蓝牙耳机连接时不再降速：去掉 2 秒后降到 1s/5s 的逻辑，前 2 秒每 40ms 查询一次，2–5 秒 80ms，5–15 秒 150ms，之后 250ms；响应扇出上限 10 次/秒提高到 30 次/秒。
- 缓存到 iPhone 地址后，每个节拍都向它发 QU 单播查询，不等组播轮询。
- 搜索阶段持有 10 分钟 CPU 唤醒锁；页面恢复时立刻重置发现节奏。
- MiShare 的 BLE 扫描强制 LOW_LATENCY、aggressive match、reportDelay=0；BLE 广播强制 LOW_LATENCY、高功率、100ms 间隔；原平台的回调、PHY、可连接等参数保留，Hook 失败时退回原生逻辑。
- radio 的 `OWLY_COALESCE_US` 从 250 降到 50，减少发现包和传输包的处理延迟。
- 蓝牙耳机音质在 AirDrop 工作期间仍可能受 WLAN/蓝牙共存影响；关闭开关后服务停止，不持续占用。

## 1.9.1 修复内容

- bridge-supervisor 解析小米互传 UID 失败：HyperOS 4 双开环境会返回 `uid:10129,1010129`，旧正则按行尾单数字匹配，结果为空，supervisor 每 60 秒退出，XosBridge 一直起不来。现在改为三级解析：`cmd package list -U`、`dumpsys package userId=`、应用数据目录所有者。
- 分享面板点击「与 Apple 设备互传」崩溃：旧代码在 trampoline 的 `onCreate` 前直接 `finish()` 并跳过原方法，MiShare 5.5.1 上抛 `SuperNotCalledException`。现在先让原生命周期执行完，再在 after 钩子里关闭。
- 小米互传 50402（5.4.2 系统底包）不在兼容列表，补进 50401/50402/50500/50501。
- 新增 `verify.sh`，使用前检查机型、profile、内核、校准、UID 解析、supervisor、XosBridge、LSPosed 和小米互传版本。

## 常见问题

- 模块显示自动停用：先看 Wi-Fi 是否打开、系统 OTA 是否改了原厂 WLAN 驱动、内核是否还在支持列表。日志在 `/data/local/tmp/xos/native/module.log`。
- 短按后台服务后 iPhone 搜不到：后台路径下 AWDL 可能返回 `SERVICE_UNAVAILABLE`，长按磁贴打开接收页再搜。
- 长按没打开接收页：检查 App 的 root 授权、小米互传是否被冻结。
- 蓝牙耳机音质下降：AirDrop 工作时 WLAN 和蓝牙共用射频，属于硬件共存；1.9.2 优先保证搜索速度，不再因蓝牙音频降速，关闭开关后服务停止。
- 装了 HyperChanger 等其他 hook 模块：不要让多个模块同时 hook 小米互传，尤其不要再叠加 trampoline 钩子。

## 文件

- 组合包：`release/Xiaomi-iPhone_Airdrop-2.0.2-combined.zip`
- 单独 APK：`release/Haotian-XOS-Compat.apk`
- 校验：`release/SHA256SUMS`
- 完整更新记录：`CHANGELOG.md`

## 源码和移植

仓库保留模块脚本、运行时、LSPosed 兼容模块 Java 源码、设备配置和打包工具。内核模块、三星固件、小米 ROM/驱动和小米互传 APK 不包含在内，需要按 `BUILD-MODULES.md`、`PORTING.md`、`firmware/README.md` 自行准备。

profile 框架支持多机型，但一个 ZIP 只对应一个机型。内核模块、原厂驱动、固件和符号 CRC 必须匹配；没有对应源码和内核配置时，改机型名没有用。具体字段见 `device/README.md`。

## 许可

基于 [AdenXie/pandora-airdrop](https://github.com/AdenXie/pandora-airdrop) 移植。许可见 `LICENSE` 和 `THIRD_PARTY_NOTICES.md`。替换无线电驱动和固件有风险，本项目不修改系统分区，重启后会恢复原厂状态。
