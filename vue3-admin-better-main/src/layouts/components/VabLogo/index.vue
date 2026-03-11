<template>
  <div :class="`logo-container-${layout}`">
    <router-link to="/">
      <img v-if="logo" :src="logoImage" alt="logo" class="logo" />
      <span
        :class="{ 'hidden-xs-only': layout === 'horizontal' }"
        :title="title"
        class="title"
      >
        {{ title }}
      </span>
    </router-link>
  </div>
</template>

<script>
import { mapGetters } from "vuex";
import logoImage from "@/assets/logo.jpg";

export default {
  name: "VabLogo",
  data() {
    return {
      title: this.$baseTitle,
      logoImage,
    };
  },
  computed: {
    ...mapGetters({
      logo: "settings/logo",
      layout: "settings/layout",
    }),
  },
};
</script>

<style lang="scss" scoped>
@mixin container {
  position: relative;
  height: $base-top-bar-height;
  overflow: hidden;
  line-height: $base-top-bar-height;
  background: $base-menu-background;
  border-bottom: 1px solid #f1f5f9;
}

@mixin logo {
  display: inline-block;
  width: 34px;
  height: 34px;
  margin-right: 8px;
  border-radius: 10px;
  object-fit: cover;
  vertical-align: middle;
}

@mixin title {
  display: inline-block;
  overflow: hidden;
  font-size: 20px;
  line-height: 55px;
  color: $base-title-color;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: middle;
}

.logo-container-horizontal {
  @include container;

  .logo {
    @include logo;
  }

  .title {
    @include title;
  }
}

.logo-container-vertical {
  @include container;

  height: 62px;
  line-height: 62px;
  text-align: center;

  .logo {
    @include logo;
  }

  .title {
    @include title;
    max-width: calc(#{$base-left-menu-width} - 60px);
  }
}
</style>
