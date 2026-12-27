<template>
  <div class="auth-page">
    <div class="auth-shell">
      <main class="auth-main">
        <div class="auth-inner">
          <router-link to="/dashboard" class="auth-brand" aria-label="返回栖屿宠护首页">
            <span class="auth-brand-mark" aria-hidden="true">栖</span>
            <span class="auth-brand-copy">
              <span class="auth-brand-name">栖屿宠护</span>
              <span class="auth-brand-sub">宠物寄养</span>
            </span>
          </router-link>
          <slot />
        </div>
      </main>

      <aside class="auth-side" aria-label="选择栖屿的理由">
        <div class="auth-side-copy">
          <h2 class="auth-side-title">把它交给谁，你应该看得见。</h2>
          <ul class="auth-side-list">
            <li class="auth-side-item">
              <strong>实名认证的照护师</strong>
              <span>每位照护师的资质由门店与平台双重核验。</span>
            </li>
            <li class="auth-side-item">
              <strong>可追踪的照护记录</strong>
              <span>进食、活动、排泄与情绪逐项记录，异常及时反馈。</span>
            </li>
            <li class="auth-side-item">
              <strong>清楚的售后与客服入口</strong>
              <span>订单、退款、投诉和客服消息都能在系统内继续处理。</span>
            </li>
          </ul>
        </div>
        <p class="auth-side-addr">上海 · 021-6420 8866</p>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  width: 100%;
  background: var(--ref-canvas);
  color: var(--ref-ink);
}

.auth-shell { display: flex; width: 100%; min-height: 100vh; }

.auth-main {
  flex: 1 1 56%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: var(--space-12) var(--space-6) var(--space-16);
}

.auth-inner {
  width: 100%;
  max-width: 440px;
  margin: 0 auto;
}

.auth-brand {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  color: var(--ref-ink);
  text-decoration: none;
}
.auth-brand-mark {
  display: grid;
  width: 36px;
  height: 36px;
  place-items: center;
  border: 1px solid var(--ref-line);
  border-radius: var(--radius-control);
  background: var(--ref-surface);
  font-family: var(--ref-font-display);
  font-size: var(--text-sm);
  color: var(--ref-ink);
  transition: border-color 0.15s, color 0.15s;
}
.auth-brand:hover .auth-brand-mark {
  border-color: color-mix(in srgb, var(--ref-brand) 60%, transparent);
  color: var(--ref-brand);
}
.auth-brand-copy { display: flex; flex-direction: column; }
.auth-brand-name { font-size: var(--text-base); font-weight: 600; line-height: 1.2; }
.auth-brand-sub { margin-top: 2px; font-size: var(--text-xs); color: var(--ref-muted); }

.auth-side { display: none; }
.auth-side-copy { max-width: 480px; }
.auth-side-title {
  max-width: 420px;
  margin: 0;
  font-family: var(--ref-font-display);
  font-size: var(--text-2xl);
  font-weight: 400;
  line-height: var(--leading-tight);
  color: var(--cream-fixed);
}
.auth-side-list {
  display: grid;
  gap: var(--space-6);
  margin: var(--space-10) 0 0;
  padding: 0;
  list-style: none;
}
.auth-side-item { display: grid; gap: var(--space-1); }
.auth-side-item strong { color: var(--cream-fixed); font-size: var(--text-base); font-weight: 600; }
.auth-side-item span { max-width: 46ch; color: rgba(255, 255, 255, 0.66); font-size: var(--text-sm); line-height: var(--leading-relaxed); }
.auth-side-addr { margin: 0; color: rgba(255, 255, 255, 0.52); font-size: var(--text-xs); }

@media (min-width: 900px) {
  .auth-main { padding: var(--space-16) var(--space-10); }
  .auth-side {
    display: flex;
    flex: 1 1 44%;
    flex-direction: column;
    justify-content: space-between;
    gap: var(--space-12);
    padding: var(--space-16) var(--space-12);
    color: var(--cream-fixed);
    background: var(--paper);
  }
}
@media (max-width: 520px) {
  .auth-main { padding: var(--space-10) var(--space-4) var(--space-12); }
}
</style>
