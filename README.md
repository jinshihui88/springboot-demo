# springboot-demo：从开发到部署的完整示例

## 1、项目简介

一个按完整交付流程组织的 Spring Boot 3 用户管理项目：多环境配置、JPA 持久化、参数校验、统一响应与异常处理、分层单元测试/控制器测试/集成测试、可执行 JAR 打包，以及 Linux systemd、Nginx、Docker 部署配置模板。

## 2、技术栈与版本

| 组件 | 版本 |
| --- | --- |
| JDK | 17.0.12 |
| Spring Boot | 3.5.16 |
| Maven | 3.9.3 |
| MySQL | 8.0.45 |
| Spring Data JPA | Boot BOM（Hibernate 6.6.x） |
| Lombok | Boot BOM |
| Actuator | Boot BOM |

## 3、快速开始

### 3.1 环境要求

- JDK 17+、Maven 3.8+
- 本机 MySQL 8.x，`localhost:3306`，账号 `root` / 密码 `123456`（可用环境变量覆盖）

### 3.2 初始化数据库

```bash
mysql -u root -p < db/init.sql
```

表由 `src/main/resources/schema.sql` 在应用启动时自动创建，无需手工建表。

### 3.3 启动

```bash
cd D:/project/springboot-demo
mvn clean package
java -jar target/springboot-demo-1.0.0.jar
```

默认激活 `dev` profile。生产环境通过环境变量或参数切换：

```bash
java -jar target/springboot-demo-1.0.0.jar --spring.profiles.active=prod
```

### 3.4 验证

```bash
# 健康检查
curl http://localhost:8080/actuator/health
# {"status":"UP"}

# 新增用户
curl -X POST http://localhost:8080/api/users \
  -H 'Content-Type: application/json' \
  --data '{"username":"zhangsan","email":"zhangsan@example.com","age":28}'

# 查询 / 列表 / 删除
curl http://localhost:8080/api/users/1
curl http://localhost:8080/api/users
curl -X DELETE http://localhost:8080/api/users/1
```

成功响应结构：

```json
{"code":0,"message":"ok","data":{"id":1,"username":"zhangsan","email":"zhangsan@example.com","age":28,"createTime":"2026-12-07T10:03:35"}}
```

## 4、接口清单

| 方法 | 路径 | 说明 | 成功状态 |
| --- | --- | --- | --- |
| POST | `/api/users` | 新增用户 | 201 |
| GET | `/api/users/{id}` | 按 ID 查询 | 200 |
| GET | `/api/users` | 用户列表 | 200 |
| DELETE | `/api/users/{id}` | 删除用户 | 204 |
| GET | `/actuator/health` | 健康检查 | 200 |

异常响应统一为 `{"code":HTTP状态码,"message":"原因","data":{...}}`；参数校验失败时 `data` 里是按字段名归集的提示。

## 5、工程结构

```text
src/main/java/com/example/demo/
├── DemoApplication.java
├── controller/UserController.java
├── service/UserService.java
├── service/impl/UserServiceImpl.java
├── repository/UserRepository.java
├── entity/User.java
├── dto/{UserCreateRequest.java, UserResponse.java, ApiResponse.java}
└── exception/{GlobalExceptionHandler.java, ResourceNotFoundException.java}
src/main/resources/
├── application.yml          # 公共配置
├── application-dev.yml      # 本地开发，root/123456 可由环境变量覆盖
├── application-prod.yml     # 生产环境，全部从环境变量读取
└── schema.sql
db/init.sql                  # 建库脚本
deploy/
├── Dockerfile
├── springboot-demo.service  # systemd 单元
├── nginx.conf               # Nginx 反向代理
└── env.example              # 环境变量模板
```

## 6、关键设计

- 表结构由 `schema.sql` 管理，Hibernate 设为 `ddl-auto: validate`，不在运行时改表。
- `application.yml` 默认 `dev`；生产数据库地址与账号密码全部通过 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` 注入。
- Controller 返回 `UserResponse` DTO，不直接暴露 JPA 实体。
- `create_time` 由数据库默认值生成；Service 在 `saveAndFlush` 后 `refresh`，保证创建接口也能返回该字段。
- 参数校验失败返回 400 并携带字段级提示；资源不存在返回 404；未预期异常返回 500 且服务端记录堆栈。

## 7、测试

```bash
mvn test
# 或完整验证生命周期
mvn clean verify
```

实测结果：`Tests run: 10, Failures: 0, Errors: 0`。

- `UserServiceTest`：Mockito 单元测试，覆盖查询成功/不存在、删除不存在。
- `UserControllerTest`：`@WebMvcTest` + `@MockitoBean`，覆盖创建、查询、参数校验、删除。
- `UserApiIntegrationTest`：随机端口 + 真实 MySQL，覆盖完整 CRUD、校验失败、Actuator 健康检查。

## 8、构建与部署

```bash
# 构建
mvn clean verify
mvn clean package

# 本地运行
java -jar target/springboot-demo-1.0.0.jar

# Linux systemd：复制 deploy/springboot-demo.service 到 /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now springboot-demo

# Nginx：复制 deploy/nginx.conf 到 /etc/nginx/sites-available/springboot-demo
sudo nginx -t && sudo systemctl reload nginx

# Docker：在项目根目录执行
docker build -f deploy/Dockerfile -t springboot-demo:1.0.0 .
docker run -d --name springboot-demo -p 127.0.0.1:8080:8080 \
  --env-file /etc/springboot-demo.env springboot-demo:1.0.0
```

`deploy/env.example` 是环境变量模板，复制后按实际情况填写并设置 `chmod 600`。当前本机未安装 Docker，因此 Docker 镜像构建未在本次验证中执行；JAR 运行、接口、测试与配置均已实测。

## 9、踩坑备忘

1. Windows 下 `spring.sql.init` 默认按平台编码读脚本，中文注释必须显式配置 `encoding: UTF-8`。
2. Surefire 捕获的中文日志会乱码，`pom.xml` 已配置 `-Dfile.encoding=UTF-8`。
3. `create_time` 用数据库默认值 + `insertable=false` 时，JPA 保存后对象里仍是 `null`，需 `saveAndFlush` + `refresh` 才能在创建响应中返回。
4. `@WebMvcTest` 下自定义 `GlobalExceptionHandler` 会被加载，断言错误结构要看 `data` 字段而不是自定义的 `fields`。
5. 生产环境不要开放 MySQL 3306 到公网；Actuator 只暴露 `health,info`。

## 10、生产化建议

- 表结构变更交给 Flyway / Liquibase，发布前备份数据库与配置。
- 敏感信息通过密钥管理或服务注入，不写入 Git 或 Dockerfile。
- 发布前执行 `mvn clean verify`，记录版本号、Git commit 与数据库变更；保留上一稳定版本以便回滚。
- 按实际负载配置 JVM 内存、连接池、线程池和 Nginx 超时；补充 Prometheus/Grafana 监控与告警。
