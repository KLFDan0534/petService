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
        <p class="auth-side-label">Why 栖屿</p>

        <div>
          <h2 class="auth-side-title">把它交给谁，你应该看得见。</h2>
          <ul class="auth-side-list">
            <li class="auth-side-item">
              <span class="auth-side-idx">01</span>
              <span class="auth-side-body">
                <span class="auth-side-item-title">实名认证的照护师</span>
                <span class="auth-side-item-desc">每位照护师的资质由门店与平台双重核验。</span>
              </span>
            </li>
            <li class="auth-side-item">
              <span class="auth-side-idx">02</span>
              <span class="auth-side-body">
                <span class="auth-side-item-title">每日两次照护日报</span>
                <span class="auth-side-item-desc">进食、活动、排泄与情绪逐项记录，附实拍。</span>
              </span>
            </li>
            <li class="auth-side-item">
              <span class="auth-side-idx">03</span>
              <span class="auth-side-body">
                <span class="auth-side-item-title">20 分钟应急通道</span>
                <span class="auth-side-item-desc">与合作宠物医院直连，异常第一时间处置。</span>
              </span>
            </li>
          </ul>
        </div>

        <p class="auth-side-addr">上海 · 徐汇 / 静安 / 前滩 · 021-6420 8866</p>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  --paper: #17130f;
  --cream-fixed: #f5efe7;
  --r-btn: 10px;
  --r-card: 14px;
  min-height: 100vh;
  width: 100%;
  background: var(--ref-canvas);
  color: var(--ref-ink);
}

.auth-shell { display: flex; width: 100%; min-height: 100vh; }

.auth-main {
  flex: 1 1 52%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 56px 24px 72px;
}

.auth-inner {
  width: 100%; max-width: 420px; margin: 0 auto;
  animation: auth-in 0.3s ease both;
}
@keyframes auth-in {
  from { opacity: 0; transform: translateY(16px); }
  to { opacity: 1; transform: translateY(0); }
}

/* 品牌标识 */
.auth-brand {
  display: inline-flex; align-items: center; gap: 12px;
  text-decoration: none; color: var(--ref-ink);
}
.auth-brand-mark {
  display: flex; align-items: center; justify-content: center;
  width: 36px; height: 36px; border-radius: 9px;
  border: 1px solid color-mix(in srgb, var(--ref-ink) 15%, transparent);
  background: var(--ref-surface);
  font-family: var(--ref-font-display); font-size: 15px; color: var(--ref-ink);
  transition: border-color 0.15s, color 0.15s;
}
.auth-brand:hover .auth-brand-mark {
  border-color: color-mix(in srgb, var(--ref-brand) 60%, transparent);
  color: var(--ref-brand);
}
.auth-brand-copy { display: flex; flex-direction: column; }
.auth-brand-name { font-size: 15px; font-weight: 500; letter-spacing: -0.01em; line-height: 1.1; }
.auth-brand-sub { margin-top: 5px; font-size: 9px; letter-spacing: 0.28em; text-transform: uppercase; color: var(--ref-muted); }

/* 右侧品牌栏 */
.auth-side { display: none; }
.auth-side-label { font-size: 11px; letter-spacing: 0.22em; text-transform: uppercase; color: rgba(255, 255, 255, 0.4); }
.auth-side-title {
  max-width: 420px; margin: 0;
  font-family: var(--ref-font-display); font-size: clamp(28px, 2.6vw, 38px);
  font-weight: 400; line-height: 1.15; letter-spacing: -0.02em; color: var(--cream-fixed);
}
.auth-side-list { list-style: none; margin: 40px 0 0; padding: 0; display: grid; gap: 28px; }
.auth-side-item { display: flex; gap: 18px; }
.auth-side-idx { font-size: 11px; padding-top: 2px; color: rgba(255, 255, 255, 0.35); font-variant-numeric: tabular-nums; }
.auth-side-body { min-width: 0; border-left: 1px solid rgba(255, 255, 255, 0.12); padding-left: 18px; }
.auth-side-item-title { display: block; font-size: 15px; letter-spacing: -0.01em; color: var(--cream-fixed); }
.auth-side-item-desc { display: block; margin-top: 6px; max-width: 300px; font-size: 13px; line-height: 1.7; color: rgba(255, 255, 255, 0.55); }
.auth-side-addr { margin: 0; font-size: 11px; color: rgba(255, 255, 255, 0.35); font-variant-numeric: tabular-nums; }

/* 响应式 */
@media (min-width: 900px) {
  .auth-main { flex: 1 1 52%; padding: 64px 40px 80px; }
  .auth-side {
    display: flex; flex-direction: column; justify-content: space-between; gap: 48px;
    flex: 1 1 48%; padding: 56px 60px;
    background: var(--paper); color: var(--cream-fixed);
  }
}
@media (max-width: 520px) {
  .auth-main { padding: 40px 18px 56px; }
}
@media (prefers-reduced-motion: reduce) {
  .auth-inner { animation: none; }
}
</style>
