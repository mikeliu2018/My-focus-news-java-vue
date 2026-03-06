# My Focus News (Java 版)

## 專案目的
本專案旨在打造一個高效、易用且功能豐富的新聞聚合平台，讓用戶能夠輕鬆獲取最新的新聞資訊，並提供個性化的閱讀體驗。
原代碼庫參考 My-focus-news，但進行了大幅度的重構與優化，以提升性能和用戶體驗。
本專案特別強調前後端分離的架構設計，確保系統的可維護性和擴展性。
通過引入現代化的前端技術和後端框架，實現了更流暢的用戶界面和更穩定的數據處理能力。
最終目標是為用戶提供一個集成多種新聞來源、支持個性化推薦和高效搜索的綜合新聞平台。

## 專案架構
本專案採用前後端分離架構，透過 RESTful API 與 Server-Sent Events (SSE) 進行資料溝通：

* **前端 (Frontend)**
  * 框架：Vue 3 + Vite
  * UI 組件庫：Ant Design Vue
  * 核心功能：展示新聞列表（支援分頁/無限滾動切換）、搜索過濾、會員登入/註冊。
* **後端 (Backend)**
  * 語言/框架：Java 17+ / Spring Boot 3
  * 認證與授權：Spring Security + JWT
  * API 擴展模式：部份頁面同時支援 REST API (Vue 取用) 以及 HTMX 渲染回傳 (傳統 SSR 混合應用)。
* **資料庫 (Database)**
  * 本地資料庫：SQLite (資料儲存於 `data/` 目錄下)
* **部署 (Deployment)**
  * 開發環境：Docker Compose
  * 透過背景排程定期自動抓取 RSS (如中央社等) 來源。

## 開發環境建置

### 1. 先決條件
* Docker
* Docker Compose

### 2. 環境變數設定
* 請確認 `backend/src/main/resources/application.properties` 中的連線字串：`spring.datasource.url=jdbc:sqlite:../data/news_app.db`
* 確保專案根目錄下的 `data/` 目錄擁有寫入權限，供 SQLite 初始化資料庫使用。
* 本專案完全基於 Docker 環境運行，無需在本地安裝 JDK 以及 Node.js。

### 3. Docker Compose 快速啟動
本專案設定了多個 Docker Compose Profiles 來方便開發與部署。在專案根目錄可透過 `Makefile` 執行：

* **啟動開發環境** (方便前端熱重載與除錯)：
```bash
make dev
```
* **啟動生產環境** (前端透過 Nginx 提供編譯後靜態檔)：
```bash
make prod
```
* **同時啟動**：
```bash
make both
```
* **關閉並移除所有容器 (包含附帶 Profile 的容器)**：
```bash
make down
```

啟動後：
- **前端伺服器 (Nginx)**：可透過瀏覽器訪問 `http://localhost:8081` (Nginx 會自動提供打包後的靜態檔案，並代理 API 請求，設定可見 `frontend/nginx.conf`)。如果在開發模式 (`make dev`)，則會直接啟動 Vite Server 暴露外部存取。
- **後端 API / SSE 端點**：所有的 `/api` 請求會自動經過 Nginx 或 Vite 代理至後端 `8080` 端口。

## 部署與運行原理 (前端)
本專案的 `frontend/Dockerfile` 採用兩階段構建：
1. **構建階段 (Builder)**：基於 Node.js 執行 `npm install` 與 `npm run build`，編譯出純靜態檔案放置於 `dist`。
2. **伺服階段 (Nginx)**：將產生的靜態檔案複製到輕量化的 Nginx 容器中，並使用自訂的 `nginx.conf` 將所有 `/api/*` 開頭的流量反向代理到後端服務器（特別支援關閉緩存等機制以維持 SSE 即時連線），其餘路徑則交由 Vue Router 處理 (SPA Fallback)。

## 開發流程
1. **資料抓取**：系統會透過排程自動或由後端 API 手動觸發從中央社等 RSS 源抓取最新新聞。
2. **資料儲存**：新聞資料正規化後存入本地 SQLite 資料庫。
3. **前端互動**：用戶可以通過前端界面進行新聞瀏覽、搜索和個性化設置。列表支援普通分頁與 HTMX 無限滾動模式。
4. **即時同步**：後端處理新聞更新時，會透過 SSE (Server-Sent Events) 發送即時狀態到前端。

