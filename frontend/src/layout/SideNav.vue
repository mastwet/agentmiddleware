<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useDatasourceStore } from '../store/datasource'
import { useEndpointStore } from '../store/endpoint'

const route = useRoute()
const router = useRouter()
const datasourceStore = useDatasourceStore()
const endpointStore = useEndpointStore()

const isCollapsed = ref(false)

const activeMenu = computed(() => route.path)

const datasources = computed(() => datasourceStore.datasourceList)

const getEndpointsForDatasource = (datasourceId) => {
  return endpointStore.endpointList.filter(e => e.datasourceId === datasourceId)
}

const toggleCollapse = () => {
  isCollapsed.value = !isCollapsed.value
}

const handleSelect = (index) => {
  router.push(index)
}

onMounted(async () => {
  await datasourceStore.fetchDatasources()
  await endpointStore.fetchEndpoints()
})
</script>

<template>
  <div class="sidenav-container" :class="{ 'is-collapsed': isCollapsed }">
    <!-- Logo -->
    <div class="sidenav-logo" @click="router.push('/')">
      <el-icon :size="24" class="logo-icon"><Coin /></el-icon>
      <span v-show="!isCollapsed" class="logo-text">Agent Middleware</span>
    </div>

    <!-- Collapse toggle -->
    <div class="collapse-toggle" @click="toggleCollapse">
      <el-icon :size="16">
        <Fold v-if="!isCollapsed" />
        <Expand v-else />
      </el-icon>
    </div>

    <!-- Navigation Menu -->
    <el-menu
      :default-active="activeMenu"
      :collapse="isCollapsed"
      :collapse-transition="true"
      class="sidenav-menu"
      @select="handleSelect"
    >
      <!-- 概览 -->
      <el-menu-item index="/">
        <el-icon><HomeFilled /></el-icon>
        <template #title>概览</template>
      </el-menu-item>

      <!-- Dynamic datasource sections -->
      <el-sub-menu
        v-for="ds in datasources"
        :key="ds.id"
        :index="`datasource-${ds.id}`"
      >
        <template #title>
          <el-icon><Coin /></el-icon>
          <span>{{ ds.name }}</span>
        </template>
        <el-menu-item
          v-for="ep in getEndpointsForDatasource(ds.id)"
          :key="ep.id"
          :index="`/data/view/${ep.id}`"
        >
          <template #title>{{ ep.name }}</template>
        </el-menu-item>
        <el-menu-item v-if="getEndpointsForDatasource(ds.id).length === 0" disabled>
          <template #title>暂无端点</template>
        </el-menu-item>
      </el-sub-menu>

      <!-- 数据源管理 -->
      <el-menu-item index="/datasource">
        <el-icon><Setting /></el-icon>
        <template #title>数据源管理</template>
      </el-menu-item>

      <!-- 端点配置 -->
      <el-menu-item index="/endpoint">
        <el-icon><Connection /></el-icon>
        <template #title>端点配置</template>
      </el-menu-item>
    </el-menu>
  </div>
</template>

<style scoped>
.sidenav-container {
  height: 100%;
  display: flex;
  flex-direction: column;
  background-color: #001529;
  transition: width 0.3s ease;
  width: 220px;
  overflow: hidden;
}

.sidenav-container.is-collapsed {
  width: 64px;
}

.sidenav-logo {
  display: flex;
  align-items: center;
  padding: 16px;
  cursor: pointer;
  gap: 10px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  min-height: 56px;
  box-sizing: border-box;
}

.logo-icon {
  color: #409eff;
  flex-shrink: 0;
}

.logo-text {
  color: #ffffff;
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.collapse-toggle {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 8px;
  cursor: pointer;
  color: rgba(255, 255, 255, 0.65);
  transition: color 0.2s, background-color 0.2s;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.collapse-toggle:hover {
  color: #ffffff;
  background-color: rgba(255, 255, 255, 0.08);
}

.sidenav-menu {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  border-right: none;
  background-color: #001529;
}

/* Dark theme overrides for Element Plus menu */
.sidenav-menu:not(.el-menu--collapse) {
  width: 220px;
}

.sidenav-menu :deep(.el-menu-item),
.sidenav-menu :deep(.el-sub-menu__title) {
  color: rgba(255, 255, 255, 0.65);
  height: 44px;
  line-height: 44px;
}

.sidenav-menu :deep(.el-menu-item:hover),
.sidenav-menu :deep(.el-sub-menu__title:hover) {
  color: #ffffff;
  background-color: rgba(255, 255, 255, 0.08);
}

.sidenav-menu :deep(.el-menu-item.is-active) {
  color: #ffffff;
  background-color: #409eff;
}

.sidenav-menu :deep(.el-sub-menu.is-active > .el-sub-menu__title) {
  color: #ffffff;
}

.sidenav-menu :deep(.el-sub-menu .el-menu) {
  background-color: #000c17;
}

.sidenav-menu :deep(.el-sub-menu .el-menu .el-menu-item) {
  padding-left: 52px !important;
  min-width: unset;
}

/* Scrollbar styling */
.sidenav-menu::-webkit-scrollbar {
  width: 4px;
}

.sidenav-menu::-webkit-scrollbar-thumb {
  background-color: rgba(255, 255, 255, 0.15);
  border-radius: 2px;
}

.sidenav-menu::-webkit-scrollbar-track {
  background-color: transparent;
}
</style>