【组合包说明】
本压缩包同时包含 KernelSU 模块和 LSPosed 兼容 APK。
首次安装时安装器会自动：
1) 部署 KernelSU 模块到 /data/adb/modules/haotian_airdrop；
2) 通过 pm install 安装兼容 APK；
3) 首次仍需在 LSPosed 中启用模块并勾选作用域。

【安装前提】
1. 小米 15 Pro（haotian），澎湃 HyperOS OS4.0.5.0.XOBCNXM（Android 17），
   内核 6.6.118-android15-8-gf72a02f47f4b-abogki551678766-4k。
2. 已用 KernelSU 取得 root，并安装 LSPosed。
3. 本安装包必须包含按上述内核现编的 4 个内核模块
   （qca_cld3_peach_v2.ko、wonder.ko、xos_wonder_bridge.ko、xos_mhi_fw.ko），
   以及三星 S26 Ultra 的 amss20.bin。缺少时安装器会在改动任何东西之前中止。
   安装器还会比对 2026-11-22 实机采集的原厂驱动/固件指纹（KNOWN_STOCK_*）；
   系统 OTA 改变这些值后会拒绝安装，避免把旧模块装到新系统上。

【使用前验证】
1. 安装并重启后，先打开一次 Wi-Fi。
2. root 下运行：
   sh /data/adb/modules/haotian_airdrop/verify.sh
   会检查机型/profile/内核/校准/XosBridge/LSPosed/小米互传版本。
3. 有 FAIL 先不要用；只有 WARN 可继续，但要按提示处理。

【使用方法】
1. 安装后重启手机。
2. 首次安装：打开 LSPosed 管理器，启用「与iPhone隔空投送」，
   作用域勾选「小米互传」和「系统分享」（默认已推荐），然后再重启一次。
   之后更新本模块不用重新勾选。
3. 接收：短按磁贴开启等待接收，或长按磁贴打开「与Apple设备互传」接收页。
   等待被苹果搜索时，60 秒没有真实传输才会自动关闭；再短按磁贴可立即关闭。
4. 发送：相册/文件分享 -> 选「与iPhone隔空投送」或「与 Apple 设备互传」，直接进入发送页，不再弹投送/接收选择通知；
   发送页可以正常侧滑/按返回键退出；投送发现不会因页面空闲被 MiShare 自动关闭；
   如果 MiShare 空闲时把自己的分享入口禁用了，分享面板里仍有「与iPhone隔空投送」兜底入口，点它会重新启用并进入发送页。
   投送期间不会自动关闭，直到手动关闭磁贴（关闭磁贴会停止 AirDropService、force-stop 小米互传并恢复 Wi-Fi）。
5. 会话期间手机会暂时关闭 Wi-Fi、改用移动数据；关闭磁贴或空闲超时后恢复原厂 Wi-Fi。
6. iPhone 发来的 Live Photo 会自动合成为小米动态照片。

【可能遇到的问题】
- 大文件点发送后，iPhone 可能显示"等待中"30-40 秒，
  小米才弹出接收。这是 iPhone 端的行为，耐心等待即可。
- iPhone 看不到小米：确认「与Apple设备互传」界面开着，
  关掉再打开；仍不行就按下面的办法重置。
- HEIC 格式的 Live Photo 不合成，会收到照片和视频两个文件。
- 系统 OTA 更新后，内核或原厂驱动一变，模块会自动停用，
  KernelSU 里的模块说明会提示原因。等待适配即可，不影响开机。

【掉 Wi-Fi 怎么办】
1. 先关掉「与Apple设备互传」界面，等 10 秒。
2. 仍没有 Wi-Fi：在 KernelSU 管理器 > 模块里，
   点本模块的「操作」按钮（▶），会结束会话并恢复 Wi-Fi。
3. 还不行就直接重启手机。本模块不修改任何分区，
   重启后自动回到原厂 Wi-Fi，不会影响开机。

【停用与卸载】
- 在 KernelSU 里关闭本模块：立即结束会话并隐藏
  「与Apple设备互传」入口，重新打开后恢复。
- 卸载本模块后重启：会一并卸载 LSPosed 兼容模块，
  并清理 /data/local/tmp/xos 下的运行文件。
