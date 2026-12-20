#!/system/bin/sh
# ============================================================================
# 使用前运行验证（只读，不启动/停止 AirDrop 会话）
#
# 用法（root）：
#   sh /data/adb/modules/haotian_airdrop/verify.sh
#
# 目的：确认机型/profile/内核/校准/XosBridge/LSPosed/小米互传版本都匹配，
# 避免“装上了但其实没工作”，尤其是同型号但系统小版本/小米互传版本不同的机器。
# ============================================================================
MODDIR=${0%/*}
. "$MODDIR/common.sh"

[ "$(id -u)" = 0 ] || { echo "请用 root 运行"; exit 2; }

FAIL=0
WARN=0
ok()   { echo "  [OK]   $*"; }
warn() { echo "  [WARN] $*"; WARN=$((WARN + 1)); }
bad()  { echo "  [FAIL] $*"; FAIL=$((FAIL + 1)); }

echo "===== Xiaomi-iPhone_Airdrop 运行前检查 ====="
echo "设备: $(getprop ro.product.device) / $(getprop ro.product.marketname)"
echo "系统: $(getprop ro.mi.os.version.incremental) / SDK $(getprop ro.build.version.sdk)"
echo "内核: $(uname -r)"
echo "模块: $(grep '^version=' "$MODDIR/module.prop" 2>/dev/null | cut -d= -f2)"
echo ""

echo "--- profile / 机型 ---"
if [ "${PROFILE_MISSING:-0}" = 1 ]; then
  bad "当前机型没有 device/<codename>.env（profile missing）"
else
  ok "profile=$PROFILE_ID"
  if device_is_expected; then
    ok "机型匹配: $DEVICE_NAME ($DEVICE_CODENAME)"
  else
    bad "机型不匹配: 当前 $(getprop ro.product.device)，profile 是 $DEVICE_CODENAME"
  fi
  if kernel_is_allowed; then
    ok "内核在允许列表: $(uname -r)"
  else
    bad "内核不在允许列表: $(uname -r)，期望 $EXPECTED_KERNEL"
  fi
  if [ "$(getprop ro.build.version.sdk)" = "$EXPECTED_SDK" ]; then
    ok "SDK=$EXPECTED_SDK"
  else
    bad "SDK 不匹配: 当前 $(getprop ro.build.version.sdk)，profile 是 $EXPECTED_SDK"
  fi
fi

echo ""
echo "--- 校准 / 原厂状态 ---"
if [ ! -f "$CALIBRATION" ]; then
  bad "缺少设备校准文件: $CALIBRATION"
else
  if verify_calibration; then
    ok "校准一致: driver=$DRIVER fw=$AMSS"
  else
    bad "校准不一致: $CAL_ERR"
  fi
fi
if detect_all; then
  ok "原厂驱动/固件/PCI 探测成功"
  [ "$DRIVER_LOADED" = 1 ] && ok "原厂 WLAN 驱动已加载" || warn "原厂 WLAN 驱动未加载（先打开一次 Wi-Fi）"
else
  warn "原厂驱动/固件/PCI 未完整探测到（先打开 Wi-Fi）"
fi

echo ""
echo "--- 运行时文件 / profile 配置 ---"
for f in "$RUNTIME_DIR/radio.sh" "$RUNTIME_DIR/bridge-supervisor.sh" "$RUNTIME_DIR/owly-xosd" "$RUNTIME_DIR/wonder-init"; do
  if [ -x "$f" ]; then ok "存在且可执行: ${f##*/}"; else bad "缺失/不可执行: $f"; fi
done
[ -f "$DEVICE_CONF" ] && ok "device.conf 存在" || bad "device.conf 缺失"
FWREL=${S26U_FW_REL:-firmware/s26u-amss20.bin}
FWBASE=${FWREL##*/}
if [ -f "$MODDIR/payload/$FWREL" ] || [ -f "$MODDIR/payload/firmware/$FWBASE" ] || \
   [ -f "$RUNTIME_DIR/$FWREL" ] || [ -f "$RUNTIME_DIR/firmware/$FWBASE" ]; then
  ok "内置固件存在: $FWBASE"
else
  warn "内置固件未找到（首次启动可能失败）"
fi

echo ""
echo "--- XosBridge / supervisor ---"
read_uid() {
  line=$(cmd package list packages -U "$MISHARE_PKG" 2>/dev/null | grep -m1 "package:$MISHARE_PKG" || true)
  u=$(printf '%s\n' "$line" | sed -n 's/.*uid:\([0-9][0-9]*\).*/\1/p' | head -n 1)
  [ -n "$u" ] || u=$(dumpsys package "$MISHARE_PKG" 2>/dev/null | sed -n 's/.*userId=\([0-9][0-9]*\).*/\1/p' | head -n 1)
  case "$u" in ''|*[!0-9]*) u= ;; esac
  printf '%s' "$u"
}
UID_MISHARE=$(read_uid)
[ -n "$UID_MISHARE" ] && ok "小米互传 uid 解析: $UID_MISHARE" || bad "小米互传 uid 解析为空（双开/多用户格式可能未匹配）"
SUP=$(pid_from "$NATIVE_DIR/supervisor.pid" "bridge-supervisor" || true)
BR=$(pid_from "$NATIVE_DIR/bridge.pid" "XosBridge" || true)
[ -n "$SUP" ] && ok "supervisor 存活: pid $SUP" || warn "supervisor 未运行（重启后/未解锁时可能尚未启动）"
[ -n "$BR" ] && ok "XosBridge 存活: pid $BR" || warn "XosBridge 未运行（接收/发送链路不可用）"
if service list 2>/dev/null | grep -q 'IDomesticXOsComm'; then
  ok "binder 服务 IDomesticXOsComm 已注册"
else
  warn "binder 服务 IDomesticXOsComm 未注册"
fi

echo ""
echo "--- LSPosed / 小米互传 ---"
if [ -d /data/adb/modules/zygisk_lsposed ] || [ -d /data/adb/lspd ]; then
  ok "LSPosed 已安装"
else
  bad "LSPosed 未安装"
fi
if pm path org.haotian.xoscompat >/dev/null 2>&1; then
  ok "兼容 APK 已安装: org.haotian.xoscompat"
else
  bad "兼容 APK 未安装"
fi
VC=$(mishare_version_code)
if [ -n "$VC" ] && mishare_version_supported "$VC"; then
  ok "小米互传 versionCode=$VC 在支持列表 ($MISHARE_VC_SUPPORTED)"
else
  warn "小米互传 versionCode=${VC:-?} 不在支持列表 ($MISHARE_VC_SUPPORTED)，Live Photo 等高级 Hook 会跳过"
fi
[ "$(cat /proc/sys/net/wonder/wonder_enable 2>/dev/null)" = 1 ] && ok "wonder_enable=1" || warn "wonder_enable != 1（可能尚未进入 AirDrop 会话）"

echo ""
echo "--- 当前会话（开关关闭时应为 0/无 xos0/无 MiShare）---"
echo "  sys.xos.exclusive=$(getprop sys.xos.exclusive 2>/dev/null)"
echo "  xos0=$([ -e /sys/class/net/xos0 ] && echo yes || echo no)"
echo "  MiShare进程=$([ -n "$(pidof com.miui.mishare.connectivity 2>/dev/null)" ] && echo running || echo stopped)"

echo ""
echo "===== 结果: FAIL=$FAIL WARN=$WARN ====="
if [ "$FAIL" -gt 0 ]; then
  echo "有硬性失败项，先不要使用 AirDrop；按上面 FAIL 处理。"
  exit 1
fi
echo "没有硬性失败项。接收/发送前建议长按磁贴打开接收页，确认界面能正常进入。"
exit 0
