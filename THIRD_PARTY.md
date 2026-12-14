# 第三方组件和手部模型

AirSwipe 的自有代码按 [Apache-2.0](LICENSE) 发布。第三方组件、工具及模型保留各自的版权和许可。APK 的 `assets/licenses/` 中附有许可文本、来源说明和运行依赖清单。

| 项目 | 用途与版本 | 上游资料 |
| --- | --- | --- |
| CameraX 1.4.2、Lifecycle 2.8.7 | 前置相机、帧分析、服务生命周期 | [AndroidX](https://android.googlesource.com/platform/frameworks/support/)，Apache-2.0 |
| MediaPipe Tasks Vision、Tasks Core 0.10.29 | 在手机上推断手部关键点 | [MediaPipe 许可证](https://github.com/google-ai-edge/mediapipe/blob/master/LICENSE)，Apache-2.0 |
| Hand Landmarker float16 v1 | 原始模型包，未修改、未重新训练 | [模型说明](https://ai.google.dev/edge/mediapipe/solutions/vision/hand_landmarker) · [原始文件](https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task) |
| Protobuf Java Lite 4.26.1 | 序列化 | [上游 BSD 许可文本](https://github.com/protocolbuffers/protobuf/blob/v26.1/LICENSE) · [随包副本](app/src/main/assets/licenses/Protobuf.txt) |
| Gradle Wrapper 8.11.1 | 仅供构建 | [Gradle](https://github.com/gradle/gradle/blob/v8.11.1/LICENSE)，Apache-2.0 |
| JUnit 4.13.2 | 仅供单元测试 | [JUnit 4](https://github.com/junit-team/junit4/blob/main/LICENSE-junit.txt) |

## 模型来源

[MediaPipe 维护者在上游样例仓库的回复](https://github.com/google-ai-edge/mediapipe-samples/issues/407)称底层模型采用 Apache-2.0。该讨论以 Face Landmarker 为例，未单独列出本手部模型文件。本项目保留原始模型及来源，不将其列为自有代码。模型文件的 SHA-256 如下。

```text
fbc2a30080c3c557093b5ddfc334698132eb341044ccee322ccf8bcf3607cde1
```

## 间接依赖

[运行依赖清单](app/src/main/assets/licenses/runtime.txt)来自 `releaseRuntimeClasspath`，含 [Kotlin](https://github.com/JetBrains/kotlin)、[kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines)、[Guava](https://github.com/google/guava)、[Flogger](https://github.com/google/flogger)、Google Data Transport、Firebase Encoders、注解库等。MediaPipe 引入传输组件。应用清单显式移除联网和读取网络状态权限，发布脚本会检查最终 APK 的权限。

升级依赖后请用 `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` 核对版本和上游许可，更新随包说明。完整性校验和签名操作见 [发布指南](docs/RELEASE.md)。
