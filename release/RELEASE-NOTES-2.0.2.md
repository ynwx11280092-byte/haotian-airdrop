## 2.0.2

修复：
- 小米搜不到 Apple 设备：mDNS 组播查询 TTL/HOPS 默认 1，iPhone 的 mDNSResponder 会丢弃；现在设为 255。
- 发送页侧边返回/返回键无效：保留对 MiShare 自动 finish 的拦截，用户主动返回放行。

实测：
- mDNS 探测日志出现 `mDNS multicast TTL/HOPS set to 255`。
- 发送页按返回键后，日志出现 `allow send page finishAfterTransition for user back`，页面随后正常关闭。
- 尚未在 iPhone 在线状态下确认搜索列表结果，需要 iPhone AirDrop 设为「所有人」且亮屏测试。

完整记录见 CHANGELOG.md。

