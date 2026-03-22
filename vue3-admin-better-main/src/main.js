import { createApp } from "vue";
import App from "./App.vue";
import router from "./router";
import store from "@/store";
import plugins from "./plugins";
import { printLayoutsInfo } from "@/utils/printInfo";
import { registerLayoutComponents } from "@/layouts/export";
import eventBus from "@/utils/eventBus";
import { title } from "@/config";
import "@/config/permission";

const isDev =
  typeof process !== "undefined" &&
  process?.env?.NODE_ENV === "development";

if (isDev && typeof window !== "undefined") {
  const resizeObserverErrors = [
    "ResizeObserver loop completed with undelivered notifications.",
    "ResizeObserver loop limit exceeded",
  ];
  const shouldIgnoreResizeObserverError = (message) =>
    resizeObserverErrors.some((item) => String(message || "").includes(item));

  if (typeof window.ResizeObserver !== "undefined") {
    const NativeResizeObserver = window.ResizeObserver;
    window.ResizeObserver = class extends NativeResizeObserver {
      constructor(callback) {
        super((entries, observer) => {
          window.requestAnimationFrame(() => callback(entries, observer));
        });
      }
    };
  }

  const rawConsoleError = window.console.error;
  window.console.error = (...args) => {
    const message = args
      .map((item) =>
        typeof item === "string" ? item : item?.message || String(item)
      )
      .join(" ");
    if (shouldIgnoreResizeObserverError(message)) {
      return;
    }
    rawConsoleError(...args);
  };

  window.addEventListener(
    "error",
    (event) => {
      const message = event?.message || event?.error?.message || "";
      if (shouldIgnoreResizeObserverError(message)) {
        event.preventDefault();
        event.stopImmediatePropagation();
      }
    },
    true
  );
  window.addEventListener("unhandledrejection", (event) => {
    const reason = event?.reason;
    const message =
      typeof reason === "string" ? reason : reason?.message || "";
    if (shouldIgnoreResizeObserverError(message)) {
      event.preventDefault();
    }
  });
}

const app = createApp(App);

app.use(store);
app.use(router);
plugins(app);
registerLayoutComponents(app);

app.config.globalProperties.$eventBus = eventBus;
app.config.globalProperties.$baseTitle = title;

window.$eventBus = eventBus;
window.$baseTitle = title;

printLayoutsInfo();
app.mount("#vue-admin-better");
