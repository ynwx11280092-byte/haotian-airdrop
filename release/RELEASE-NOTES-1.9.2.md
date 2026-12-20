## 1.9.2

- 修复蓝牙耳机连接后搜索变慢：取消 2 秒后的降速，mDNS 查询改为前 2 秒 40ms、2–5 秒 80ms、5–15 秒 150ms、之后 250ms，响应扇出上限提高到 30 次/秒。
- 缓存到 iPhone 地址后每个节拍都发 QU 单播。
- 页面恢复时立即重置发现节奏，搜索期间持有 10 分钟唤醒锁。
- MiShare BLE 扫描强制 LOW_LATENCY/aggressive，BLE 广播强制 LOW_LATENCY、高功率、100ms 间隔；失败时保持原生行为。
- radio 合并延迟 `OWLY_COALESCE_US` 从 250 降到 50。
- 关闭开关后 MiShare 停止广播，不产生后台任务。

完整记录见 CHANGELOG.md。
