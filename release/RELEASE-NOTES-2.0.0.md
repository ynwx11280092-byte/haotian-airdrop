## 2.0.0

改动：
- 分享面板「与 Apple 设备互传」直接进发送页，去掉投送/接收选择通知和压暗层，只保留 MiShare 传输通知。
- 投送中拦截发送页 finish/finishAfterTransition，自动关闭不生效；关闭磁贴才结束 MiShare/AirDrop 进程。
- 等待被搜索的接收模式改为 60 秒无传输自动关闭。
- 关闭磁贴 root 停止 MiShareService/AirDropService、force-stop 小米互传、结束无线电并恢复 Wi-Fi。
- mDNS 查询 30/60/100/180ms 阶梯，QU 单播每拍发，扇出 50/s；唤醒锁 30 分钟。
- TCP 缓冲 32MB、limit_output 4MB、BBR+fq；OWLY 合并 50µs。

实测：
- 分享面板直接打开发送页，无选择通知。
- 投送中页面 finish 被拦截；发送发现保持到关闭磁贴。
- 关闭磁贴后无小米互传进程、无 xos0、sys.xos.exclusive=0。
- BLE 扫描本身已是 LOW_LATENCY；Hook 确认并保持。
- 已刷入 2.0.0 模块并重启：模块显示 2.0.0，verify.sh FAIL=0 WARN=0，runtime/radio.sh 已包含 32MB TCP 缓冲、4MB limit_output、BBR+fq。
- 修复打包时 CRLF 导致 payload 校验失败、以及旧校准时间被反复加引号的问题。
- 未连接 iPhone 做实际搜索/传输速率对比。

完整记录见 CHANGELOG.md。
