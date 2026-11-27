# calc-jcef

一个用 Java 25 编写的桌面计算器。Swing 提供原生窗口，JCEF 内嵌 Chromium 渲染随应用打包的 HTML、CSS 和 JavaScript。界面通过 JCEF 的消息路由发送按键，由 Java 使用 `BigDecimal` 完成计算。

## 运行

需要 JDK 25 和图形桌面环境。项目自带 Gradle Wrapper。

```sh
./gradlew run
```

Windows 使用 `gradlew.bat run`。首次启动时，JCEF 会联网下载目标平台的原生组件，之后会复用用户目录下的 `.calc-jcef` 缓存。

可用鼠标或键盘输入。四则运算按输入顺序执行，连续按等号可重复上一次运算。加减百分比以左操作数为基数，例如 `200 + 10% = 220`。

| 键盘 | 操作 |
| --- | --- |
| `0`–`9`、`.` | 输入数字 |
| `+`、`-`、`*`、`/`、`%` | 运算 |
| `F9` | 切换正负号 |
| `Backspace` | 删除一位 |
| `Escape` / `Delete` | 清空 |
| `Enter` / `=` | 计算 |

## 构建与测试

```sh
./gradlew check
./gradlew installDist
```

安装目录为 `build/install/calc-jcef`。可运行其中的 `bin/calc-jcef`，Windows 上使用 `bin/calc-jcef.bat`。

## 打包 macOS 应用

在 Mac 上安装包含 `jpackage` 的 JDK 25，然后在项目目录运行下面的命令。Apple Silicon 用 ARM64 JDK，Intel Mac 用 x86_64 JDK。Gradle 会按运行它的 JDK 架构打包。

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 25)"
./gradlew packageMacApp
open build/macos/calc-jcef.app
```

生成的 `build/macos/calc-jcef.app` 可以拖到「应用程序」目录。包内带有 Java 运行时和对应架构的 JCEF 文件，首次启动可离线运行，JCEF 会把原生组件解压到用户目录下的 `.calc-jcef`。
