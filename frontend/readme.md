# 前端项目说明

## 目录结构

```text
frontend/
├── index.html       # 页面入口，加载 Vue 应用
├── package.json     # 项目信息、依赖和 npm 脚本
├── package-lock.json
├── vite.config.js   # Vite 配置，开发服务器使用 5173 端口
├── src/
│   ├── App.vue      # 主页面及页面交互逻辑
│   ├── main.js      # 创建并挂载 Vue 应用
│   └── style.css    # 全局样式和响应式布局
├── node_modules/    # npm 安装的依赖
└── dist/            # 生产构建输出（运行构建命令后生成）
```

## 技术栈

- **Vue 3**：构建前端界面和交互。
- **Vite 6**：开发服务器和生产构建工具。
- **JavaScript（ES Modules）**：前端代码使用的模块格式。
- **CSS**：页面样式及响应式布局。

## 启动和浏览器访问

在 PowerShell 中进入前端目录并启动开发服务器：

```powershell
cd C:\my\arcteryx\code\frontend
npm install
npm run dev
```

启动后在浏览器打开：

```text
http://localhost:5173
```

开发服务器运行期间，修改代码后页面通常会自动刷新。按 `Ctrl+C` 可停止服务器。

## 后端说明

前端通过 `http://localhost:8080/api` 请求后端接口。页面可以打开和浏览，但商品、资源池和购买记录数据功能需要后端服务运行。

## 页面布局及前后端接口

- **商品列表**：按商品 ID、名称筛选；显示商品 ID、名称、价格、描述、图片、状态，并通过 `POST /api/product/buy` 发起购买


- **资源池**
  - IP 资源池：查询、CSV 导入、列表展示及单条添加/删除。CSV 必填列为 `host,port`，可选列为 `username,password,enabled`。
  - 账户资源池：查询、CSV 导入和列表展示。CSV 必填列为 `username,password`，可选列为 `status`。当前账户导入数据只保存在页面会话中，不会持久化到后端。
  
- **购买记录**：按时间范围、商品名称筛选；显示商品 ID、名称、购买时间、收货地址、账户、购买 IP、失败次数和成功次数。

购买操作会向 `/api/product/buy` 发送 `{ "productId": 商品ID, "quantity": 1 }`，并在发送前要求确认。商品和购买记录列表分别读取 `/api/product`、`/api/purchases`。

> **后端接口注意事项：**当前后端的 `GET /api/product` 返回购买结果格式，无法直接提供商品列表；当前也没有 `GET /api/purchases` 列表接口。需要后端提供匹配的商品列表和购买记录数据后，页面才能显示这些字段。购买接口为 `POST /api/product/buy`。


## 生产构建

```powershell
npm run build
```

构建产物输出到 `dist/` 目录。需要本地预览构建结果时，可运行：

```powershell
npm run preview
```