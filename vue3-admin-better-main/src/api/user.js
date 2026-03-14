import request from "@/utils/request";

export async function login(data) {
  return request({
    url: "/auth/login",
    method: "post",
    data,
  });
}

export function getLoginCaptcha() {
  return request({
    url: "/auth/captcha",
    method: "get",
  });
}

export function getUserInfo() {
  return request({
    url: "/auth/me",
    method: "get",
  });
}

export function logout() {
  return request({
    url: "/auth/logout",
    method: "post",
  });
}

export function register() {
  return request({
    url: "/register",
    method: "post",
  });
}
