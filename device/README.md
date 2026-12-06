# 机型 profile 怎么加 / 能通用到什么程度

先说结论：**这个模块不是一个 ZIP 全机型通刷。**

iPhone 隔空投送这套东西依赖三样和机型强绑定的东西：

1. 和你手机**内核精确匹配**的 `qca_cld3_*`、`wonder.ko`、`xos_wonder_bridge.ko`、`xos_mhi_fw.ko`；
2. 和机型/ROM 对应的原厂 WLAN 驱动、固件、PCI 节点；
3. 和小米互传版本匹配的 LSPosed Hook。

所以通用性是“框架通用、按机型打包”，不是“内核模块通用”。不同机型必须各自编模块、各自打包。

## 框架已经做掉的通用化

- `module/common.sh` 会按以下顺序自动选择 profile：
  1. 环境变量 `XOS_PROFILE`；
  2. 包里的 `device/profile`；
  3. 当前设备代号对应的 `device/<codename>.env`；
  4. 都没有 → 进入安全模式，模块显示“当前机型没有适配配置”，不会硬刷。
- 机型名、内核、驱动候选、固件路径、固件文件名、AWDL 信道/频点、路由表、VHT profile、MiShare 版本都从 `device/<profile>.env` 读取。
- 安装器补了 Magisk/其它 root 管理器可能缺失的 `set_perm` / `set_perm_recursive`。
- 不支持的机型会明确 abort/停用，不会把 haotian 的 `.ko` 套上去。

## 新机型适配流程

1. 复制模板：

   ```sh
   cp device/_template.env device/<codename>.env
   ```

2. 用 `tools/preflight.sh` 在目标机上跑一次，采集：
   - `ro.product.device`；
   - HyperOS/build/SDK；
   - `uname -r`；
   - 原厂 WLAN 驱动名/路径、`amss*.bin` 固件路径、PCI 电源节点；
   - 原厂 `.ko` 的 vermagic、build-id、符号 CRC；
   - 小米互传 versionCode、是否有 LSPosed。

3. 填 `device/<codename>.env`：`PROFILE_ID`、`DEVICE_CODENAME`、`EXPECTED_KERNEL`、`KERNEL_ACCEPT`、驱动/固件候选、`AWDL_CHANNEL`/`AWDL_FREQ`、`FW_FILE_NAME`、`FW_DESC`、`XOS_PROFILE`、`MISHARE_VC_SUPPORTED`。

4. 用目标机真实内核源码和 `.config` 重编 5 个内核模块，放进 `build/out/kernel-modules/`（或按 `BUILD-MODULES.md` 的目录约定）。

5. 准备目标固件/运行时文件，按 `tools/package.mjs --profile <codename>` 打包：

   ```sh
   node tools/package.mjs --profile <codename> \
     --inputs build/out --upstream upstream \
     --firmware <target-wlan-firmware> \
     --compat compat/dist/Haotian-XOS-Compat.apk
   ```

6. 安装、验证、回滚。第一次上机先测：
   - 模块能加载；
   - Wi-Fi 能恢复；
   - 双端能互相发现；
   - 大文件传输不崩。

## 什么情况下“改个配置”就能用？

只有一种：**另一台机器和 haotian 的 WLAN 芯片/内核模块 ABI/固件路径完全一致**，只是机身型号或 ROM 小版本不同。这种情况下改 profile 的机型串、build 前缀、原厂指纹，再重新打包即可。

如果内核版本不同、WLAN 芯片家族不同（比如不是 `peach`/FastConnect 7900 这条路）、或者内核没有对应源码/符号表，就不是改配置能解决的，必须重新移植驱动和内核模块。

## 想让我适配某台具体机器

把下面这些发我，我可以直接给它建 profile、检查能不能复用现有模块：

```text
机型/市场名：
codename（ro.product.device）：
HyperOS / Android / SDK：
内核 uname -r：
WLAN 驱动名/路径：
原厂固件路径：
root 管理器（KernelSU/SukiSU/Magisk/Apatch）：
LSPosed 版本：
小米互传 versionCode：
```
