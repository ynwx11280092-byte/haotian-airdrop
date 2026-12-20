## 1.9.5

修复：
- MiShare 未运行时短按磁贴无法开启：root 改用 start-foreground-service，Hook 在 MiShareService.onStartCommand 登记启动/唤醒锁/30 秒空闲监控。
- 控制中心一次点击下发两次导致刚开就关：磁贴加 800ms 去抖。
- 搜索阶段唤醒锁被 mDNS 等待循环提前释放。
- 小米互传 50502 兼容。
- 旧 calibration.env 时间戳没有引号，source 时报 09:10:08: not found。
- verify.sh 固件路径、binder 服务名误报（实际是 IDomesticXOsComm）。
- 加 36 秒空闲 Alarm 兜底，避免 MiShare 先退出时磁贴残留开启。

实测：
- 关闭状态：MiShare 进程无、xos0 无、sys.xos.exclusive=0、磁贴关闭。
- 开启状态：MiShareService/AirDropService 启动，xos0 就绪，mDNS 查询运行。
- 30 秒无传输自动关闭，磁贴清理为关闭。
- verify.sh 输出 FAIL=0 WARN=0。

完整记录见 CHANGELOG.md。
