<template>
  <div class="filter-panel">
    <slot />
  </div>
</template>

<style scoped>
.filter-panel {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 18px 22px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-bottom: 24px;
  box-shadow: var(--shadow-md);
}

.filter-panel :slotted(.filter-row) {
  display: flex;
  align-items: center;
  gap: 10px 12px;
  flex-wrap: wrap;
}

.filter-panel :slotted(.filter-label) {
  width: 52px;
  flex-shrink: 0;
  color: var(--text-muted);
  font-size: 13px;
  font-weight: 600;
}

.filter-panel :slotted(.filter-actions) {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}

.filter-panel :slotted(.el-radio-group) {
  display: flex;
  flex-wrap: wrap;
  row-gap: 8px;
}
</style>
