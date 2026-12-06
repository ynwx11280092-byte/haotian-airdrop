# 小米 15 Pro 原生 AirDrop（Xiaomi-iPhone_Airdrop隔空投送）

> 先把话说在前面：这是给 **小米 15 Pro（haotian）** 做的一套“iPhone 隔空投送 ↔ 小米互传”移植方案。
> 不是装个 App 就能用的那种，需要 KernelSU/SukiSU root + LSPosed，还要刷一个包含内核模块的 ZIP。
> 别的机型别直接拿去刷，内核模块对不上会直接翻车；想移植看下面的“怎么适配其他机型”。

## 这是个啥

简单说，它把 iPhone 的 AirDrop 协议“接”到小米互传上：

- iPhone 隔空投送能搜到这台小米 15 Pro；
- 小米也能把文件通过“与 Apple 设备互传”发给 iPhone；
- 支持图片、视频、文件，Live Photo 在兼容的小米互传版本上可以合成；
- 控制中心有一个「与iPhone隔空投送」磁贴：
  - **短按**：开启后台接收服务，不打开页面；
  - **长按**：打开小米互传接收页；
  - 关闭：再短按一次磁贴，或 30 秒没有真实传输自动关闭；
  - 注意：小米互传只有接收页在前台时才会完整初始化 AWDL/BLE 广播；
    如果短按后 iPhone 搜不到，长按打开接收页即可稳定发现。
  - 只有你主动打开发送/接收页面时，磁贴才会自动点亮；页面关掉就自动熄灭；
  - 打开后 **30 秒内没有任何真实传输流量**，会自动关闭磁贴、停止接收会话并关掉页面；
  - 手机重启后会强制回到关闭状态，不会自己“开着”。
- 分享面板点「与 Apple 设备互传」时，不再跳走：当前页面会压暗，弹出「投送 / 接收」选择通知，10 秒不操作或按返回自动消失。
- 兼容 HyperIsland：装了 HyperIsland 时，选择通知会改走标准通知，让它转成超级岛。
- App 没有桌面图标，入口就是磁贴、小米互传分享入口和通知。

## 目前适配的机型和系统范围

| 项目 | 当前适配值 |
|---|---|
| 机型 | 小米 15 Pro，型号 `2410DPN6CC`，代号 `haotian` |
| 系统 | 澎湃 HyperOS **OS4.0.4.0.XOBCNXM / OS4.0.5.0.XOBCNXM** |
| Android | Android 17（SDK 37） |
| 内核 | `6.6.118-android15-8-gf72a02f47f4b-abogki551678766-4k` |
| 小米互传 | 5.5.0，versionCode `50500`（兼容列表 50401 / 50500 / 50501） |
| root | KernelSU / SukiSU |
| LSPosed | 需要启用兼容模块，作用域勾选小米互传 + 系统分享 |

**版本范围说明：**

- OS4.0.4.0 和 OS4.0.5.0 都适配过；
- OS4.0.5 更新了原厂 WLAN 驱动，1.8 会自动重新记录校准，不会像旧版那样直接停用；
- 内核必须保持一致；换了内核、换了 WLAN 驱动家族、或者不是 15 Pro，都不能直接套用。

## 当前版本：1.9.1

1.9.1 在 1.9.0 基础上补了同型号设备稳定性：

- 修复 HyperOS 4 双开环境 `uid:10129,1010129` 导致 bridge-supervisor 解析为空、XosBridge 起不来的问题；
- 修复小米互传 5.5.1（50501）分享面板点击「与 Apple 设备互传」时的 `SuperNotCalledException`；
- MiShare 兼容列表增加 50402（5.4.2 系统底包）；
- 新增 `verify.sh` 使用前自检（机型/profile/内核/校准/XosBridge/LSPosed/小米互传版本）；
- 对同型号但不同系统小版本/小米互传版本更宽容。

1.9.0 在 1.8.1 基础上主要补了通用性：

- profile 自动检测：`XOS_PROFILE` → `device/profile` → 当前设备代号对应的 `device/<codename>.env`；
- 没有适配配置时安全停用，不会把 haotian 模块硬套到别的机型；
- 固件文件名/描述、AWDL 频点等改成 profile 配置；
- 补了 Magisk 等安装器可能缺失的权限函数；
- 明确“一个 ZIP 对应一个机型”，内核模块仍然必须按机型编译。

1.8.1 在 1.8 基础上又补了：

- 磁贴只在主动进入接收/发送页时点亮，离开自动熄灭，重启强制关闭；
- 蓝牙耳机播放时前 2 秒搜索速度不变，之后才降低后台查询；
- 搜索速度与蓝牙音频保护做了平衡。

1.8 主要干了这些事：

- 适配 OS4.0.5.0 的 WLAN 驱动变更，OTA 后自动重新校准；
- 修复短按关闭磁贴时误报“小米互传无响应，请授权 root”；
- 长按接收页改成：页面真的进前台、并且接收会话真的启动后才结束；
- 模块版本升到 1.8，之前所有更新都保留在 [CHANGELOG.md](CHANGELOG.md)。

完整的版本记录见 **[CHANGELOG.md](CHANGELOG.md)**，没有删旧版本内容。

## 怎么装

1. 手机打开 Wi-Fi，保持连接；
2. 关闭控制中心磁贴，确保没有正在跑的 AirDrop 会话；
3. 在 SukiSU/KernelSU 里刷入组合 ZIP；
4. 首次安装会在刷入过程中顺带安装 LSPosed 兼容 APK；
5. 打开 LSPosed，启用「与iPhone隔空投送」，作用域勾选：
   - 小米互传；
   - 系统分享/IntentResolver；
6. 重启手机。

刷完后模块管理器里应该显示：

```properties
version=1.9.1
description=[✅ 运行中]
```

如果显示自动停用，先看手机 Wi-Fi 是否打开、有没有 OTA 改驱动，再看 `/data/local/tmp/xos/native/module.log`。

装好后建议先跑一次使用前自检：

```sh
su -c 'sh /data/adb/modules/haotian_airdrop/verify.sh'
```

它会检查机型/profile/内核/校准/XosBridge/LSPosed/小米互传版本，有 FAIL 先别用。

## 怎么用

### 接收（iPhone → 小米）

- 控制中心短按磁贴，看到「与iPhone隔空投送已开启」；
- 让 iPhone 搜这台小米（隔空投送建议设为“所有人，10 分钟”）；
- 接收页也可以长按磁贴打开。

### 发送（小米 → iPhone）

- 在相册/文件管理器分享；
- 选「与 Apple 设备互传」；
- 当前页面压暗，顶部弹出选择通知；
- 点「投送」，进入设备选择，选 iPhone。

### 通知

- 通知只显示：数量 · 文件名 · 文件类型；
- 「投送 / 接收」两个按钮；
- 10 秒不操作或按返回，压暗层和通知消失；
- 装了 HyperIsland 的话，会自动换成它认识的“标准通知”，由 HyperIsland 转成超级岛。

## 出问题先看这里

### 模块显示自动停用

最常见原因：

1. **系统 OTA 改了原厂 WLAN 驱动/固件**：1.8 会自动重新校准；旧版会停用；
2. **Wi-Fi 没打开**：原厂驱动没加载，安装器/开机服务找不到驱动；
3. **内核变了**：不在支持列表，模块会主动停用，等适配。

### 开了 HyperIsland 后通知不悬浮

HyperIsland 只处理它白名单里的“标准通知”。在 HyperIsland 里把「与iPhone隔空投送」加进白名单，渠道选 `haotian_choice_std`，模板选“超级岛 + 焦点通知”。

### 长按没打开接收页

1.8 会先广播，再 root 检查当前前台页面；没打开就拉起接收页，并主动启动接收会话。失败会提示“打开接收页失败”。如果还不行，基本就是 root 没给 App 或小米互传被冻结。

### 搜索慢

AirDrop 发现受 iPhone 广播时机影响很大。建议顺序：

1. 小米端先打开接收页/磁贴；
2. iPhone 把隔空投送关一次再开；
3. 等 1–3 秒。

### 蓝牙耳机音质差 / 卡顿

有可能，但**只会在 AirDrop 正在工作的时候**出现，模块闲置时不会碰蓝牙。

原因有两层：

1. **硬件共存**：WLAN 和蓝牙在同一个无线芯片/天线上，AirDrop 的 5GHz 80MHz 大流量发射会挤占蓝牙，属于硬件层面的共存干扰；
2. **软件负载**：AirDrop 接收时的 BLE 扫描、后台 mDNS 查询和唤醒锁，可能和蓝牙音频抢 CPU/空口。

1.8 已加入“蓝牙音频保护”，但**前 2 秒的搜索速度完全不变**：

- 检测到 A2DP/HFP/LE Audio 正在输出时；
- 前 2 秒仍然按 60ms/200ms 满速查询，扇出保持 10 次/秒，磁贴唤醒锁保持 60 秒；
- 2 秒后才把后台 mDNS 查询放慢到 1s/5s、扇出降到 4 次/秒、线程优先级降回 DEFAULT；
- 这样刚打开页面时 iPhone 发现速度不受影响，只是长时间挂着后台接收时降低对蓝牙音频的干扰；
- **不会关闭 AirDrop、不改变传输路径**，所以收发功能仍然正常。

如果戴着耳机时还是明显卡顿，说明主要是硬件共存，不是软件能完全消掉的。可以：

- 听歌时把磁贴关掉，需要传文件时再开；
- 或者接受 AirDrop 传输时蓝牙音质短时下降。

小米互传自己的 BLE 扫描无法在保证功能的前提下关闭，所以这部分只能降低后台额外负载。

## 源码和仓库说明

- 仓库保留**完整源代码**：KernelSU 模块脚本、运行时、LSPosed 兼容模块 Java 源码、设备配置、构建/打包工具、文档；
- 不包含：三星闭源固件 `amss20.bin`、小米 ROM/驱动、小米互传 APK、预编译内核模块、上游 release 二进制；
- 这些需要按 [BUILD-MODULES.md](BUILD-MODULES.md)、[PORTING.md](PORTING.md) 和 `firmware/README.md` 自行准备/编译；
- 历史更新内容都保留在 [CHANGELOG.md](CHANGELOG.md)，没有覆盖旧记录。

## 怎么适配其他机型

先说结论：**不是改个机型名字就行**。这套东西依赖“同 WLAN 芯片家族 + 能拿到对应内核源码 + 能重新编译驱动”。

大致流程：

1. **认芯片**：确认目标机的 WLAN 是不是同一条路线（这台 15 Pro 是 `peach` / FastConnect 7900 家族）。芯片家族不同，后面的驱动补丁思路就不一样。
2. **抓现场**：用 `tools/preflight.sh` 在目标机 root 下跑一次，采集内核、内核配置、原厂 `.ko`、固件、PCI、小米互传版本。
3. **建 profile**：复制 `device/_template.env` 成 `device/<你的代号>.env`，填内核串、驱动名/路径候选、固件路径、PCI、小米互传 versionCode。
4. **编内核模块**：用目标机真实内核源码和 `.config`，按 [BUILD-MODULES.md](BUILD-MODULES.md) 编 `qca_cld3_*`、`wonder.ko`、`xos_wonder_bridge.ko`、`xos_mhi_fw.ko`。注意 `CONFIG_MODVERSIONS` 的符号 CRC 必须对得上。
5. **移植补丁**：把上游 pandora/houji 的 PT/PASSTHRU、MHI、wonder 补丁往前/往后移植到目标内核；驱动改名、结构体偏移、导出符号都要按目标机重新核对。
6. **改环境**：在 `device/<profile>.env` 里更新 `EXPECTED_KERNEL`、`KERNEL_ACCEPT`、`KNOWN_STOCK_*`、驱动/固件候选、`XOS_PROFILE`。
7. **打包测试**：用 `node tools/package.mjs --profile <你的代号> ...` 打包；先验证安装器、校准、回滚，再测双向发送/接收。
8. **加兼容**：如果小米互传 versionCode 不在 `MISHARE_VC_SUPPORTED`，先加进去，再测 Hook；混淆类名变了要补 `Hook.java` 的候选表。

更细的移植记录、踩坑和命令都在 **[PORTING.md](PORTING.md)**，各字段清单见 **[device/README.md](device/README.md)**。

> 重要：**通用的是 profile 框架，不是内核模块。** 不同机型的内核/驱动/WLAN 芯片不同，必须各自编译、各自打包；一个 ZIP 只对应一个机型。

## 目录

```
haotian-airdrop/
├── device/                 # 机型配置；haotian.env 是 15 Pro，_template.env 给新机型
├── module/                 # KernelSU 模块：安装器/开机服务/操作按钮/卸载
├── runtime/                # radio.sh 切无线电 + bridge-supervisor.sh
├── compat/                 # LSPosed 兼容模块源码 + 构建脚本
├── driver/                 # 内核模块源码/补丁
├── firmware/               # S26U amss20.bin 获取脚本（BYOB）
├── tools/                  # 打包、校验、采集、上游二进制获取
├── build/                  # Linux 内核模块构建脚本 + Dockerfile
├── upstream/               # 自己放上游运行时二进制（不提交）
└── dist/                   # 构建产物（不提交）
```

## 许可与免责

- 基于 [AdenXie/pandora-airdrop](https://github.com/AdenXie/pandora-airdrop) 移植，许可见 [LICENSE](LICENSE) 和 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)；
- 替换 WLAN 驱动/固件有风险，虽然不写系统分区、重启会恢复，但请理解原理后再用；
- 本项目与小米、苹果、三星、高通无关。
