# 🚀 AI-small 电商平台部署指南

> 本文档记录了从零部署 AI-small 电商微服务项目的完整过程，
> 以及部署中遇到的各种坑和解决方法。
> **适合小白阅读**，每一步都有解释。

---

## 📦 项目简介

AI-small 是一个基于 Spring Cloud Alibaba 的微服务电商项目，包含以下服务：

| 服务 | 端口 | 说明 |
|------|------|------|
| `gateway` | 8080 | 网关，所有请求的入口 |
| `user-service` | 8081 | 用户服务 |
| `product-service` | 8082 | 商品服务 |
| `seckill-service` | 8083 | 秒杀服务 |
| `order-service` | 8084 | 订单服务 |
| `stock-service` | 8086 | 库存服务 |
| 前端 (Vue3) | 3000 | 管理后台页面 |

---

## 🖥️ 服务器环境

| 项目 | 值 |
|------|-----|
| 服务器 IP | `47.93.36.227` |
| 系统 | Alibaba Cloud Linux (CentOS 系) |
| Docker | 26.1.3 |
| Node.js | 22.22.2 |
| 项目目录 | `/usr/local/code/AI-small` |

---

## 一、Docker 拉镜像太慢 / 拉不下来

### ❌ 问题

国内服务器直接访问 `docker.io` 是被墙的，会报错：

```
Error response from daemon: Get "https://registry-1.docker.io/v2/": net/http: request canceled
```

### ✅ 解决方法：配置 Docker 镜像加速

#### 方法 1：配置 daemon.json（推荐）

编辑 `/etc/docker/daemon.json`：

```json
{
  "registry-mirrors": ["https://f165bc900be6c5985fca8ed7e2a1ef46.d.1ms.run"]
}
```

然后重启 Docker：

```bash
systemctl restart docker
```

验证是否生效：

```bash
docker info | grep -A 5 'Registry'
```

输出应该显示你配置的镜像地址。

> 💡 **为什么这样就行了？**
> Docker 配置了 mirror 后，你 `docker pull nginx` 还是写原来的名字，
> Docker 会自动走镜像源下载，你不用改 Dockerfile 里的任何东西。

#### 方法 2：手动加前缀（不推荐，太麻烦）

```bash
docker pull docker.1ms.run/library/nginx:latest
```

相当于 `docker.1ms.run` 代替了 `docker.io`，每次都要写前缀，很麻烦。

---

## 二、Dockerfile 里的基础镜像不存在

### ❌ 问题

原来的 Dockerfile 写的是：

```dockerfile
FROM maven:3.8.8-openjdk-17 AS builder
FROM openjdk:17-jdk-slim
```

但 `maven:3.8.8-openjdk-17` 这个镜像在 Docker Hub 上**不存在**，会报镜像找不到。

### ✅ 解决方法：换成存在的镜像

把 Maven 构建镜像换成 Amazon Corretto 版本：

```dockerfile
FROM maven:3.8.8-amazoncorretto AS builder
```

运行镜像也换成 Amazon Corretto：

```dockerfile
FROM amazoncorretto:17          # 原 openjdk:17-jdk-slim
FROM amazoncorretto:11          # 原 openjdk:11-jre-slim
```

> 💡 **为什么用 Amazon Corretto？**
> Amazon Corretto 是亚马逊维护的 OpenJDK 发行版，免费、长期支持、
> 镜像体积小，在国内也能正常拉取。

---

## 三、Maven 构建下载依赖太慢

### ❌ 问题

Maven 默认从 Maven Central 下载 jar 包，服务器在国外，速度很慢。

### ✅ 解决方法：配置阿里云 Maven 镜像

在项目根目录创建 `settings.xml`：

```xml
<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"
  xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
  xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0
    http://maven.apache.org/xsd/settings-1.0.0.xsd">
  <mirrors>
    <mirror>
      <id>aliyun-central</id>
      <mirrorOf>central</mirrorOf>
      <name>阿里云中央仓库</name>
      <url>https://maven.aliyun.com/repository/central</url>
    </mirror>
  </mirrors>
</settings>
```

然后在 Dockerfile 里复制并使用它：

```dockerfile
COPY settings.xml .
RUN mvn dependency:go-offline -s settings.xml
RUN mvn clean package -DskipTests -s settings.xml
```

`-s settings.xml` 就是告诉 Maven 使用这个阿里云加速配置。

---

## 四、docker-compose 构建报错

### ❌ 问题 1：build context 不对

原来的 `docker-compose.yml` 写的是：

```yaml
gateway:
  build: ./gateway
```

这样 context（构建上下文）就是 `./gateway` 目录，
但 Dockerfile 里却写了 `COPY pom.xml .`（这个文件在项目根目录，不在 gateway 里），
所以会报 `file not found`。

### ✅ 解决方法：指定 context 为项目根目录

```yaml
gateway:
  build:
    context: .
    dockerfile: gateway/Dockerfile
```

这样 context 是整个项目目录，Dockerfile 就能访问到根目录的 `pom.xml` 和 `settings.xml` 了。

---

### ❌ 问题 2：Maven 多模块父 POM 找不到子模块

项目的 `pom.xml` 里定义了 8 个子模块：

```xml
<modules>
  <module>common</module>
  <module>gateway</module>
  <module>user-service</module>
  <!-- ... -->
</modules>
```

Dockerfile 里只复制了 `pom.xml` 和当前服务的 `pom.xml`，
但 Maven 解析父 POM 时，发现其他模块的目录不存在，直接报错。

### ✅ 解决方法：创建占位 POM + 指定只构建当前模块

```dockerfile
RUN for mod in common gateway user-service product-service order-service \
  stock-service seckill-service pay-service; do \
  mkdir -p /workspace/$mod && \
  echo '<project><modelVersion>4.0.0</modelVersion>
    <groupId>com.ecommerce</groupId>
    <artifactId>'$mod'</artifactId>
    <version>1.0.0-SNAPSHOT</version></project>' \
    > /workspace/$mod/pom.xml; done

COPY pom.xml .
COPY gateway/pom.xml ./gateway/

RUN mvn dependency:go-offline -s settings.xml -pl gateway -am
COPY . .
RUN mvn clean package -DskipTests -s settings.xml -pl gateway -am
```

关键参数：
- `-pl gateway` — 只构建 gateway 模块
- `-am`（also make）— 同时构建它的依赖模块（如 common）

> 💡 占位 POM 虽然内容假，但能让 Maven 解析通过。
> 后面 `COPY . .` 会把真实代码覆盖进去，不影响最终构建。

---

## 五、Gateway 启动报错

### ❌ 问题 1：端口被占用了

```
Error starting userland proxy: listen tcp4 0.0.0.0:8080: bind: address already in use
```

### ✅ 解决方法

检查谁占了端口：

```bash
lsof -i :8080
```

发现是 SearXNG（一个搜索引擎服务）占用了 8080，直接停掉：

```bash
docker stop searxng && docker rm searxng
```

---

### ❌ 问题 2：ENTRYPOINT 少了个引号

Gateway 的 Dockerfile 最后一行：

```dockerfile
ENTRYPOINT ["java","-Xms256m","-Xmx512m","-jar","app.jar]
#                                                       ^ 少了双引号！
```

导致容器启动报错：

```
unexpected EOF while looking for matching `"'
```

### ✅ 解决方法

改成：

```dockerfile
ENTRYPOINT ["java","-Xms256m","-Xmx512m","-jar","app.jar"]
```

---

### ❌ 问题 3：Gateway 路由写了 localhost

`RouteConfig.java` 里的路由：

```java
.uri("http://localhost:8082")  // ❌ 错的
```

**为什么错？**
- Gateway 在 Docker 容器里运行
- 容器里的 `localhost` 指的是**容器自己**，不是其他服务
- 其他服务（product-service 等）在另外的容器里

### ✅ 解决方法：改成 Docker 服务名

```java
.uri("http://product-service:8082")  // ✅ 对的
```

Docker Compose 会在内部创建一个网络，容器之间可以用**服务名**互相访问。

---

### ❌ 问题 4：服务连不上 Nacos（没有 Nacos 服务器）

项目配置了 Nacos 服务注册，但服务器上根本没装 Nacos，导致启动失败：

```
com.alibaba.nacos.api.exception.NacosException:
  Client not connected, current status: STARTING
```

### ✅ 解决方法：禁用 Nacos 注册

在服务的 `application.yml` 里：

```yaml
spring:
  cloud:
    nacos:
      discovery:
        register-enabled: false   # 关掉注册
```

既然项目没有用 Nacos（Gateway 用的是静态路由），关掉就好了。

---

## 六、前端（Vue）部署

### 1️⃣ 安装依赖（用淘宝源加速）

```bash
cd ecommerce-frontend

# 设置淘宝镜像（国内加速）
npm config set registry https://registry.npmmirror.com

# 或者一次性使用：
npm install --registry=https://registry.npmmirror.com
```

### 2️⃣ 启动开发服务器

```bash
npm run dev -- --host 0.0.0.0
```

前台端口是 **3000**，它会自动代理 `/api` 请求到后端的 8080（gateway）。

### 3️⃣ 浏览器访问

```
http://47.93.36.227:3000
```

---

## 七、整体架构图

```
用户浏览器
    │
    ▼
前端 Vue (端口 3000)
    │ 代理 /api/*
    ▼
Gateway (端口 8080)
    │
    ├──► user-service:8081
    ├──► product-service:8082
    ├──► seckill-service:8083
    ├──► order-service:8084
    └──► stock-service:8086
```

---

## 八、部署后需要检查的基础设施

| 服务 | 地址 | 用途 |
|------|------|------|
| MySQL | `47.93.36.227:3306` | 业务数据库 |
| Redis | `47.93.36.227:6379` | 缓存 |
| Kafka | `47.93.36.227:9092` | 消息队列 |

**现在 MySQL 连不上**，需要确认 MySQL 是否安装并运行：

```bash
# 检查 MySQL
systemctl status mysqld
# 或者 Docker 方式的 MySQL
docker ps | grep mysql
```

---

## 九、常用命令速查

```bash
# 启动所有服务
docker compose -f /usr/local/code/AI-small/docker-compose.yml up -d --build

# 单独构建并重启某个服务
docker compose -f /usr/local/code/AI-small/docker-compose.yml up -d --build gateway

# 查看日志
docker logs gateway --tail 50

# 查看所有容器状态
docker ps

# 停掉所有服务
docker compose -f /usr/local/code/AI-small/docker-compose.yml down
```

---

## 📝 最后的话

部署过程中遇到的大部分问题，归根结底是因为：

1. **国内网络环境** — Docker Hub、Maven Central 访问慢/被墙
2. **Docker 容器通信机制** — 容器内 `localhost` 不等于宿主机 `localhost`
3. **Spring Cloud 配置** — 没有 Nacos 时需要关掉服务注册
4. **Maven 多模块项目** — 需要特殊处理才能用 Docker 分模块构建

希望这份文档能帮到你！🎉
