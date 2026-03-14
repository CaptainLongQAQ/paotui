<template>
  <div class="login-container">
    <div class="login-box">
      <div class="login-form-container">
        <div class="logo-container">
          <h2 class="welcome-text">欢迎回来</h2>
          <h3 class="system-title">{{ title }}</h3>
        </div>

        <el-form
          ref="loginForm"
          :model="form"
          :rules="rules"
          class="login-form"
          action="javascript:void(0)"
          method="post"
          @submit.prevent
          @keydown.enter.prevent="handleLogin"
        >
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入用户名"
              tabindex="1"
              type="text"
              @keydown.enter.prevent="handleLogin"
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              :key="passwordType"
              ref="password"
              v-model="form.password"
              :type="passwordType"
              tabindex="2"
              placeholder="请输入密码"
              @keyup.enter="handleLogin"
              @keydown.enter.prevent="handleLogin"
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
            </el-input>
            <span class="show-pwd" @click="showPwd">
              <el-icon v-if="passwordType === 'password'">
                <Hide />
              </el-icon>
              <el-icon v-else>
                <View />
              </el-icon>
            </span>
          </el-form-item>

          <el-form-item prop="captchaCode">
            <div class="captcha-row">
              <el-input
                v-model="form.captchaCode"
                placeholder="请输入验证码"
                tabindex="3"
                @keydown.enter.prevent="handleLogin"
              />
              <div class="captcha-image-box" @click="loadCaptcha">
                <img :src="captchaImage" class="captcha-image" alt="验证码" />
              </div>
            </div>
          </el-form-item>

          <div class="form-actions">
            <el-checkbox v-model="rememberMe">记住我</el-checkbox>
            <span class="forgot-password" @click="loadCaptcha">看不清？点击刷新</span>
          </div>

          <el-button
            :loading="loading"
            type="primary"
            native-type="button"
            class="login-button"
            @click.prevent="handleLogin"
          >
            登录
          </el-button>

          <div class="register-link">
            <span>默认账号：</span>
            <span class="create-account">admin / admin123456</span>
          </div>
        </el-form>
      </div>

      <div class="login-image">
        <div class="overlay">
          <h2 class="slogan">高效 · 规范 · 可视化</h2>
          <p class="description">校园跑腿后台运营与配置管理平台</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, toRefs, onMounted, computed, nextTick } from "vue";
import { useRouter } from "vue-router";
import { useStore } from "vuex";
import { title } from "@/config";
import { isPassword } from "@/utils/validate";
import { getLoginCaptcha } from "@/api/user";
import { ElMessage } from "element-plus";
import { Hide, View, User, Lock } from "@element-plus/icons-vue";

const router = useRouter();
const store = useStore();

const state = reactive({
  form: {
    username: "admin",
    password: "admin123456",
    captchaCode: "",
    captchaId: "",
  },
  rules: {
    username: [{ required: true, trigger: "blur", message: "请输入用户名" }],
    password: [
      { required: true, trigger: "blur", message: "请输入密码" },
      {
        validator: (_rule, value, callback) => {
          if (!isPassword(value)) {
            callback(new Error("密码长度必须大于等于6位"));
            return;
          }
          callback();
        },
        trigger: "blur",
      },
    ],
    captchaCode: [{ required: true, trigger: "blur", message: "请输入验证码" }],
  },
  loading: false,
  passwordType: "password",
  redirect: undefined,
  captchaImage: "",
});

const loginForm = ref(null);
const password = ref(null);
const rememberMe = ref(false);

const otherQuery = computed(() =>
  Object.keys(router.currentRoute.value.query).reduce((accumulator, key) => {
    if (key !== "redirect") {
      accumulator[key] = router.currentRoute.value.query[key];
    }
    return accumulator;
  }, {})
);

const showPwd = () => {
  state.passwordType = state.passwordType === "password" ? "" : "password";
  nextTick(() => {
    password.value?.focus();
  });
};

const loadCaptcha = async () => {
  try {
    const { data } = await getLoginCaptcha();
    state.form.captchaId = data?.captchaId || "";
    state.captchaImage = data?.captchaImage || "";
    state.form.captchaCode = "";
  } catch (error) {
    console.error("加载验证码失败:", error);
    ElMessage.error("验证码加载失败，请稍后重试");
  }
};

const handleLogin = (event) => {
  event?.preventDefault?.();
  event?.stopPropagation?.();
  loginForm.value?.validate(async (valid) => {
    if (!valid) return;
    if (!isPassword(state.form.password)) {
      ElMessage.error("密码长度必须大于等于6位");
      return;
    }
    if (!state.form.captchaId) {
      ElMessage.error("验证码已失效，请刷新后重试");
      await loadCaptcha();
      return;
    }

    state.loading = true;
    try {
      await store.dispatch("user/login", { ...state.form });
      const { query } = router.currentRoute.value;
      const targetPath = query.redirect || "/";
      router.replace({
        path: targetPath,
        query: otherQuery.value,
      });
    } catch (error) {
      console.error("登录失败:", error);
      ElMessage.error(error.message || "登录失败，请检查用户名、密码和验证码");
      await loadCaptcha();
    } finally {
      state.loading = false;
    }
  });
};

onMounted(async () => {
  if (router.currentRoute.value.query.redirect) {
    state.redirect = router.currentRoute.value.query.redirect;
  }
  await loadCaptcha();
});

const { form, rules, loading, passwordType, captchaImage } = toRefs(state);
</script>

<style lang="scss" scoped>
.login-container {
  height: 100vh;
  width: 100vw;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
}

.login-box {
  width: 80%;
  max-width: 1000px;
  height: 700px;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1);
  display: flex;
  background-color: #fff;
}

.login-form-container {
  width: 50%;
  padding: 50px;
  display: flex;
  flex-direction: column;
}

.logo-container {
  margin-bottom: 40px;
  text-align: center;

  .welcome-text {
    font-size: 28px;
    color: #333;
    margin-bottom: 10px;
    font-weight: 600;
  }

  .system-title {
    font-size: 18px;
    color: #666;
    font-weight: 400;
  }
}

.login-form {
  flex: 1;

  .el-form-item {
    margin-bottom: 24px;
  }

  .el-input {
    height: 50px;

    :deep(.el-input__wrapper) {
      padding-left: 15px;
      box-shadow: 0 0 0 1px #dcdfe6 inset;
    }

    :deep(.el-input__prefix) {
      color: #909399;
      font-size: 18px;
    }
  }

  .show-pwd {
    position: absolute;
    right: 15px;
    top: 14px;
    font-size: 16px;
    color: #889aa4;
    cursor: pointer;
    user-select: none;
  }
}

.captcha-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 12px;
}

.captcha-image-box {
  flex-shrink: 0;
  width: 120px;
  height: 40px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #dcdfe6;
  cursor: pointer;
  background: #f6f8fb;
}

.captcha-image {
  width: 100%;
  height: 100%;
  display: block;
}

.form-actions {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20px;

  .forgot-password {
    color: #409eff;
    cursor: pointer;

    &:hover {
      text-decoration: underline;
    }
  }
}

.login-button {
  width: 100%;
  height: 50px;
  border-radius: 25px;
  font-size: 16px;
  font-weight: 500;
  letter-spacing: 1px;
  background: linear-gradient(90deg, #409eff 0%, #007aff 100%);
  border: none;
  margin-top: 10px;

  &:hover {
    background: linear-gradient(90deg, #007aff 0%, #409eff 100%);
  }
}

.register-link {
  margin-top: 20px;
  text-align: center;
  font-size: 14px;
  color: #606266;

  .create-account {
    color: #409eff;
    margin-left: 5px;
  }
}

.login-image {
  width: 50%;
  position: relative;
  background: url("~@/assets/login_images/background.jpg") center center no-repeat;
  background-size: cover;

  .overlay {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba(0, 0, 0, 0.4);
    display: flex;
    flex-direction: column;
    justify-content: center;
    align-items: center;
    padding: 40px;

    .slogan {
      color: #fff;
      font-size: 32px;
      font-weight: 600;
      margin-bottom: 20px;
      text-align: center;
    }

    .description {
      color: rgba(255, 255, 255, 0.9);
      font-size: 16px;
      text-align: center;
    }
  }
}

@media screen and (max-width: 992px) {
  .login-box {
    width: 100%;
    max-width: 100%;
    flex-direction: column;
    height: auto;
    max-height: 90vh;
    overflow-y: auto;
  }

  .login-form-container,
  .login-image {
    width: 100%;
  }

  .login-image {
    height: 200px;
    order: -1;
  }
}

@media screen and (max-width: 576px) {
  .login-container {
    padding: 0;
    height: 100%;
    background: #fff;
  }

  .login-box {
    width: 100%;
    max-width: 100%;
    height: 100%;
    border-radius: 0;
    box-shadow: none;
  }

  .login-form-container {
    padding: 20px;
    width: 100%;
    box-sizing: border-box;
  }

  .logo-container {
    margin-bottom: 20px;

    .welcome-text {
      font-size: 24px;
    }

    .system-title {
      font-size: 16px;
    }
  }

  .captcha-row {
    gap: 8px;
  }

  .captcha-image-box {
    width: 100px;
  }
}
</style>
