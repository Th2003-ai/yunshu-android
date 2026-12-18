# 云枢工作台 · 安卓端

> **科目边界（答辩前先讲清）**：本仓库是 **安卓课程设计**的作业，答辩全程用 **Android Studio + 模拟器**演示。
> `office-supply-system`（后端 Spring Boot + Web Vue）是我们组 **Java 课程设计**的作业，答辩用 **IDEA + VSCode** 演示。
> 两个科目只是产品方向相同（都模仿企业微信式的办公平台），工程、代码、演示环境各自独立；
> 安卓 App 演示时后端跑在电脑上，只是充当提供数据的接口服务，不参与本科目的讲解。

和 Web 端共用同一套 Spring Boot 后端（`office-supply-system` 仓库的 `backend/`），
是「云枢工作台」的手机端：工作台宫格、待办、消息、我的四个页签，
外加公告列表/详情、提交申领、我的申领。

## 一、怎么打开和运行

1. Android Studio → `Open` → 选择本仓库根目录（不是 `app` 子目录）。
2. 首次同步需要联网下载依赖（AGP 9.0.1 / Gradle 9.1.0 / compileSdk 36）。
3. 先启动后端（8080）+ MySQL + Redis，再运行 App。
4. 登录页「服务器地址」填：
   - 模拟器：`http://10.0.2.2:8080`（默认值，10.0.2.2 = 电脑本机）
   - 真机：`http://<电脑局域网IP>:8080`，手机和电脑要在同一个 WiFi
5. 账号沿用后端的四个测试账号：`admin/admin123`、`employee01/emp123`、
   `manager01/mgr123`、`warehouse01/wh123`。

命令行构建（可选）：

```bash
set ANDROID_HOME=D:\Android\android-sdk
set JAVA_HOME=D:\Android\jdk
gradlew.bat assembleDebug
# 产物：app\build\outputs\apk\debug\app-debug.apk
```

> `JAVA_HOME` 必须是带 `jlink` 的 JDK（Android Studio 自带的 JBR 可能没有，
> 本机用 `D:\Android\jdk`）。工程根目录若存在 `debug.keystore` 会用它签名，
> 否则用系统默认调试签名。

## 二、安卓课技术点对照表（答辩照着念）

| 课堂讲的技术 | 在本项目里的位置 | 怎么演示 |
| --- | --- | --- |
| 环境搭建 / 项目创建 | `gradle/libs.versions.toml`、`app/build.gradle.kts`（compileSdk 36、minSdk 24） | 打开 Build 面板展示依赖 |
| 多语言（实验1 要求三种语言） | `res/values/strings.xml`（中文）、`values-en`、`values-fr`，`res/xml/locales_config.xml`，清单里 `android:localeConfig` | 「我的」页点 中文/EN/FR，界面整屏切换 |
| 界面组件与布局 | 登录页 `ConstraintLayout`、工作台 `ScrollView`+`GridLayout`、列表用 `RecyclerView`、顶部 `MaterialToolbar`、底部 `BottomNavigationView` | 滑动工作台、切页签 |
| Activity 生命周期 + Intent 传值 | `NoticeDetailActivity`（`onCreate/onStart/onResume/onPause/onStop/onDestroy` 全打 Logcat），列表用 `putExtra` 传 5 个字段 | Logcat 过滤 `NoticeDetail`，进出详情页看生命周期顺序 |
| Fragment + 底部导航 | `MainActivity` + 四个 Fragment（工作台/待办/消息/我的） | 点底栏切换 |
| RecyclerView + Adapter/ViewHolder | `ui/Adapters.kt`（4 个 Adapter，都重写 `onCreateViewHolder`/`onBindViewHolder`） | 打开公告/待办列表 |
| 数据存储：SharedPreferences | `data/Prefs.kt` 存 token、昵称、部门、角色、服务器地址（自动登录） | 登录后杀进程重开，直接进工作台 |
| 数据存储：SQLite | `data/NoticeDb.kt`（`SQLiteOpenHelper` 建表 + 事务 + `insertWithOnConflict`），公告先读缓存再联网刷新 | 断网打开公告列表，仍有内容 |
| Service | `service/TodoPollService.kt`（`startService` 方式，30 秒轮询 `/api/todo/summary`） | `adb shell dumpsys activity services com.example.yunshu` 看到服务在跑 |
| 消息广播 BroadcastReceiver | `MainActivity` 里**动态注册**接收器，服务 `sendBroadcast` 自定义 action `com.example.yunshu.ACTION_TODO_CHANGED` 带 count | 有新待办时底栏「待办」出现红点数字 |
| 通知 Notification | `ui/NotificationHelper.kt`：`NotificationChannel` + `NotificationCompat` + `PendingIntent`（点通知回到 App） | 待办数增加时通知栏弹出提醒 |
| 多媒体 MediaPlayer | `util/Media.kt`，公告刷新有新内容时播放系统提示音；`VideoView` 播放方法也留好了 | 公告页下拉刷新听提示音 |
| 网络请求 + 协程 | `net/Http.kt`（`HttpURLConnection`）、`net/Repo.kt`（`withContext(Dispatchers.IO)`，UI 层 `lifecycleScope.launch`） | 展示登录/列表请求 |
| 运行时权限 | 清单声明 `INTERNET`、`POST_NOTIFICATIONS`；`NotificationHelper` 里 `checkSelfPermission` 判断 | 第一次弹通知授权 |
| Logcat 调试 | `NoticeDetailActivity` 每个生命周期方法 `Log.d` | 按上面对照演示 |

## 三、和 Web 端的关系

- 后端接口完全复用，没有另开一套服务：
  - 登录 `/api/auth/login`、`/api/auth/me`（拿菜单树，工作台宫格就是菜单生成的）
  - 公告 `/api/notice/list`
  - 申领 `/api/apply/form/goods-options`、`/submit`、`/my`
  - 待办 `/api/todo/summary`、`/api/todo/list`
  - 消息 `/api/message/list`、`/unread-count`、`/read-all`
- 统一返回 `{code,message,data}`：`Http.kt` 里 `code != 200` 直接抛业务异常，
  比如重复提交会弹出后端返回的「请勿重复提交，请稍后再试」。
- 权限由后端菜单驱动：员工登录看不到「员工档案」等超管应用，手机端宫格自动变少。

## 四、演示动线（1 分钟）

1. 启动 App → 登录 `employee01/emp123` → 工作台显示「申领管理 / 人事考勤 / 协同办公 / 业务办理」宫格。
2. 点「提交申领」→ 填数量提交 → 再点一次提交，弹出「请勿重复提交，请稍后再试」（后端 Redis 幂等锁）。
3. 「我的申领」看到刚提交的单据，状态「待部门审批」。
4. 「公告通知」→ 列表来自后端，先显示 SQLite 缓存内容，再刷新出新公告并响提示音 → 点进详情，Logcat 看生命周期日志。
5. 「待办」看统计卡与列表；「我的」页切换 EN / FR 展示多语言。

## 五、答辩当天开什么（安卓科目）

| 顺序 | 开的东西 | 说明 |
| --- | --- | --- |
| 1 | 双击 `D:\DS\office-supply-system\start.cmd` | 只是把后端接口（8080）拉起来，别关它的窗口；讲的时候不用提它 |
| 2 | **Android Studio** → 打开 `D:\DS\yunshu-android` | 这才是本科目的演示工具，讲解都在这里：工程结构、`build.gradle.kts`、`res/values-*`、代码 |
| 3 | 模拟器（AVD `Pixel_8d`，Android 15）→ Run | 启动后先看「服务器地址」默认 `http://10.0.2.2:8080` |
| 4 | 登录 `employee01/emp123` | 按上面「演示动线」走一遍，穿插 Logcat 看生命周期日志 |

不需要开的东西：IDEA、VSCode、浏览器。那两个是 Java 科目答辩用的，安卓这科别混进去讲。

万一模拟器当场崩了：`D:\DS\yunshu_shots\` 有 10 张实机截图（登录/工作台/提交申领/提交成功/我的申领/待办/公告/消息/我的/切中文），按顺序翻图也能把流程讲完。