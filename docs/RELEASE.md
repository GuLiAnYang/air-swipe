# 构建和发布

## 校验安装包

下载同一发行版里的 APK 和对应的 `.apk.sha256`，放在同一目录。在 macOS 上使用以下命令，Linux 可将 `shasum -a 256` 换为 `sha256sum`。

```sh
shasum -a 256 -c AirSwipe-0.13.apk.sha256
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --print-certs AirSwipe-0.13.apk
```

第一条校验文件完整性，第二条使用 Android SDK 核验签名。v0.13 发行证书的 SHA-256 指纹如下，与 0.11 相同。

```text
e93d5af2b986c69c40fc492405c00f3ef34f007207084b33cdd1ebe60e1de46c
```

签名不一致时先核对来源，避免卸载旧版导致本地设置丢失。自行构建的包会使用自己的签名。

## 在本地打包

准备 JDK 21、Android SDK Platform 36、Build Tools 36.0.0、Bash 和 Python 3。设置 `ANDROID_HOME` 指向 SDK。在仓库根目录运行以下命令。

```sh
bash scripts/release.sh
```

Gradle Wrapper 8.11.1 首次运行时下载构建工具和依赖。`assembleRelease` 自动运行模型哈希检查、`testReleaseUnitTest` 和 `lintDebug`。脚本还会检查 APK 对齐、最终权限、SDK、ABI、前摄声明、调试标志、模型、原生库和许可文件。未签名产物 `build/distributions/AirSwipe-0.13-unsigned.apk` 供检查，安装前需要签名。

## 维护者签名

使用仓库外的单密钥签名库，以下方式适用于密钥与签名库密码相同的情况。密码文件仅限本人读取，首行存放密码。将路径替换为自己的私有文件位置。可设置 `AIRSWIPE_EXPECTED_CERT` 为预期证书 SHA-256 小写十六进制值，官方升级包应固定为上面的指纹。

```sh
export AIRSWIPE_KEYSTORE="$HOME/.private/airswipe.jks"
export AIRSWIPE_PASS_FILE="$HOME/.private/airswipe.pass"
export AIRSWIPE_EXPECTED_CERT=e93d5af2b986c69c40fc492405c00f3ef34f007207084b33cdd1ebe60e1de46c
bash scripts/release.sh --sign
```

自行分发请换成自己的证书指纹。脚本验证签名后输出 APK 和校验文件到 `build/distributions/`。脚本不上传文件、不推送代码、不创建标签。请勿提交签名库、密码文件或本地 SDK。

## 发布前检查

1. 递增 `app/build.gradle` 的版本号和版本名，同步 README、更新记录及依赖说明。
2. 确认本次构建成功，校验文件对应本次产物，按[兼容性清单](COMPATIBILITY.md)记录真机结果。
3. 确认发行标签指向已验证的源码提交，在发行页附上签名 APK、校验文件和更新说明。下载附件后再核对哈希。
