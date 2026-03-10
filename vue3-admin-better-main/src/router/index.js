import { createRouter, createWebHashHistory } from "vue-router";
import Layout from "@/layouts/index.vue";
import { publicPath } from "@/config";

export const constantRoutes = [
  {
    path: "/login",
    name: "Login",
    component: () => import("@/views/login/index.vue"),
    hidden: true,
  },
  {
    path: "/register",
    component: () => import("@/views/register/index.vue"),
    hidden: true,
  },
  {
    path: "/401",
    name: "401",
    component: () => import("@/views/401.vue"),
    hidden: true,
  },
  {
    path: "/404",
    name: "404",
    component: () => import("@/views/404.vue"),
    hidden: true,
  },
];

export const asyncRoutes = [
  {
    path: "/",
    redirect: "/dashboard",
    hidden: true,
  },
  {
    path: "/dashboard",
    component: Layout,
    children: [
      {
        path: "",
        name: "Dashboard",
        component: () => import("@/views/dashboard/index.vue"),
        meta: {
          title: "工作台",
          icon: "chart-pie",
          affix: true,
          permissions: ["dashboard:view"],
        },
      },
    ],
  },
  {
    path: "/users",
    component: Layout,
    children: [
      {
        path: "",
        name: "Users",
        component: () => import("@/views/users/index.vue"),
        meta: {
          title: "用户管理",
          icon: "users",
          permissions: ["user:view"],
        },
      },
    ],
  },
  {
    path: "/runners",
    component: Layout,
    children: [
      {
        path: "",
        name: "Runners",
        component: () => import("@/views/runners/index.vue"),
        meta: {
          title: "跑腿员管理",
          icon: "marker",
          permissions: ["runner:view"],
        },
      },
    ],
  },
  {
    path: "/orders",
    component: Layout,
    children: [
      {
        path: "",
        name: "Orders",
        component: () => import("@/views/orders/index.vue"),
        meta: {
          title: "订单管理",
          icon: "shopping-cart",
          permissions: ["order:view"],
        },
      },
    ],
  },
  {
    path: "/complaints",
    component: Layout,
    children: [
      {
        path: "",
        name: "Complaints",
        component: () => import("@/views/complaints/index.vue"),
        meta: {
          title: "售后管理",
          icon: "comments",
          permissions: ["complaint:view"],
        },
      },
    ],
  },
  {
    path: "/finance",
    component: Layout,
    children: [
      {
        path: "",
        name: "Finance",
        component: () => import("@/views/finance/index.vue"),
        meta: {
          title: "财务结算",
          icon: "credit-card",
          permissions: ["finance:view"],
        },
      },
    ],
  },
  {
    path: "/config",
    component: Layout,
    children: [
      {
        path: "",
        name: "Config",
        component: () => import("@/views/config/index.vue"),
        meta: {
          title: "基础配置",
          icon: "cogs",
          permissions: ["config:view"],
        },
      },
    ],
  },
  {
    path: "/coupons",
    component: Layout,
    children: [
      {
        path: "",
        name: "Coupons",
        component: () => import("@/views/coupons/index.vue"),
        meta: {
          title: "营销运营",
          icon: "bell",
          permissions: ["coupon:view"],
        },
      },
    ],
  },
  {
    path: "/system",
    component: Layout,
    children: [
      {
        path: "",
        name: "System",
        component: () => import("@/views/system/index.vue"),
        meta: {
          title: "系统管理",
          icon: "user-cog",
          permissions: ["system:view"],
        },
      },
    ],
  },
  {
    path: "/:pathMatch(.*)*",
    redirect: "/404",
    hidden: true,
  },
];

const router = createRouter({
  history: createWebHashHistory(publicPath),
  routes: constantRoutes,
  scrollBehavior(_to, _from, savedPosition) {
    return savedPosition || { top: 0 };
  },
});

export function resetRouter() {
  try {
    router.getRoutes().forEach((route) => {
      const { name } = route;
      if (name && !["Login", "401", "404"].includes(name)) {
        router.hasRoute(name) && router.removeRoute(name);
      }
    });
  } catch (error) {
    window.location.reload();
  }
}

export default router;
