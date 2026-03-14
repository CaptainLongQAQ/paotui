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

  window.addEventListener(
    "error",
    (event) => {
      if (shouldIgnoreResizeObserverError(event?.message)) {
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
