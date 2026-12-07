# 小米 17 Pro 离线背屏眼睛

让两只眼睛在小米 17 Pro 的妙享背屏上眨眼、左右看和抬眉。轻点一侧可以让对应的眼睛眨一下，底部显示手机的本地时间。应用使用 Android Canvas 绘制，只在背屏窗口请求常亮，无需联网、连接电脑、Root 或 Shizuku。

## 安装与使用

从源码构建 APK 后，在手机上安装 `build/RearEyes-17Pro.apk`，打开「背屏眼睛 · 离线」。主屏打开设置页，背屏同时开始播放。轻点色块或输入六位十六进制颜色值（如 `#76E0B5`），再选择平静、开心、好奇或困倦。眼睛与眉毛同步换色。开心时双眉扬起，好奇时一高一低，困倦时眉毛降低。主屏预览和背屏会立即更新，应用在本机保存选择。首次使用沿用原色和平静模式。返回桌面或锁定主屏后，背屏可继续播放。手机重启后，重新打开应用即可。如使用已经授权的 ADB，可运行 `adb install -r build/RearEyes-17Pro.apk` 安装。

已在小米 17 Pro 的 904 × 572 背屏上验证。锁定主屏约 20 秒后，主屏已关闭，背屏仍亮，连续采样确认动画继续播放。程序针对该机型的逻辑显示器 1，其他机型和系统版本尚未验证。

## 构建 APK

需要 Python 3.9 或以上、JDK 17 或 21、Android SDK Platform 35 及 Build-Tools 35.0.0。在环境变量 `ANDROID_HOME` 中指定 SDK 目录，并设置 `JAVA_HOME` 或将 `javac` 放入 PATH。在仓库根目录执行：

```sh
python build.py
```

脚本使用本机的 Android SDK 工具编译、签名并验证 APK。首次构建会在本机用户数据目录生成开发签名密钥。保留该密钥即可用之后构建的 APK 覆盖安装。已在 Windows 和 JDK 21 上验证构建。

## 导出原生背屏视频壁纸

需要视频壁纸时，使用相同的眼睛素材导出 5.76 秒、25 帧/秒的无声 H.264 循环视频：

```sh
python -m pip install Pillow numpy imageio-ffmpeg
python render_wallpaper.py
```

把 `build/RearEyes-17Pro.mp4` 传到手机，在「设置 → 妙享背屏 → 背屏个性化 → 自定义壁纸 → 相册」选取并应用。本机测试中，系统视频壁纸在背屏唤醒时播放，进入息屏常显后保留静帧。需要主屏锁定后仍播放动画时，请使用 APK。

## 许可与致谢

项目采用 [MIT 许可证](LICENSE)。眼睛和眉毛素材截自参考效果图，外观和动作参考了 [xiaomi-rear-ai-pet](https://github.com/nzz0991999-ai/xiaomi-rear-ai-pet)。本仓库保留了参考项目的 MIT 版权声明。
