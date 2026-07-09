# EchoChat 部署指南

## 目录

- [环境要求](#环境要求)
- [数据库配置](#数据库配置)
- [项目配置](#项目配置)
- [启动项目](#启动项目)
- [常见问题](#常见问题)

---

## 环境要求

### 1. Java 环境

- **版本**: JDK 17 或更高版本
- **验证**:
  ```bash
  java -version
  # 输出示例: java version "17.0.1" 2021-10-19 LTS
  ```

### 2. Maven 环境

- **版本**: Maven 3.8+
- **验证**:
  ```bash
  mvn -version
  # 输出示例: Apache Maven 3.8.6
  ```

### 3. MySQL 数据库

- **版本**: MySQL 8.0+
- **验证**:
  ```bash
  mysql --version
  # 输出示例: mysql  Ver 8.0.31 for Win64 on x86_64
  ```

---

## 数据库配置

### 1. 创建数据库

```sql
CREATE DATABASE echo_chat 
  CHARACTER SET utf8mb4 
  COLLATE utf8mb4_unicode_ci;
```

### 2. 初始化数据表

依次执行以下 SQL 脚本：

```bash
# 进入项目目录
cd Echo_chat

# 执行初始化脚本
mysql -u root -p echo_chat < src/main/resources/sql/01_init_database.sql
mysql -u root -p echo_chat < src/main/resources/sql/02_add_group_nickname.sql
mysql -u root -p echo_chat < src/main/resources/sql/03_add_ai_user.sql
mysql -u root -p echo_chat < src/main/resources/sql/04_add_group_remark.sql
```

> 或者使用 MySQL Workbench 等工具手动执行这些脚本。

### 3. 数据库连接信息

默认配置：

| 配置项 | 默认值 |
|--------|--------|
| 数据库名 | `echo_chat` |
| 用户名 | `root` |
| 密码 | `13202261260` |
| 端口 | `3306` |
| 主机 | `localhost` |

---

## 项目配置

### 1. 修改数据库配置（可选）

如果您的 MySQL 配置与默认值不同，需要修改 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/echo_chat?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
    username: root          # 修改为您的 MySQL 用户名
    password: your_password # 修改为您的 MySQL 密码
```

### 2. 使用环境变量（推荐）

通过环境变量覆盖配置，无需修改代码：

#### Windows PowerShell

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/echo_chat?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_password"
```

#### Linux / macOS

```bash
export DB_URL="jdbc:mysql://localhost:3306/echo_chat?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false"
export DB_USERNAME="root"
export DB_PASSWORD="your_password"
```

### 3. AI 配置（可选）

如果需要使用 AI 聊天助手功能，修改 `application.yml` 中的 AI 配置：

```yaml
ai:
  api-key: your_api_key      # 替换为您的百度千帆 API Key
  api-url: https://open.bigmodel.cn/api/paas/v4/chat/completions
```

---

## 启动项目

### 方式一：开发模式运行

```bash
cd Echo_chat
mvn spring-boot:run
```

### 方式二：打包后运行

```bash
# 打包
cd Echo_chat
mvn clean package -DskipTests

# 运行（xxx 为实际生成的 jar 文件名）
java -jar target/Echo_chat-1.0-SNAPSHOT.jar
```

### 方式三：使用脚本启动

```bash
# Windows
start

# Linux / macOS
chmod +x start
./start
```

---

## 访问项目

启动成功后，访问以下地址：

- **登录页面**: http://localhost:8081/login.html
- **聊天页面**: http://localhost:8081/index.html

---

## 常见问题

### 1. 数据库连接失败

**错误信息**:
```
Cannot get connection, pool error Timeout waiting for idle object
```

**解决方案**:
- 确认 MySQL 服务已启动
- 确认数据库连接信息正确（用户名、密码、端口）
- 确认防火墙没有阻止 3306 端口

### 2. 端口被占用

**错误信息**:
```
Web server failed to start. Port 8081 was already in use.
```

**解决方案**:
```bash
# Windows
netstat -ano | findstr :8081
taskkill /F /PID <进程ID>

# Linux / macOS
lsof -ti:8081 | xargs kill -9
```

### 3. 数据表不存在

**错误信息**:
```
Table 'echo_chat.user' doesn't exist
```

**解决方案**:
- 确保已执行所有 SQL 初始化脚本
- 确认数据库名称正确

### 4. 文件上传失败

**错误信息**:
```
Could not store file
```

**解决方案**:
- 确认项目目录下的 `uploads/` 文件夹存在且有读写权限
- 检查文件大小是否超过限制（默认 10MB）

---

## 项目结构

```
Echo_chat/
├── src/main/java/com/echochat/
│   ├── controller/          # REST API 控制器
│   ├── service/             # 业务逻辑层
│   ├── mapper/              # 数据访问层
│   ├── entity/              # 数据库实体
│   ├── dto/                 # 数据传输对象
│   ├── vo/                  # 视图对象
│   ├── config/              # 配置类
│   ├── handler/             # WebSocket 处理器
│   └── interceptor/         # JWT 拦截器
├── src/main/resources/
│   ├── static/              # 前端静态资源
│   ├── sql/                 # 数据库脚本
│   └── application.yml      # 配置文件
├── uploads/                 # 文件上传目录
└── pom.xml                  # Maven 配置
```

---

## 技术栈

| 分类 | 技术 | 版本 |
|------|------|------|
| 后端框架 | Spring Boot | 3.2.x |
| 数据库 | MySQL | 8.0+ |
| ORM | MyBatis Plus | 3.5.x |
| 实时通信 | WebSocket | - |
| 认证 | JWT | - |
| 前端 | HTML/CSS/JavaScript | - |