// src/services/auth-header.js
// 用於取得存儲的 JWT Token 並添加到 Header
export default function authHeader() {
  let user = JSON.parse(localStorage.getItem('user'));

  if (user && user.token) {
    return { Authorization: 'Bearer ' + user.token };
  } else {
    return {};
  }
}
