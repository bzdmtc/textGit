<script setup lang="ts">
import { StarFilled } from '@element-plus/icons-vue'
import type { Course } from '@/types'

defineProps<{ course: Course; reason?: string }>()

function teacherNames(course: Course) {
  return course.teachers?.map((teacher) => teacher.name).join(' / ') || '智学名师'
}
</script>

<template>
  <router-link
    :to="`/courses/${course.id}`"
    class="course-card"
    data-track-click="course-card"
    data-track-type="COURSE"
    :data-track-id="course.id"
    :data-track-subject="course.subject"
  >
    <div
      class="course-cover"
      :style="course.coverUrl ? { backgroundImage: `url(${course.coverUrl})` } : undefined"
    >
      <span class="course-subject">{{ course.subject }}</span>
      <span class="course-stage">{{ course.stage }}</span>
      <span v-if="course.rating" class="course-rating">
        <el-icon><StarFilled /></el-icon>
        {{ Number(course.rating).toFixed(1) }}
      </span>
    </div>
    <div class="course-body">
      <div v-if="reason" class="course-reason">{{ reason }}</div>
      <h3>{{ course.title }}</h3>
      <p>{{ course.subtitle || '系统课程 · 名师主讲' }}</p>
      <div class="course-teacher">
        <div v-if="course.teachers?.length" class="teacher-avatars">
          <el-avatar
            v-for="teacher in course.teachers.slice(0, 2)"
            :key="teacher.id"
            :size="20"
            :src="teacher.avatar || undefined"
          >
            {{ teacher.name.slice(0, 1) }}
          </el-avatar>
        </div>
        <span>{{ teacherNames(course) }}</span>
      </div>
      <div class="course-footer">
        <div class="price">
          <strong>¥{{ Number(course.price).toFixed(0) }}</strong>
          <del v-if="course.originalPrice">¥{{ Number(course.originalPrice).toFixed(0) }}</del>
        </div>
        <span class="students">{{ course.studentCount }} 人学习</span>
      </div>
    </div>
  </router-link>
</template>

<style scoped>
.course-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--surface);
  border-radius: var(--radius-lg);
  overflow: hidden;
  border: 1px solid var(--line);
  box-shadow: var(--shadow-xs);
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    border-color 0.2s ease;
}

.course-card:hover {
  transform: translateY(-4px);
  border-color: var(--brand-line);
  box-shadow: var(--shadow-md);
}

.course-cover {
  height: 156px;
  background: linear-gradient(135deg, var(--brand), var(--accent));
  background-size: cover;
  background-position: center;
  position: relative;
  overflow: hidden;
  transition: transform 0.4s ease;
}

.course-cover::after {
  content: "";
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(15, 23, 42, 0.16), transparent 45%, rgba(15, 23, 42, 0.22));
}

.course-card:hover .course-cover {
  transform: scale(1.04);
}

.course-subject,
.course-stage,
.course-rating {
  position: absolute;
  z-index: 1;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 500;
  color: #fff;
  background: rgba(17, 24, 39, 0.45);
  backdrop-filter: blur(6px);
}

.course-subject {
  left: 12px;
  top: 12px;
}

.course-stage {
  right: 12px;
  top: 12px;
}

.course-rating {
  left: 12px;
  bottom: 12px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #fde68a;
}

.course-body {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 16px;
}

.course-reason {
  align-self: flex-start;
  margin-bottom: 7px;
  padding: 1px 8px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 500;
  line-height: 1.7;
  color: var(--brand);
  background: var(--brand-soft);
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

h3 {
  margin: 0 0 8px;
  min-height: 44px;
  font-size: 16px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--text-strong);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

p {
  margin: 0 0 12px;
  color: var(--text-muted);
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.course-teacher {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-faint);
  margin-bottom: 14px;
  min-width: 0;
}

.course-teacher > span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.teacher-avatars {
  display: flex;
  flex-shrink: 0;
}

.teacher-avatars .el-avatar {
  border: 1.5px solid #fff;
  font-size: 10px;
  background: linear-gradient(135deg, var(--brand), var(--accent));
}

.teacher-avatars .el-avatar + .el-avatar {
  margin-left: -6px;
}

.course-footer {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 8px;
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
}

.price strong {
  color: var(--brand);
  font-size: 21px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.price del {
  color: var(--text-faint);
  font-size: 12px;
  margin-left: 6px;
}

.students {
  color: var(--text-faint);
  font-size: 12px;
  white-space: nowrap;
}
</style>
