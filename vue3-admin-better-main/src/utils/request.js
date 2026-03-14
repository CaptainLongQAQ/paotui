import axios from "axios";
import {
  baseURL,
  contentType,
  debounce,
  invalidCode,
  loginInterception,
  noPermissionCode,
  requestTimeout,
  successCode,
} from "@/config";
import store from "@/store";
import qs from "qs";
import router from "@/router";
import { isArray } from "@/utils/validate";
import { ElLoading, ElMessage } from "element-plus";

let loadingInstance;

const isPlainObject = (value) =>
  Object.prototype.toString.call(value) === "[object Object]";

const handleCode = (code, msg) => {
  const currentPath = router.currentRoute?.value?.path || "";
  const currentFullPath = router.currentRoute?.value?.fullPath || "/";

  switch (code) {
    case 401:
    case invalidCode:
      ElMessage.error(msg || "登录状态已失效，请重新登录");
      store.dispatch("user/resetAccessToken");
      if (loginInterception && currentPath !== "/login") {
        router
          .push({
            path: "/login",
            query: { redirect: currentFullPath || "/" },
          })
          .catch(() => {});
      }
      break;
    case 403:
    case noPermissionCode:
      router.push({ path: "/401" }).catch(() => {});
      break;
    default:
      ElMessage.error(msg || `后端接口${code}异常`);
      break;
  }
};

const retryConfig = {
  retry: 3,
  retryDelay: 1000,
};

const instance = axios.create({
  baseURL,
  timeout: requestTimeout,
  headers: {
    "Content-Type": contentType,
  },
});

instance.defaults.retry = retryConfig.retry;
instance.defaults.retryDelay = retryConfig.retryDelay;

instance.interceptors.request.use(
  (config) => {
    if (store.state.user.accessToken) {
      config.headers.Authorization = `Bearer ${store.state.user.accessToken}`;
    }

    if (isPlainObject(config.params)) {
      config.params = Object.fromEntries(
        Object.entries(config.params).filter(
          ([, value]) => value !== undefined && value !== null && value !== ""
        )
      );
    }

    if (isPlainObject(config.data)) {
      config.data = Object.fromEntries(
        Object.entries(config.data).filter(
          ([, value]) => value !== undefined && value !== null && value !== ""
        )
      );
    }

    if (
      config.data &&
      config.headers["Content-Type"] ===
        "application/x-www-form-urlencoded;charset=UTF-8"
    ) {
      config.data = qs.stringify(config.data);
    }

    if (debounce.some((item) => config.url.includes(item))) {
      loadingInstance = ElLoading.service();
    }

    return config;
  },
  (error) => Promise.reject(error)
);

instance.interceptors.response.use(
  (response) => {
    if (loadingInstance) loadingInstance.close();

    const { data, config } = response;
    if (data === undefined || data === null) {
      ElMessage.error("后端接口返回数据为空");
      return Promise.reject("后端接口返回数据为空");
    }

    const code = data.code !== undefined ? data.code : null;
    const msg =
      data.msg !== undefined
        ? data.msg
        : data.message !== undefined
        ? data.message
        : "未知错误";

    const codeVerificationArray = isArray(successCode)
      ? [...successCode]
      : [...[successCode]];

    if (code !== null && codeVerificationArray.includes(code)) {
      return data;
    }

    handleCode(code, msg);
    return Promise.reject(
      `vue-admin-better请求异常拦截:${JSON.stringify({
        url: config.url,
        code,
        msg,
      })}` || "Error"
    );
  },
  (error) => {
    if (loadingInstance) loadingInstance.close();

    const { config } = error;
    if (config && config.retry) {
      config.__retryCount = config.__retryCount || 0;
      if (config.__retryCount < config.retry) {
        config.__retryCount += 1;
        const backoff = new Promise((resolve) => {
          setTimeout(() => resolve(), config.retryDelay || 1000);
        });
        return backoff.then(() => instance(config));
      }
    }

    if (!error) {
      ElMessage.error("发生未知错误");
      return Promise.reject("发生未知错误");
    }

    const { response, message } = error;
    if (response && response.data) {
      const { status, data } = response;
      handleCode(status, data.message || data.msg || message || "未知错误");
      return Promise.reject(error);
    }

    let errorMsg = "后端接口未知异常";
    if (message) {
      if (message === "Network Error") {
        errorMsg = "后端接口连接异常";
      } else if (message.includes("timeout")) {
        errorMsg = "后端接口请求超时";
      } else if (message.includes("Request failed with status code")) {
        const code = message.substr(message.length - 3);
        errorMsg = `后端接口${code}异常`;
      }
    }
    ElMessage.error(errorMsg);
    return Promise.reject(error);
  }
);

export default instance;
