/**
 * @author https://github.com/zxwk1998/vue-admin-better （不想保留author可删除）
 * @description 登录、获取用户信息、退出登录、清除accessToken逻辑，不建议修改
 */

import { getUserInfo, login, logout } from "@/api/user";
import {
  getAccessToken,
  removeAccessToken,
  setAccessToken,
} from "@/utils/accessToken";
import { resetRouter } from "@/router";
import { title, tokenName } from "@/config";
import { ElMessage } from "element-plus";

function createAvatar(text) {
  const name = (text || "A").slice(0, 2);
  const svg = `<svg xmlns='http://www.w3.org/2000/svg' width='96' height='96'><rect width='100%' height='100%' fill='#409EFF'/><text x='50%' y='54%' dominant-baseline='middle' text-anchor='middle' fill='#fff' font-size='34' font-family='Arial'>${name}</text></svg>`;
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`;
}

const state = () => ({
  accessToken: getAccessToken(),
  username: "",
  avatar: "",
  permissions: [],
  profile: null,
  roleCodes: [],
  menus: [],
});
const getters = {
  accessToken: (state) => state.accessToken,
  username: (state) => state.username,
  avatar: (state) => state.avatar,
  permissions: (state) => state.permissions,
  profile: (state) => state.profile,
  roleCodes: (state) => state.roleCodes,
  menus: (state) => state.menus,
};
const mutations = {
  setAccessToken(state, accessToken) {
    state.accessToken = accessToken;
    setAccessToken(accessToken);
  },
  setUsername(state, username) {
    state.username = username;
  },
  setAvatar(state, avatar) {
    state.avatar = avatar;
  },
  setPermissions(state, permissions) {
    state.permissions = permissions;
  },
  setProfile(state, profile) {
    state.profile = profile;
  },
  setRoleCodes(state, roleCodes) {
    state.roleCodes = roleCodes;
  },
  setMenus(state, menus) {
    state.menus = menus;
  },
};
const actions = {
  setPermissions({ commit }, permissions) {
    commit("setPermissions", permissions);
  },
  async login({ commit }, userInfo) {
    const { data } = await login(userInfo);
    const accessToken = data?.token || data?.[tokenName];
    if (accessToken) {
      commit("setAccessToken", accessToken);
      const hour = new Date().getHours();
      const thisTime =
        hour < 8
          ? "早上好"
          : hour <= 11
          ? "上午好"
          : hour <= 13
          ? "中午好"
          : hour < 18
          ? "下午好"
          : "晚上好";
      ElMessage.success(`欢迎登录${title}，${thisTime}！`);
    } else {
      ElMessage.error(`登录接口异常，未正确返回${tokenName}...`);
    }
  },
  async getUserInfo({ commit, state }) {
    try {
      const { data } = await getUserInfo(state.accessToken);
      if (!data) {
        ElMessage.error("验证失败，请重新登录...");
        return false;
      }
      const roleCodes = Array.isArray(data.roleCodes) ? data.roleCodes : [];
      const menus = Array.isArray(data.menus) ? data.menus : [];
      const permissions = menus
        .map((item) => item.permissionCode)
        .filter(Boolean);
      commit("setPermissions", permissions);
      commit("setUsername", data.nickname || data.username || "管理员");
      commit("setAvatar", createAvatar(data.nickname || data.username || "A"));
      commit("setProfile", data);
      commit("setRoleCodes", roleCodes);
      commit("setMenus", menus);
      return permissions;
    } catch (error) {
      console.error("获取用户信息失败:", error);
      ElMessage.error("获取用户信息失败，请重新登录");
      return false;
    }
  },
  async logout({ dispatch }) {
    await logout();
    await dispatch("resetAccessToken");
    await resetRouter();
    location.reload();
  },
  resetAccessToken({ commit }) {
    commit("setPermissions", []);
    commit("setAccessToken", "");
    commit("setUsername", "");
    commit("setAvatar", "");
    commit("setProfile", null);
    commit("setRoleCodes", []);
    commit("setMenus", []);
    removeAccessToken();
  },
};
export default { state, getters, mutations, actions };
