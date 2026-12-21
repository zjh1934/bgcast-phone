#!/usr/bin/env bash
# 在没有 Android SDK / 真机的环境里，验证 协议 与 中继逻辑。需要 root（会创建假的 /system/bin/app_process 等）、python3、JDK(或带 jdk.compiler 模块的 JRE)。
# 用法： sudo bash dev-tools/run-tests.sh [bgcast-phone 目录(默认本仓库)] [bgcast-tv 目录(可选，给了才跑电视端相关测试)]
set -uo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
PHONE="$(cd "${1:-$HERE/..}" && pwd)"; TV="${2:-}"; [ -n "$TV" ] && TV="$(cd "$TV" && pwd)"
PH="$PHONE/app/src/main/java"; TVJ="$TV/app/src/main/java"
if command -v javac >/dev/null 2>&1; then JAVAC="javac"; else JAVAC="java -m jdk.compiler/com.sun.tools.javac.Main"; fi
JC="$JAVAC -encoding UTF-8 -Xlint:-options"
J="java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8"

W=/tmp/harness; rm -rf "$W" /tmp/fakelocal; mkdir -p "$W" /system/bin /data/local/tmp /usr/local/bin
cp -r "$HERE/harness/." "$W/"
# 假的 shell 命令：app_process(=假 scrcpy 服务端)、input、dumpsys(前台应用)、wm、settings
printf '#!/bin/sh\nexec python3 %s/fake_scrcpy.py "$@"\n' "$W" > /system/bin/app_process
printf '#!/bin/sh\necho "input $@" >> %s/input.log\n' "$W" > /usr/local/bin/input
cat > /usr/local/bin/dumpsys <<'EOT'
#!/bin/sh
FG=$(cat /tmp/harness/fg 2>/dev/null || echo com.example.video)
case "$1" in
  activity)
    [ -f /tmp/harness/fg-broken ] && exit 0      # 模拟「activity 的输出格式变了」，逼中继走 dumpsys window 兜底
    echo "  Display #0 (activities from top to bottom):"
    echo "    topResumedActivity=ActivityRecord{1a2b3c u0 $FG/.MainActivity t12}"
    echo "    mResumedActivity: ActivityRecord{1a2b3c u0 $FG/.MainActivity t12}" ;;
  window)
    echo "  mCurrentFocus=Window{4d5e6f u0 $FG/$FG.MainActivity}"
    echo "  mFocusedApp=ActivityRecord{1a2b3c u0 $FG/.MainActivity t12}" ;;
esac
EOT
printf '#!/bin/sh\necho "wm $@" >> %s/wm.log\n' "$W" > /usr/local/bin/wm
cat > /usr/local/bin/settings <<'EOT'
#!/bin/sh
echo "settings $@" >> /tmp/harness/wm.log
case "$*" in
  "get system accelerometer_rotation") echo 1 ;;
  "get system user_rotation") echo 0 ;;
esac
EOT
chmod +x /system/bin/app_process /usr/local/bin/input /usr/local/bin/dumpsys /usr/local/bin/wm /usr/local/bin/settings

B=/tmp/bgcast-build; rm -rf "$B"; mkdir -p "$B/s1" "$B/s2" "$B/aidl"
python3 "$HERE/gen_aidl_stubs.py" "$PHONE/app/src/main/aidl/com/bgcast/phone" "$B/aidl" || exit 1
cp -r "$HERE/stubs/." "$B/s1/"; cp -r "$B/aidl/." "$B/s1/"; cp -r "$W/src/." "$B/s1/"                       # 中继测试：可运行的桩
cp -r "$HERE/stubs/." "$B/s2/"; cp -r "$B/aidl/." "$B/s2/"; cp -r "$W/src/." "$B/s2/"; cp -r "$W/src2/." "$B/s2/"  # 集成测试：再加 Intent

fail=0
step() { echo; echo "######## $1"; }
clean() { (pkill -f "[f]ake_scrcpy" 2>/dev/null; true); rm -f "$W"/ctl.log "$W"/args.log "$W"/input.log "$W"/wm.log; rm -rf /tmp/fakelocal; }
run() { # run <类名> <模式> <额外环境...>
  local cls=$1 mode=$2; shift 2; clean; echo "--- $cls $mode"
  env "$@" FAKE_SECONDS=100 timeout 200 $J -cp "$B/o-relay" "$cls" "$mode" 2>&1 | grep -E "FAIL|ALL PASSED|FAILED" || fail=1
}

step "0. 编译检查（对着 Android/Shizuku 接口桩，AIDL 桩由 .aidl 自动生成）"
$JC -source 8 -target 8 -d "$B/o-ph" $(find "$HERE/stubs" "$B/aidl" -name '*.java') $(find "$PH" -name '*.java') || fail=1
if [ -n "$TV" ]; then $JC -source 8 -target 8 -d "$B/o-tv" $(find "$HERE/stubs" -name '*.java') $(find "$TVJ" -name '*.java') || fail=1; fi

step "1. 手机中继（假 scrcpy + 假电视）"
$JC -d "$B/o-relay" $(find "$B/s1" -name '*.java') $(find "$PH" -name '*.java') "$W/test/com/bgcast/phone/RelayHarness.java" "$W/test/com/bgcast/phone/RelayHarness2.java" || fail=1
run com.bgcast.phone.RelayHarness normal X=1
run com.bgcast.phone.RelayHarness badpin X=1
run com.bgcast.phone.RelayHarness tvdrop X=1
run com.bgcast.phone.RelayHarness normal FAKE_FAIL_FULL=1     # 首轮完整参数被拒 → 自动改用精简参数
run com.bgcast.phone.RelayHarness2 mirror X=1                 # 镜像 + 只投所选应用(暂停/继续) + 手势 + 横竖屏
run com.bgcast.phone.RelayHarness2 mirrorB X=1                # activity 输出取不到 → 用 dumpsys window 兜底，暂停/继续照常
run com.bgcast.phone.RelayHarness2 virtual2 X=1               # 后台虚拟屏：手势 + 横竖屏
run com.bgcast.phone.RelayHarness2 unreliable X=1             # 前台检测不可靠 → 自动放弃限制

if [ -n "$TV" ]; then
  step "2. 单元：H.264 配置拆分 / 字节工具"
  $JC -d "$B/o-csd" $(find "$B/s2" -name '*.java') $(find "$TVJ" -name '*.java') "$W/test/com/bgcast/tv/CsdTest.java" || fail=1
  $J -cp "$B/o-csd" com.bgcast.tv.CsdTest | grep -E "FAIL|ALL PASSED|FAILED" || fail=1
  step "3. 集成：真实中继 ↔ 真实电视端核心"
  $JC -d "$B/o-int" $(find "$B/s2" -name '*.java') $(find "$PH" -name '*.java') $(find "$TVJ" -name '*.java') "$W/test/com/bgcast/tv/IntegrationHarness.java" || fail=1
  clean; FAKE_SECONDS=180 timeout 260 $J -cp "$B/o-int" com.bgcast.tv.IntegrationHarness 2>&1 | grep -E "FAIL|ALL PASSED|FAILED" || fail=1
fi
clean
echo; [ $fail -eq 0 ] && echo "=== 全部通过 ===" || echo "=== 有失败项，往上翻 FAIL ==="
exit $fail
