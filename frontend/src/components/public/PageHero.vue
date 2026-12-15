<script setup lang="ts">
withDefaults(
  defineProps<{
    tag?: string
    title: string
    subtitle?: string
    center?: boolean
    compact?: boolean
  }>(),
  { center: false, compact: false },
)
</script>

<template>
  <section class="page-hero" :class="{ center, compact }">
    <div class="hero-deco" aria-hidden="true">
      <span class="deco-grid"></span>
      <span class="deco-ring ring-1"></span>
      <span class="deco-ring ring-2"></span>
      <span class="deco-glow glow-1"></span>
      <span class="deco-glow glow-2"></span>
    </div>
    <div class="hero-inner">
      <div class="hero-main">
        <span v-if="tag" class="hero-tag">{{ tag }}</span>
        <h1>{{ title }}</h1>
        <p v-if="subtitle">{{ subtitle }}</p>
        <slot />
      </div>
      <div v-if="$slots.stats || $slots.actions" class="hero-side">
        <slot name="stats" />
        <slot name="actions" />
      </div>
    </div>
  </section>
</template>

<style scoped>
.page-hero {
  position: relative;
  overflow: hidden;
  color: #fff;
  background: linear-gradient(120deg, #7f1220 0%, #c80014 48%, #ef5a1a 100%);
  padding: 44px 24px 66px;
}

.page-hero.compact {
  padding: 34px 24px 56px;
}

.hero-deco {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.deco-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.06) 1px, transparent 1px);
  background-size: 42px 42px;
  mask-image: linear-gradient(90deg, transparent, #000 45%, #000);
}

.deco-ring {
  position: absolute;
  border-radius: 50%;
  border: 1.5px solid rgba(255, 255, 255, 0.16);
}

.ring-1 {
  width: 280px;
  height: 280px;
  right: 8%;
  top: -120px;
}

.ring-2 {
  width: 460px;
  height: 460px;
  right: -4%;
  bottom: -320px;
  border-color: rgba(255, 255, 255, 0.1);
}

.deco-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(10px);
}

.glow-1 {
  width: 340px;
  height: 340px;
  right: 14%;
  top: -160px;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.22), transparent 70%);
}

.glow-2 {
  width: 260px;
  height: 260px;
  left: -80px;
  bottom: -140px;
  background: radial-gradient(circle, rgba(255, 200, 120, 0.26), transparent 70%);
}

.hero-inner {
  position: relative;
  z-index: 1;
  max-width: 1180px;
  margin: 0 auto;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 32px;
}

.hero-main {
  min-width: 0;
}

.hero-tag {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.16);
  font-size: 12px;
  letter-spacing: 2px;
  backdrop-filter: blur(4px);
}

.page-hero h1 {
  margin: 14px 0 10px;
  font-size: 34px;
  font-weight: 700;
  line-height: 1.25;
  letter-spacing: 1px;
  text-shadow: 0 2px 12px rgba(0, 0, 0, 0.14);
}

.page-hero p {
  margin: 0;
  max-width: 680px;
  font-size: 15px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.88);
}

.page-hero.compact h1 {
  margin: 10px 0 8px;
  font-size: 30px;
}

.hero-side {
  display: flex;
  align-items: flex-end;
  gap: 16px;
  flex-wrap: wrap;
  flex-shrink: 0;
}

.page-hero.center .hero-inner {
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.page-hero.center .hero-main {
  width: 100%;
}

.page-hero.center p {
  margin: 0 auto;
}

@media (max-width: 960px) {
  .hero-inner {
    flex-direction: column;
    align-items: flex-start;
  }

  .page-hero h1 {
    font-size: 28px;
  }
}
</style>
