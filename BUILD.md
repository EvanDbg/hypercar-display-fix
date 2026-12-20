# 构建与校验

从仓库根目录执行。发布时使用 macOS、JDK 17、Android SDK Platform 36、Build Tools 36.0.0。编译使用 API 36 的公开桩；运行时依赖 Android 17 / API 37 的特定内部接口，不能用于 Android 16。另需 Bash、Python 3、curl、zip、unzip、shasum。不要使用 `python -O`，检查器依赖断言。

```bash
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
bash magisk/build.sh
bash vector/build.sh
```

- Magisk：运行 8 组 JVM 测试（272 项断言），用 D8 生成 `magisk/module/guard.jar`，检查脚本语法和 ZIP 完整性。输出 `magisk/build/HyperCar-Display-Fix-v2.0.0-beta6.zip`。
- Vector：首次从 Maven Central 下载 `io.github.libxposed:api:102.0.0` 并核对脚本内的 SHA-256。运行 57 + 88 项分组断言、独立交互模型和 APK 静态检查。输出 `vector/build/group-lab-unsigned.apk`。请在干净目录编译，避免混入本地生成文件。
- JVM 模型不验证物理屏、实际输入交付或车机端。本项目没有自动部署步骤。

## 自行签名

自行构建的 APK 需使用自己的 Android 签名密钥。下面的 `KEYSTORE` 是你保存在仓库外的密钥库路径。不要在命令中写密码。自签包不能直接覆盖不同证书签名的同包名版本。

```bash
TOOLS="$ANDROID_HOME/build-tools/36.0.0"
"$TOOLS/apksigner" sign --ks "${KEYSTORE:?set KEYSTORE first}" \
  --out vector/build/local-signed.apk vector/build/group-lab-unsigned.apk
"$TOOLS/apksigner" verify --verbose --print-certs vector/build/local-signed.apk
```

## 对照发布物

对照 Release 的 `SHA256SUMS.txt` 核实下载文件。下载全部四个文件后，在同一目录运行 `shasum -a 256 -c SHA256SUMS.txt`。整合包内另有 `CHECKSUMS.txt`，仅用于包内文件。

- Beta 6 发布使用的 Vector APK 签名证书 SHA-256：`0f1480f80fb8119afbc4b0554fcee826d36486d00d731004694d2229e1b3969e`。可用 `apksigner verify --verbose --print-certs` 查看。
- Magisk 的 `guard.jar` SHA-256：`763e9b681dde1e47b213d8c7e71d3ab297c5bc7e4bd4d10bf18b80e42968f4b0`，与测试机上运行的版本一致。发布 ZIP 是从公开源码构建的；相对测试机的安装脚本，仅去除了一处行尾空格。
- APK 签名和 ZIP 时间戳会影响整个文件的哈希。对比重建结果时，应将包内文件逐项比较，签名条目单独校验。
