# 第一階段：構建前端靜態檔案
FROM node:18-alpine AS builder
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

# 第二階段：配置 Nginx 與伺服部署
FROM nginx:alpine
# 將建置的靜態檔案移至 Nginx 資料夾
COPY --from=builder /app/dist /usr/share/nginx/html
# 替換 Nginx 預設設定檔
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 8081
CMD ["nginx", "-g", "daemon off;"]
