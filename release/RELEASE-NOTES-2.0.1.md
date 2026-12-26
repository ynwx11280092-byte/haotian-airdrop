## 2.0.1

修复：
- MiShare 空闲时禁用 AirDropShareTrampolineActivity，导致分享面板没有发送入口。
- 新增分享面板兜底入口「与iPhone隔空投送」（ShareSendActivity）：点它时 root 重新启用 MiShare trampoline 并直接打开 AirDropShareDialogActivity。
- Hook 拦截 MiShare 禁用 trampoline；MiShare 进程/mDNS 会话启动时自动重新启用；开机服务也执行 pm enable。

实测：
- 在 MiShare trampoline 被禁用状态下，从「与iPhone隔空投送」进入，成功重新启用并打开 AirDropShareDialogActivity。
- 分享面板查询 SEND 能解析到 org.haotian.xoscompat/.ShareSendActivity。
- 发送模式仍受 finish 拦截保护；关闭磁贴仍 force-stop MiShare/AirDropService 并结束无线电。

完整记录见 CHANGELOG.md。
