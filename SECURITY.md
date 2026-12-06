# 安全说明 / Security Policy

## 不要提交的内容

本仓库已做脱敏处理，**严禁**在 Issue、PR、提交、日志或截图中泄露以下信息：

- 账号凭据、手机号、短信/图形验证码、`identity_code`、`platform_token`
- 项目 `session_secret` / `appsecret`、支付宝 `order_content`、支付签名串
- 设备编号、蓝牙 MAC、宿舍房间号、订单号、账单金额等可定位到个人的数据
- `*.jks` / `*.keystore` / `keystore.properties` 等签名文件（已在 `.gitignore` 中忽略）

## 报告安全问题

若发现凭据泄露、签名绕过、隐私数据残留等问题，请通过 GitHub Issue 私下联系维护者（或使用 Security Advisory），
不要在公开 Issue 中贴出可直接利用的凭据。

## 设计约定

- 客户端只在本地保存登录会话与界面偏好，不向作者服务器上传任何账号数据。
- 项目密钥、会话密钥均从服务端响应获取，不硬编码在源码中。
- CI 发布签名通过仓库 Secrets 注入；未配置时回退 debug 签名，仅用于测试。
