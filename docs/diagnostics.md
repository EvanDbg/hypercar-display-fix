# 诊断与验证

## 从哪一层开始查

先看 HyperCar 日志是否已有主视频流。`no screen grant` 或 `no video socket` 时，声音和控制可能正常，但还没有画面可修。投屏正常后，再区分以下三层：

1. **系统是否允许交互**：虚拟屏显示 `ON` 不代表可触摸。Android 17 上，虚拟屏可能与休眠的物理屏同组。Vector 只在指定固件、框架接口和显示器身份匹配时介入 `assignDisplayGroupLocked`。首页 `hypercar-d1` 留在原组，高德 `hypercar-map-amap` 与媒体 `hypercar-media-card` 使用独立组。注册成功不代表实际分组成功，需看 `V2` 和 `LEASE`。
2. **实际是否出画**：DisplayManager 认为屏幕开着时，SurfaceFlinger 仍可能为 `Off`。模块核对显示器唯一标识、任务、Surface 和锁屏状态，限次对目标虚拟屏做 `OFF → ON`。`MAP_REBIND ... after=On` 只证明合成输出恢复，应再看 HyperCar 的 `switch_result ... result=pushing` 和接收端实际画面。
3. **手势是否完整**：高德卡片和全屏复用一块屏。若仍出帧、窗口可见、应用没卡死，但高德单独拖不动，要区分真实手势与输入校验器的残留指针。`Down times` 有记录并不代表按住。Beta 6 要求队列空闲、没有活动触摸、目标屏只有一个匹配的注入指针、多次确认同一按下时间和稳定任务后才尝试取消。只发送终止手势，不模拟点击、滑动或解锁。仅凭 `ack` 或 `staleStillObserved=false` 不能判断成功，需确认指针集合清空且能实际拖动。

## 如何查看

在 Magisk 模块页面使用操作按钮，或只在本机查看：

```sh
adb shell su -c 'pidof hc-display-fix'
adb shell su -c 'tail -n 30 /data/adb/modules/hypercar_display_fix/events.log'
```

- `START` / `IDLE`：服务启动 / 暂无有效首页。`V2`：显示组、任务可见性及交互状态。
- `LEASE` / `LEASE_RELEASE` / `REJOIN`：独立组保活、释放和重连恢复。保活会定期续期，单个首页会话上限约两小时，服务重启会重新计时。
- `MAP_LIMIT`：达到防重复或频率限制。`MAP_CANCEL`：已尝试取消残留手势，同一残留不会连续重试，两次尝试至少间隔 15 秒，每个服务进程至多 12 次。
- `SCAN_ERROR`：扫描异常；服务会释放保活并退避重试。持续出现时停用，检查固件、API、框架与 HyperCar 版本。不要公开完整日志、触摸坐标、设备标识、车机名称、位置或会话密钥。

## 局部停用

在 `/data/adb/modules/hypercar_display_fix/` 内由 Root 创建下列**空文件**，删除同名标记即可恢复。先断开投屏。标记只影响守护进程，不卸载 Vector。

| 标记 | 作用 |
| --- | --- |
| `no_cancel` | 停用残留手势取消 |
| `no_map` | 停用高德画面重绑及残留手势取消，不停用组保活 |
| `no_resume` | 停用睡眠组定向恢复 |
| `no_lease` | 停用独立组保活及依赖它的恢复；旧媒体供电逻辑仍可能运行 |
| `diagnostics_only` | 守护进程只诊断，不做主动修复 |

## 证据与局限

- Pixel 7 Pro 上曾复现同组测试屏的事件入队但收不到触摸；独立组的隔离测试屏实际收到了 4/4 个事件。框架的全局唤醒状态可能改变，也可能触发系统广播；这不等于物理屏点亮。不能保证对所有应用都没有副作用。
- Beta 5 的重连与应用切换已经人工验证。Beta 6 在原会话中热更新，观察到高德残留指针自动清理后恢复拖动；同轮仍有两次 `frame_timeout` 和一次随后恢复的扫描异常。没有把此次观察当作长期稳定性或完整冷启动验收。
- HyperCar 常规更新不需要重签应用；若显示器命名、所有者、flags、任务或 Surface 生命周期变化，可能需要重新适配。固件变更后不要假定所有旧逻辑都会自动停用。
