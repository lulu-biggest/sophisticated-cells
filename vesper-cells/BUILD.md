# Vesper Cells 2.0.0

针对 Windows、JDK 21、Python 3.11 和本机 NeoForge 启动器的目录布局。解压后执行

    python build.py "<Minecraft version directory>"

版本目录须有同名 JSON、mods 及上两级的 libraries。编译依赖取自已有安装，版本见附带测试记录。构建不依赖原版精妙元件。输出在脚本旁。发行物不含 Minecraft、依赖模组或反编译文件。归属说明见 resources/NOTICE.txt。

## 验证

    javac -d checks code/vesper/cells/Ledger.java tests/LedgerTest.java
    java -cp checks vesper.cells.LedgerTest

tests/Probe.java 和 tests/baseline/Probe.java 是两套隔离客户端的测试入口，仅用于测试副本。它们会在客户端加载后新建超平坦世界并在测试后退出，严禁放入日用客户端。分别用 javac -proc:none @classpath.txt -d probe 编译对应文件，再用 jar uf 将对应的 probe 目录内类加入相应模组测试副本。在空白实例中单独加载新或旧模组及依赖。基线使用用户本地原版，不随源码提供。

## 结构

Port 注册元件，Bench 和 Rack 接入工作台，Mount 负责网络存取，Ledger 跟踪槽位和数量。Watch 监听外部变更。Snapshot 更新显示摘要，Panel 处理客户端展示。原生容器继续持有物品与升级的权威数据。
