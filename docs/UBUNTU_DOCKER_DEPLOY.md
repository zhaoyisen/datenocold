# Ubuntu Docker 部署指南

适用于一台已经安装 Docker 的 Ubuntu 服务器。服务端使用 Docker Compose 启动两个容器：

- `datenocold-postgres`：PostgreSQL 数据库
- `datenocold-server`：DateNoCold Java 服务端

## 1. 准备目录

建议放在 `/opt/datenocold`：

```bash
sudo mkdir -p /opt/datenocold
sudo chown -R "$USER:$USER" /opt/datenocold
```

把服务端部署文件上传到服务器后进入目录：

```bash
cd /opt/datenocold
```

服务器最小目录只需要包含 `server/`：

```text
server/
  Dockerfile
  docker-compose.yml
  .env
  pom.xml
  src/
```

`app/` 是 Android 客户端源码，`tools/` 是本地打包脚本，`docs/` 是文档，服务端在 Ubuntu 上运行不需要这些目录。

## 2. 检查服务器资源

这个服务端不在你的服务器上跑大模型，只运行 Java API 服务和 PostgreSQL。

最低配置：

- CPU：1 核
- 内存：1GB，建议加 1GB 到 2GB swap
- 磁盘：至少 5GB 可用空间

推荐配置：

- CPU：2 核
- 内存：2GB 或以上
- 磁盘：20GB 或以上

在服务器执行：

```bash
free -h
nproc
df -h
```

如果已经上传了 `server/`，可以直接执行检查脚本：

```bash
bash server/scripts/check-server-resources.sh
```

判断规则：

- 1GB 内存可以跑，但要把 `server/.env` 里的 `JAVA_OPTS` 控制在 `-Xms128m -Xmx384m` 或 `-Xms128m -Xmx512m`
- 2GB 内存比较稳，可以使用默认 `-Xms128m -Xmx512m`
- 如果要在服务器上执行 `docker build`，建议至少 2GB 内存；1GB 机器更适合直接 `docker load` 已构建好的镜像 tar
- 这个项目调用的是外部 OpenAI 兼容接口，不会在服务器本地加载 DeepSeek、Qwen 这类大模型

如果是 1GB 服务器，建议先加 swap：

```bash
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

## 3. 检查 Docker

```bash
docker --version
docker compose version
```

如果当前用户没有 Docker 权限：

```bash
sudo usermod -aG docker "$USER"
newgrp docker
```

## 4. 配置 .env

编辑服务端配置：

```bash
nano server/.env
```

至少修改这几项：

```env
POSTGRES_PASSWORD=改成强密码
SPRING_DATASOURCE_PASSWORD=和POSTGRES_PASSWORD保持一致
DATENOCOLD_AI_API_KEY=你的服务端模型Key
DATENOCOLD_ADMIN_TOKEN=改成一个长随机管理密码
```

如果服务器已经有 PostgreSQL 占用 `5432`，把宿主机端口改成：

```env
POSTGRES_HOST_PORT=5433
```

如果 API 对公网开放，`SERVER_HOST_PORT=8080` 可以保留，也可以改成内网端口后用 Nginx 反代。

## 5. 构建服务端镜像

在服务器有源码的情况下，直接构建：

```bash
docker build -t datenocold-server:0.1.1 -f server/Dockerfile server
```

确认镜像存在：

```bash
docker images | grep datenocold-server
```

如果你拿到的是镜像 tar 包，例如 `datenocold-server-0.1.1.tar`，则改用：

```bash
docker load -i datenocold-server-0.1.1.tar
```

## 6. 启动服务

推荐在项目根目录执行：

```bash
docker compose --env-file server/.env -f server/docker-compose.yml up -d
```

查看状态：

```bash
docker compose --env-file server/.env -f server/docker-compose.yml ps
```

查看日志：

```bash
docker logs -f datenocold-server
docker logs -f datenocold-postgres
```

## 7. 验证服务

本机验证：

```bash
curl http://127.0.0.1:8080/api/v1/health
```

预期返回：

```json
{"status":"UP","service":"datenocold-server"}
```

管理页：

```text
http://你的服务器IP:8080/admin
```

在页面中输入 `.env` 里的 `DATENOCOLD_ADMIN_TOKEN`，然后配置官方模型。

## 8. 配置官方模型

进入 `/admin` 后，每个官方模型应由管理员配置：

- 显示名称
- Base URL
- 普通模型名
- 思考模型名
- API Key
- 是否支持思考模式
- 积分/次
- 启用状态

APK 只会读取公开字段，不会读取 API Key。

## 9. 防火墙

如果直接暴露 8080：

```bash
sudo ufw allow 8080/tcp
sudo ufw status
```

如果使用 Nginx 反代并只开放 80/443，则不需要对公网开放 8080。

## 10. Nginx 反代示例

示例域名：`api.example.com`

```nginx
server {
    listen 80;
    server_name api.example.com;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

启用后：

```bash
sudo nginx -t
sudo systemctl reload nginx
```

生产环境建议再用 Certbot 配 HTTPS。

## 11. APK 指向服务端

服务端部署完成后，APK 需要用你的服务端地址重新构建。这一步在开发电脑上执行，不是在 Ubuntu 服务器上执行；只有构建 APK 时才需要 `app/` 和 `tools/`。

如果地址是：

```text
https://api.example.com
```

构建 APK 时设置：

```powershell
$env:DATENOCOLD_SERVER_BASE_URL="https://api.example.com"
powershell -ExecutionPolicy Bypass -File tools/build-apk.ps1 -Variant release
```

如果直接使用服务器 IP 和 8080：

```powershell
$env:DATENOCOLD_SERVER_BASE_URL="http://服务器IP:8080"
powershell -ExecutionPolicy Bypass -File tools/build-apk.ps1 -Variant release
```

## 12. 更新版本

以后我每次改完服务端，如果给你新的镜像 tar：

```bash
docker compose --env-file server/.env -f server/docker-compose.yml down
docker load -i datenocold-server-新版本.tar
```

把 `server/.env` 中的镜像版本改成新版本：

```env
DATENOCOLD_SERVER_IMAGE=datenocold-server:新版本
```

再启动：

```bash
docker compose --env-file server/.env -f server/docker-compose.yml up -d
```

PostgreSQL 数据存在 Docker volume `datenocold-postgres-data`，正常更新服务端镜像不会清空数据。

## 13. 常用维护命令

重启服务端：

```bash
docker restart datenocold-server
```

停止全部服务：

```bash
docker compose --env-file server/.env -f server/docker-compose.yml down
```

查看数据库 volume：

```bash
docker volume ls | grep datenocold
```

备份 PostgreSQL：

```bash
docker exec -t datenocold-postgres pg_dump -U datenocold datenocold > datenocold-backup.sql
```

恢复 PostgreSQL：

```bash
cat datenocold-backup.sql | docker exec -i datenocold-postgres psql -U datenocold datenocold
```
