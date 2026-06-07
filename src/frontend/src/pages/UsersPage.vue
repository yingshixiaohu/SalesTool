<template>
  <section class="module users-grid">
    <a-card title="用户管理">
      <a-form layout="inline">
        <a-form-item>
          <a-input :value="newUser.name" placeholder="姓名" @update:value="updateNewUser('name', $event)" />
        </a-form-item>
        <a-form-item>
          <a-input :value="newUser.username" placeholder="邮箱/账号" @update:value="updateNewUser('username', $event)" />
        </a-form-item>
        <a-form-item>
          <a-select
            :value="newUser.roles"
            mode="tags"
            style="width: 220px"
            @update:value="updateNewUser('roles', $event)"
          />
        </a-form-item>
        <a-button type="primary" @click="$emit('createUser')">创建用户</a-button>
      </a-form>
      <a-table :columns="userColumns" :data-source="users" row-key="id" class="mt-16">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'roles'">{{ record.roles.join(", ") }}</template>
          <template v-if="column.key === 'forcePasswordChange'">
            <a-tag :color="record.forcePasswordChange ? 'orange' : 'green'">
              {{ record.forcePasswordChange ? "需改密" : "正常" }}
            </a-tag>
          </template>
          <template v-if="column.key === 'actions'">
            <a-space>
              <a-button size="small" @click="$emit('resetPassword', record.id)">重置密码</a-button>
              <a-button danger size="small" @click="$emit('disableUser', record.id)">禁用</a-button>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>
  </section>
</template>

<script setup lang="ts">
import type { User } from "../api";

const props = defineProps<{
  users: User[];
  newUser: { name: string; username: string; roles: string[] };
}>();

const emit = defineEmits<{
  "update:newUser": [value: { name: string; username: string; roles: string[] }];
  createUser: [];
  disableUser: [userId: string];
  resetPassword: [userId: string];
}>();

const userColumns = [
  { title: "姓名", dataIndex: "name", key: "name" },
  { title: "账号", dataIndex: "username", key: "username" },
  { title: "角色", dataIndex: "roles", key: "roles" },
  { title: "密码状态", dataIndex: "forcePasswordChange", key: "forcePasswordChange" },
  { title: "操作", key: "actions" },
];

function updateNewUser(key: "name" | "username" | "roles", value: string | string[]) {
  emit("update:newUser", { ...props.newUser, [key]: value });
}
</script>
