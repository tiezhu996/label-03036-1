# 公交营运车队考勤管理系统 - 项目设计文档

## 系统架构

```mermaid
flowchart TD
    subgraph Frontend["前端 (Port 8081)"]
        UI[Vue 3 + Element Plus]
        Store[Pinia Store]
        API[Axios API Layer]
    end
    
    subgraph Backend["后端 (Port 8080)"]
        Controller[Controller Layer]
        Service[Service Layer]
        Mapper[MyBatis Mapper]
        Entity[Entity Layer]
    end
    
    subgraph Database["数据库"]
        MySQL[(MySQL 8.0)]
    end
    
    subgraph Infrastructure["基础设施"]
        Nginx[Nginx Proxy]
        Docker[Docker Compose]
    end
    
    UI --> Store
    Store --> API
    API --> Nginx
    Nginx --> Controller
    Controller --> Service
    Service --> Mapper
    Mapper --> MySQL
```

## ER 图

```mermaid
erDiagram
    ACCOUNT ||--o{ MODULE_PERMISSION : has
    ACCOUNT ||--o{ ROUTE_PERMISSION : has
    STAFF ||--o{ DAILY_ATTENDANCE : records
    STAFF ||--o{ MONTHLY_SUMMARY : summarizes
    STAFF ||--o{ SCHEDULE : schedules
    
    ACCOUNT {
        bigint id PK
        varchar username UK
        varchar password
        varchar role
        boolean is_admin
        datetime created_at
        datetime updated_at
    }
    
    MODULE_PERMISSION {
        bigint id PK
        bigint account_id FK
        varchar module_name
        boolean can_view
        boolean can_edit
        boolean can_delete
    }
    
    ROUTE_PERMISSION {
        bigint id PK
        bigint account_id FK
        varchar route_name
    }
    
    STAFF {
        bigint id PK
        varchar name
        varchar staff_number UK
        varchar employee_id UK
        varchar assigned_route
        datetime created_at
        datetime updated_at
    }
    
    DAILY_ATTENDANCE {
        bigint id PK
        date attendance_date
        varchar route
        varchar vehicle_number
        varchar route_sign
        varchar staff_number FK
        varchar shift_type
        time report_time
        time stop_time
        time departure_time
        time arrival_time
        int meal_time
        int maintenance_time
        int other_time
        decimal daily_work_hours
    }
    
    MONTHLY_SUMMARY {
        bigint id PK
        varchar staff_number FK
        int year
        int month
        decimal total_work_hours
        int late_count
        int early_leave_count
        int absence_count
        varchar attendance_symbols
    }
    
    SCHEDULE {
        bigint id PK
        date schedule_date
        varchar route
        varchar route_sign
        varchar staff_number FK
        time report_time
    }
```

## 接口清单

### AuthController - 认证接口

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/auth/login | 用户登录 |
| POST | /api/auth/logout | 用户登出 |
| GET | /api/auth/current | 获取当前用户信息 |

### AccountController - 账号管理接口

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/account | 分页查询账号列表 |
| GET | /api/account/{id} | 获取账号详情 |
| POST | /api/account | 创建账号 |
| PUT | /api/account/{id} | 更新账号 |
| DELETE | /api/account/{id} | 删除账号 |
| PUT | /api/account/{id}/password | 修改密码 |
| PUT | /api/account/{id}/permissions | 更新权限 |

### StaffController - 人员信息接口

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/staff | 分页查询人员列表 |
| GET | /api/staff/{id} | 获取人员详情 |
| POST | /api/staff | 创建人员 |
| PUT | /api/staff/{id} | 更新人员 |
| DELETE | /api/staff/{id} | 删除人员 |
| POST | /api/staff/import | 批量导入 |
| GET | /api/staff/export | 导出数据 |
| GET | /api/staff/template | 下载模板 |

### DailyAttendanceController - 今日考勤接口

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/daily-attendance | 分页查询考勤记录 |
| GET | /api/daily-attendance/{id} | 获取考勤详情 |
| PUT | /api/daily-attendance/{id} | 更新考勤记录 |
| POST | /api/daily-attendance/import | 批量导入 |
| GET | /api/daily-attendance/export | 导出数据 |
| GET | /api/daily-attendance/template | 下载模板 |
| GET | /api/daily-attendance/routes | 获取线路列表 |

### MonthlySummaryController - 月度汇总接口

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/monthly-summary | 分页查询月度汇总 |
| GET | /api/monthly-summary/statistics | 获取统计数据 |
| POST | /api/monthly-summary/import | 批量导入 |
| GET | /api/monthly-summary/export | 导出数据 |
| GET | /api/monthly-summary/template | 下载模板 |
| POST | /api/monthly-summary/aggregate | 汇总计算 |

### ScheduleController - 隔天班头接口

| 方法 | 路径 | 描述 |
|------|------|------|
| GET | /api/schedule | 分页查询排班计划 |
| DELETE | /api/schedule/{id} | 删除排班记录 |
| POST | /api/schedule/import | 批量导入 |
| GET | /api/schedule/template | 下载模板 |

## UI/UX 规范

### 配色方案

| 用途 | 色值 | 说明 |
|------|------|------|
| 主背景色 | #F5F7FA | 冷调浅灰 |
| 卡片面板 | #FFFFFF | 纯白基底 |
| 主功能色 | #FF7A45 | 低饱和橙 |
| 成功色 | #52C41A | 清新绿 |
| 错误色 | #F5222D | 低饱和红 |
| 文本主色 | #333333 | 纯黑弱化 |
| 文本次色 | #8C8C8C | 中性灰 |
| 边框分割 | #EEEEEE | 极简分割 |

### 布局规范

- 左侧固定导航栏：200px 宽度
- 卡片圆角：8px
- 间距规范：8px / 16px / 24px
- 表格边框：1px solid #EEEEEE

### 交互规范

- 按钮 Hover 效果：明度 +10%-15%
- 按钮 Active 效果：明度 -20%-25%
- 操作反馈：Toast 提示（成功/失败）
- 确认操作：MessageBox 确认框
