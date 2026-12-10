[English](#english) | [中文](#中文)

<a id="english"></a>
# English

## 1. Project Overview

**System-Analysis-Project** is a dormitory check-out management system developed for a university System Analysis and Design course. It lets a dormitory manager review student check-out applications, inspect the cleanliness photos students upload, request on-site inspections, record damage evidence, confirm key return, and close the check-out process.

The system is built with Spring Boot and a browser-based interface. It uses an in-memory mock repository (`MockDataRepository`) instead of a persistent database, so data resets when the application restarts.

## 2. Objectives

- Manage dormitory check-out applications and their review records in one place.
- Provide a clear, consistent review workflow for dormitory managers.
- Support status transitions: initial review, return, on-site inspection, key return, and approval.
- Revoke the student's dormitory gate access and remove the student's bed assignment when a check-out is completed.
- Demonstrate system analysis concepts through a working application: use cases, state transitions, class relationships, and REST API design.
- Verify review rules and API behavior with automated Spring tests.

## 3. System Functions

- Search applications by student ID (an unknown ID returns a "not found" error).
- Filter applications by status.
- Review the dormitory photos submitted by students; click a photo to enlarge it in a lightbox, or open the original in a new tab.
- Application list shows student, bed and bed status, gate-access badge, submit time, status, notes / return reasons, and number of attachments; click a row to open the detail page.
- Detail page shows applicant info, dormitory / room / bed, reviewer, damage and key-lost flags, and the on-site evidence photos.
- Pass the initial review and move the application to key return.
- Return an application with one or more reasons: `FLOOR_NOT_CLEANED`, `TRASH_NOT_REMOVED`, `MATTRESS_DIRTY`, `UNCLEAR_PHOTO`, `OTHER` (at least one must be selected).
- Request an on-site inspection with an explanatory note.
- Record the on-site result. If damage is reported, **at least one evidence photo is required**.
- Confirm normal key return or key loss.
- Revoke the student's gate access and remove the bed assignment when the check-out is completed.
- Validate uploaded files: only `.jpg`, `.jpeg`, `.png`, `.gif`, `.webp` images are accepted.
- Simulated notifications: messages to students (initial review passed, application returned, on-site check done, check-out completed) are **printed to the application log only**; no real email is sent.

### Application statuses

| Status | Meaning |
|---|---|
| `PENDING` | Pending initial review |
| `RETURNED` | Application returned |
| `ONSITE_CHECK_REQUIRED` | On-site inspection required |
| `READY_TO_RETURN_KEY` | Waiting for key return |
| `APPROVED` | Approved and closed |

## 4. REST API

Base path: `/api/manager/checkouts`

| Method | Path | Description |
|---|---|---|
| GET | `/` | List applications (optional `?studentId=`) |
| GET | `/{id}` | Get one application |
| GET | `/dorm` | Dormitory information |
| GET | `/gate-access/{studentId}` | Check a student's gate access |
| POST | `/{id}/pass` | Pass initial review |
| POST | `/{id}/return` | Return application (body: `returnReasons`) |
| POST | `/{id}/onsite-require` | Request on-site check (body: `note`) |
| POST | `/{id}/onsite-result` | Submit on-site result (body: `hasDamage`, `evidPhotoUrls`) |
| POST | `/{id}/return-key` | Confirm key return (body: `isKeyLost`) |
| POST | `/upload` | Upload an image (form field: `file`) |

Error mapping: not found → `404`, invalid state → `409`, invalid input → `400`.

## 5. Folder Structure

```text
System-Analysis-Project/
├── .mvn/wrapper/maven-wrapper.properties
├── src/
│   ├── main/
│   │   ├── java/com/dorm/checkout/
│   │   │   ├── controller/        # REST controller
│   │   │   ├── model/             # Domain classes
│   │   │   │   └── enums/
│   │   │   ├── repository/        # MockDataRepository
│   │   │   ├── service/           # ManagerReviewService
│   │   │   └── CheckoutApplication.java
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── images/        # Sample check-out photos
│   │       │   ├── app.js
│   │       │   ├── detail.html
│   │       │   └── index.html
│   │       └── application.properties
│   └── test/java/com/dorm/checkout/CheckoutApplicationTests.java
├── testImage/                     # Damage evidence sample images
├── mvnw / mvnw.cmd
└── pom.xml
```

## 6. Mock Data

On startup `MockDataRepository` creates:

- 1 dormitory (D01, 第一男生宿舍) with 2 rooms and 8 beds
- 8 students (S1101 – S1108)
- 1 default manager (王大明, M001)
- 8 sample applications (APP-001 – APP-008): 5 pending, 1 on-site check required, 1 waiting for key return, 1 returned

> There is no login or authentication; the manager is hard-coded.

## 7. Tools and Technologies

- Java 17
- Spring Boot 4.2.0 (Spring Web)
- Maven 3.10.2 via Maven Wrapper
- JUnit 5, Spring Boot Test, MockMvc
- HTML, JavaScript, Tailwind CSS (CDN)
- Git and GitHub

## 8. Installation and Usage

### Prerequisites

- JDK 17 or newer
- Internet access (Maven dependencies and the Tailwind CSS CDN)

### Run

macOS / Linux:

```bash
./mvnw spring-boot:run
```

Windows:

```bat
.\mvnw.cmd spring-boot:run
```

Then open: <http://localhost:8080/index.html>

### Test

```bash
./mvnw test
```

### Notes

- Uploaded images are saved to an `uploads/` folder in the working directory.
- Data lives in memory and resets on every restart.

---

<a id="中文"></a>
# 中文

## 1. 專案簡介

**System-Analysis-Project** 是大學「系統分析與設計」課程的宿舍退宿管理系統專題。宿管人員可透過系統審核學生的退宿申請、檢視學生上傳的清潔照片、要求現場檢查、記錄損毀舉證、確認鑰匙歸還，並完成退宿結案。

系統以 Spring Boot 搭配瀏覽器介面實作，使用記憶體內的模擬資料儲存庫（`MockDataRepository`），未連接持久化資料庫，因此應用程式重新啟動後資料會重置。

## 2. 專案目標

- 集中管理退宿申請與審核紀錄。
- 為宿管人員提供清楚一致的審核流程。
- 支援初審、退回、現場檢查、歸還鑰匙與核准結案等狀態轉換。
- 退宿完成時，註銷學生的宿舍門禁權限並解除其床位綁定。
- 以可運作的應用程式展示系統分析概念：使用案例、狀態轉換、類別關係與 REST API 設計。
- 以自動化 Spring 測試驗證審核規則與 API 行為。

## 3. 系統功能

- 依學號搜尋申請（查無學號時回報找不到資料）。
- 依審核狀態篩選申請。
- 檢視學生上傳的宿舍照片；點擊照片可放大檢視，也可在新分頁開啟原圖。
- 申請列表顯示學生、床位與床位狀態、門禁權限標籤、送出時間、審核狀態、備註／退件原因及附件數量；點擊列即可進入詳情頁。
- 詳情頁顯示申請人資料、宿舍／房號／床位、負責宿管、設備損壞與鑰匙遺失註記，以及現場檢查舉證照片。
- 通過初審，轉入歸還鑰匙階段。
- 以一項或多項原因退回申請：`FLOOR_NOT_CLEANED`、`TRASH_NOT_REMOVED`、`MATTRESS_DIRTY`、`UNCLEAR_PHOTO`、`OTHER`（至少須勾選一項）。
- 要求現場檢查並填寫備註。
- 登錄現場檢查結果；若回報設備損毀，**必須至少上傳一張舉證照片**。
- 確認鑰匙正常歸還或遺失。
- 退宿完成時，註銷學生門禁權限並解除床位綁定。
- 驗證上傳檔案：僅接受 `.jpg`、`.jpeg`、`.png`、`.gif`、`.webp` 圖片。
- 模擬通知：初審通過、申請退回、現場檢查完成、退宿完成時，通知內容**僅輸出到應用程式 log**，不會真的寄信。

### 申請狀態

| 狀態 | 說明 |
|---|---|
| `PENDING` | 待初審 |
| `RETURNED` | 申請已退回 |
| `ONSITE_CHECK_REQUIRED` | 需現場檢查 |
| `READY_TO_RETURN_KEY` | 待歸還鑰匙 |
| `APPROVED` | 已核准結案 |

## 4. REST API

基底路徑：`/api/manager/checkouts`

| 方法 | 路徑 | 說明 |
|---|---|---|
| GET | `/` | 查詢申請列表（可加 `?studentId=`） |
| GET | `/{id}` | 查詢單筆申請 |
| GET | `/dorm` | 宿舍資料 |
| GET | `/gate-access/{studentId}` | 查詢學生門禁權限 |
| POST | `/{id}/pass` | 通過初審 |
| POST | `/{id}/return` | 退回申請（body：`returnReasons`） |
| POST | `/{id}/onsite-require` | 要求現場檢查（body：`note`） |
| POST | `/{id}/onsite-result` | 登錄現場檢查結果（body：`hasDamage`、`evidPhotoUrls`） |
| POST | `/{id}/return-key` | 確認鑰匙歸還（body：`isKeyLost`） |
| POST | `/upload` | 上傳圖片（表單欄位：`file`） |

錯誤對應：找不到資料 → `404`，狀態不允許 → `409`，輸入不合法 → `400`。

## 5. 資料夾結構

```text
System-Analysis-Project/
├── .mvn/wrapper/maven-wrapper.properties
├── src/
│   ├── main/
│   │   ├── java/com/dorm/checkout/
│   │   │   ├── controller/        # REST 控制器
│   │   │   ├── model/             # 領域模型
│   │   │   │   └── enums/
│   │   │   ├── repository/        # MockDataRepository
│   │   │   ├── service/           # ManagerReviewService
│   │   │   └── CheckoutApplication.java
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── images/        # 範例退宿照片
│   │       │   ├── app.js
│   │       │   ├── detail.html
│   │       │   └── index.html
│   │       └── application.properties
│   └── test/java/com/dorm/checkout/CheckoutApplicationTests.java
├── testImage/                     # 損毀舉證範例圖片
├── mvnw / mvnw.cmd
└── pom.xml
```

## 6. 模擬資料

應用程式啟動時，`MockDataRepository` 會建立：

- 1 間宿舍（D01，第一男生宿舍），含 2 間房、8 個床位
- 8 位學生（S1101 – S1108）
- 1 位預設宿管（王大明，M001）
- 8 筆範例申請（APP-001 – APP-008）：5 筆待初審、1 筆需現場檢查、1 筆待歸還鑰匙、1 筆已退回

> 系統沒有登入或身分驗證機制，宿管為固定寫死的預設人員。

## 7. 使用工具與技術

- Java 17
- Spring Boot 4.2.0（Spring Web）
- Maven 3.10.2（透過 Maven Wrapper）
- JUnit 5、Spring Boot Test、MockMvc
- HTML、JavaScript、Tailwind CSS（CDN）
- Git 與 GitHub

## 8. 安裝與使用方式

### 必要環境

- JDK 17 或更新版本
- Visual Studio Code 
- 網路連線（下載 Maven 套件與載入 Tailwind CSS CDN）

### 啟動

下載並解壓縮「2026期末專題第11組.zip」，於VS Code 開啟 「2026期末專題第11組」資料夾，並打開軟體內建的終端機（Terminal）根據情況輸入以下指令

macOS / Linux：

```bash
./mvnw spring-boot:run
```

Windows：

```bat
.\mvnw.cmd spring-boot:run
```

啟動後於瀏覽器開啟：<http://localhost:8080/index.html>

### 執行測試

```bash
./mvnw test
```

### 注意事項

- 上傳的圖片會存放在執行目錄下的 `uploads/` 資料夾。
- 資料儲存在記憶體中，每次重新啟動都會重置。
