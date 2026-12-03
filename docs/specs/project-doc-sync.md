# 项目文档同步规格

## 背景

项目已新增并切换到 H5/Vue 3 前端 `tingshu-web/`，同时补充了安全修复、日志链路、联调脚本和启动脚本。
现有根文档仍将前端描述为 `mp-weixin/` 的 uni-app 编译产物，部分 README 英文内容仍是模板。

## 目标

同步根级项目文档，使文档准确反映当前仓库结构、可运行方式和双端说明。

## 目标文件

- `README.md`
- `README.en.md`
- `AGENTS.md`
- `CLAUDE.md`
- 保留现有 `docs/` 下的专题文档；根据需要修正明显过时的前端描述

## 验收标准

- [x] `README.md` 明确区分当前 Web 前端 `tingshu-web/` 与历史小程序产物 `mp-weixin/`
- [x] `README.md` 包含 `tingshu-web/` 的 Node/npm 构建与启动命令，且命令与 `package.json` 一致
- [x] `README.md` 中技术栈、模块、端口、存储和目录结构与仓库实际内容一致
- [x] `README.en.md` 不再保留 Gitee 模板占位文本，提供与中文 README 同等的项目说明
- [x] `AGENTS.md` 与 `CLAUDE.md` 的前端目录、启动方式和仓库结构描述不再指向已过时的唯一小程序前端
- [x] 文档不新增真实密钥、账号或中间件凭据
- [x] 所有文档中新增的相对路径可解析
- [x] `mvn -q test` 全量通过
- [x] `tingshu-web/` 执行 `npm run build` 成功
