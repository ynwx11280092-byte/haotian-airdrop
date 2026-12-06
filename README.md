# 小米 15 Pro 原生 AirDrop（Xiaomi-iPhone_Airdrop隔空投送）

在小米 15 Pro（`haotian`）上把 iPhone 隔空投送接到小米互传。需要 KernelSU/SukiSU root 和 LSPosed，刷的是带内核模块的 ZIP，不是单独装一个 App。

## 支持范围

| 项目 | 适配值 |
|---|---|
| 机型 | 小米 15 Pro，型号 2410DPN6CC，代号 haotian |
| 系统 | HyperOS OS4.0.4.0.XOBCNXM / OS4.0.5.0.XOBCNXM |
| Android | 17（SDK 37） |
| 内核 | 6.6.118-android15-8-gf72a02f47f4b-abogki551678766-4k |
| 小米互传 | 50401 / 50402 / 50500 / 50501 |
| root | KernelSU / SukiSU；Magisk 安装兼容 |
| LSPosed | 作用域勾选小米互传、系统分享 |

同型号但系统小版本或小米互传版本不同，可以先用 1.9.1 的 profile 和自检脚本确认。换机型不能直接刷，内核模块必须按目标机重新编。

## 安装

1. 打开 Wi-Fi，确认没有正在运行的 AirDrop 会话。
2. 在 KernelSU/SukiSU 里刷入 `release/Xiaomi-iPhone_Airdrop-1.9.1-combined.zip`。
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
- 再短按一次关闭；30 秒没有真实文件传输也会自动关闭。
- 分享面板选「与 Apple 设备互传」：当前页面压暗并弹出选择通知，点「投送」或「接收」。
- 兼容 HyperIsland：开启后选择通知会走标准通知，由 HyperIsland 转成超级岛。

## 1.9.1 修复内容

- bridge-supervisor 解析小米互传 UID 失败：HyperOS 4 双开环境会返回 `uid:10129,1010129`，旧正则按行尾单数字匹配，结果为空，supervisor 每 60 秒退出，XosBridge 一直起不来。现在改为三级解析：`cmd package list -U`、`dumpsys package userId=`、应用数据目录所有者。
- 分享面板点击「与 Apple 设备互传」崩溃：旧代码在 trampoline 的 `onCreate` 前直接 `finish()` 并跳过原方法，MiShare 5.5.1 上抛 `SuperNotCalledException`。现在先让原生命周期执行完，再在 after 钩子里关闭。
- 小米互传 50402（5.4.2 系统底包）不在兼容列表，补进 50401/50402/50500/50501。
- 新增 `verify.sh`，使用前检查机型、profile、内核、校准、UID 解析、supervisor、XosBridge、LSPosed 和小米互传版本。

## 常见问题

- 模块显示自动停用：先看 Wi-Fi 是否打开、系统 OTA 是否改了原厂 WLAN 驱动、内核是否还在支持列表。日志在 `/data/local/tmp/xos/native/module.log`。
- 短按后台服务后 iPhone 搜不到：后台路径下 AWDL 可能返回 `SERVICE_UNAVAILABLE`，长按磁贴打开接收页再搜。
- 长按没打开接收页：检查 App 的 root 授权、小米互传是否被冻结。
- 蓝牙耳机音质下降：AirDrop 工作时 WLAN 和蓝牙共用射频，属于硬件共存；模块只降低后台查询负载，不会关闭 AirDrop。
- 装了 HyperChanger 等其他 hook 模块：不要让多个模块同时 hook 小米互传，尤其不要再叠加 trampoline 钩子。

## 文件

- 组合包：`release/Xiaomi-iPhone_Airdrop-1.9.1-combined.zip`
- 单独 APK：`release/Haotian-XOS-Compat.apk`
- 校验：`release/SHA256SUMS`
- 完整更新记录：`CHANGELOG.md`

## 源码和移植

仓库保留模块脚本、运行时、LSPosed 兼容模块 Java 源码、设备配置和打包工具。内核模块、三星固件、小米 ROM/驱动和小米互传 APK 不包含在内，需要按 `BUILD-MODULES.md`、`PORTING.md`、`firmware/README.md` 自行准备。

profile 框架支持多机型，但一个 ZIP 只对应一个机型。内核模块、原厂驱动、固件和符号 CRC 必须匹配；没有对应源码和内核配置时，改机型名没有用。具体字段见 `device/README.md`。

## 许可

基于 [AdenXie/pandora-airdrop](https://github.com/AdenXie/pandora-airdrop) 移植。许可见 `LICENSE` 和 `THIRD_PARTY_NOTICES.md`。替换无线电驱动和固件有风险，本项目不修改系统分区，重启后会恢复原厂状态。
