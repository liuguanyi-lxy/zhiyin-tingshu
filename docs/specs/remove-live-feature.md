# 删除直播功能规格

## 背景

项目中存在未完成的直播功能残留，包括 `service-live` 微服务、直播模型、历史小程序直播页面/API，以及部分文档和架构引用。
直播功能未实际实现且不纳入当前 H5 功能范围，因此彻底移除。

## 删除范围

- 后端 Maven 模块 `service/service-live/`
- `model` 模块中的 `model/live/` 与 `vo/live/` 直播类
- 小程序编译产物中的直播页面、直播 API 和底部导航引用
- Maven 聚合配置中的 `service-live` 模块声明
- README、AGENTS、CLAUDE、专题文档中的直播模块与直播路由引用

## 明确保留

- 不删除与支付成功等待、无障碍属性等无关的英文单词 `live`
- 不删除其他业务微服务及数据库表
- 不修改 `.env`、密钥、CI/CD 和部署配置

## 验收标准

- [x] Maven 聚合工程不再声明 `service-live`
- [x] 仓库中不存在 `service/service-live/`
- [x] `model` 模块中不存在直播模型和 VO 包
- [x] 小程序直播页面目录、直播 API 模块及导航入口已删除
- [x] 文档不再将直播列为已实现微服务或系统能力
- [x] 全仓库中不再出现有效的 `service-live` 或 `lb:ws://` 直播路由引用
- [x] `mvn -q test` 全量通过
- [x] `tingshu-web/` 的 `npm run build` 通过
