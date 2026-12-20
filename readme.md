# tio-boot-admin

基于 tio-boot 的后台管理中间层。使用 JDK 21 构建，项目介绍与配置见 [Admin 文档](https://tio-boot.com/zh/75_tio-boot-admin/)。

## 公共组件

父 POM 导入 [nexus-bom](https://github.com/io-nexus/nexus-bom) 管理 `nexus.io` 依赖。若本地缺少当前源码需要的接口，先按 BOM 说明安装基础库和 [tio-boot-extensions](https://github.com/io-nexus/tio-boot-extensions)，再构建本项目。

- `tio-boot-admin-base` 通过 `tio-boot-db`、`tio-boot-redis` 初始化连接池。对象存储工具复用 `tio-boot-storage` 的 S3 客户端封装，邮件发送使用 `tio-boot-mail`。
- `tio-boot-admin-web` 通过 `tio-boot-oauth` 处理 Google 登录。用户身份来自授权后请求的 Google UserInfo，不从未经验证的 ID Token 载荷取值。

这些扩展提供连接和协议处理，应用仍负责凭据管理、账户绑定和权限检查。