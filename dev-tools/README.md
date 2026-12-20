# 开发测试工具（不会打进 APK）

在没有 Android SDK / 真机的环境里，验证**协议与中继逻辑**，改完代码先跑一遍：

```
sudo bash dev-tools/run-tests.sh . ../bgcast-tv     # 第二个参数(电视端目录)可省略，省略则不跑电视端相关测试
```

| 内容 | 作用 |
|---|---|
| `stubs/` | Android / Shizuku 接口桩，仅做**类型检查**（编译过 = 没有语法/类型/受检异常错误） |
| `gen_aidl_stubs.py` | 从 `app/src/main/aidl/*.aidl` 自动生成 AIDL 接口桩，和真实接口永远一致 |
| `harness/fake_scrcpy.py` | 按 scrcpy 4.0 协议文档写的**假服务端**（反向连接；会话包/配置包/关键帧/PCM；处理触摸/按键/粘贴/启动应用/横竖屏/RESET_VIDEO） |
| `harness/test/` | `RelayHarness`（正常/配对码错误/电视断开/降级）、`RelayHarness2`（镜像、只投所选应用、手势、横竖屏、前台检测不可靠）、`IntegrationHarness`（真中继 ↔ 真电视核心）、`CsdTest` |

只验证「协议理解 + 代码逻辑」，**不能替代真机**（HyperOS 的虚拟屏/镜像/音频采集行为只有真机能确认）。
