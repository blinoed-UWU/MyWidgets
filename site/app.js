/* MyWidgets v2.4 Interactive Site Orchestrator
 * - Hero interactive widgets & specular pointer reflection
 * - Full 27-widget sandbox (10 themes × 5 sizes × 4 wallpapers × 6 categories + live search)
 * - Working Titanium Smartphone GUI Simulator (Widgets + Preset Studio + Lessons + Python + Settings/OLED/About/Owner)
 * - 6-shot Gallery + accessible Lightbox with focus return
 * - Scroll progress indicator + sliding pill indicator + IntersectionObserver reveals
 */
(function () {
  const E = window.MyWidgetsEngine;
  const S = E.state;

  // --- Sliding segmented indicator helper ---
  function moveThumb(track) {
    if (!track) return;
    const thumb = track.querySelector(".seg-thumb");
    const active = track.querySelector(".seg-btn.is-active");
    if (!thumb || !active) return;
    thumb.style.width = `${active.offsetWidth}px`;
    thumb.style.transform = `translate3d(${active.offsetLeft - 4}px, 0, 0)`;
  }

  function refreshAllThumbs() {
    document.querySelectorAll(".seg-track").forEach(moveThumb);
  }

  // --- Toast helper inside smartphone simulator ---
  let toastTimer = null;
  function showPhoneToast(msg) {
    const el = document.getElementById("phone-toast");
    if (!el) return;
    el.textContent = msg;
    el.classList.add("is-shown");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove("is-shown"), 1800);
  }

  // --- Hero Stage ---
  function renderHero() {
    document.querySelectorAll("[data-hero-kind]").forEach((slot) => {
      const kind = slot.getAttribute("data-hero-kind");
      const size = slot.getAttribute("data-hero-size");
      slot.innerHTML = E.renderWidgetHTML(kind, S.heroTheme, size);
    });
    attachGlassPointer();
  }

  // --- Material Trio demos ---
  function renderMaterialDemos() {
    document.querySelectorAll("[data-mat-theme]").forEach((el) => {
      const t = el.getAttribute("data-mat-theme");
      el.innerHTML = E.renderWidgetHTML("next_lesson", t, "4x2");
    });
  }

  // --- Sandbox Grid (27 widgets + live search) ---
  let sandboxQuery = "";
  function renderSandbox() {
    const surface = document.getElementById("sandbox-surface");
    const grid = document.getElementById("widgets-grid");
    if (!grid || !surface) return;

    surface.className = `sandbox-surface wp-${S.wallpaper}`;
    grid.className = `widgets-grid size-${S.size}`;

    const q = sandboxQuery.trim().toLowerCase();
    const items = E.CATALOG.filter((w) => {
      const okCat = S.cat === "all" || w.cat === S.cat;
      const okQ = !q || w.title.toLowerCase().includes(q) || w.sub.toLowerCase().includes(q);
      return okCat && okQ;
    });
    if (!items.length) {
      grid.innerHTML = `<div class="sandbox-empty">Ничего не найдено по запросу «${E.esc(sandboxQuery.trim())}». <button type="button" class="sandbox-reset-btn" id="sandbox-reset-q">Показать все (27)</button></div>`;
      document.getElementById("sandbox-reset-q")?.addEventListener("click", () => {
        sandboxQuery = "";
        const inp = document.getElementById("sandbox-search");
        if (inp) inp.value = "";
        S.cat = "all";
        document.querySelectorAll("#sandbox-cat-pills .cat-pill").forEach((x) => {
          const act = x.getAttribute("data-cat") === "all";
          x.classList.toggle("is-active", act);
          x.setAttribute("aria-selected", String(act));
        });
        renderSandbox();
      });
      return;
    }
    grid.innerHTML = items.map((w) =>
      `<div class="widget-cell">
        ${E.renderWidgetHTML(w.id, S.theme, S.size)}
        <span class="widget-cell-label">${E.esc(w.title)}</span>
      </div>`
    ).join("");
    attachGlassPointer();
  }

  // --- Cursor-reactive specular highlight on Liquid Glass tiles ---
  function attachGlassPointer() {
    if (!window.matchMedia("(hover: hover) and (pointer: fine)").matches) return;
    document.querySelectorAll(".mw-widget.theme-liquid_glass").forEach((card) => {
      if (card.dataset.glBound) return;
      card.dataset.glBound = "1";
      card.addEventListener("pointermove", (e) => {
        const r = card.getBoundingClientRect();
        card.style.setProperty("--mx", `${((e.clientX - r.left) / r.width) * 100}%`);
        card.style.setProperty("--my", `${((e.clientY - r.top) / r.height) * 100}%`);
      });
    });
  }

  // --- Shared interactive widget action dispatcher ---
  function handleWidgetAction(btn) {
    const act = btn.getAttribute("data-action");
    if (!act) return;
    switch (act) {
      case "toggle-focus":
        S.focusTask.done = !S.focusTask.done;
        break;
      case "todo-toggle": {
        const i = Number(btn.getAttribute("data-idx"));
        if (S.todos[i]) S.todos[i].done = !S.todos[i].done;
        break;
      }
      case "counter-inc": S.counterVal++; break;
      case "counter-dec": S.counterVal = Math.max(0, S.counterVal - 1); break;
      case "counter-reset": S.counterVal = 0; break;
      case "habit-next": S.habitIdx = (S.habitIdx + 1) % S.habits.length; break;
      case "habit-toggle": {
        const h = S.habits[S.habitIdx];
        if (h.doneToday) { h.doneToday = false; h.streak = Math.max(0, h.streak - 1); }
        else { h.doneToday = true; h.streak += 1; }
        break;
      }
      case "quote-next": S.quoteIdx = (S.quoteIdx + 1) % 5; break;
      case "note-next": S.noteIdx = (S.noteIdx + 1) % S.notes.length; break;
      case "weather-next": S.cityIdx = (S.cityIdx + 1) % E.CITIES.length; break;
      case "launch":
        showPhoneToast(`Запуск: ${btn.getAttribute("data-app")}`);
        return;
      case "timer-toggle":
        S.timer.running = !S.timer.running;
        break;
      case "timer-reset":
        S.timer.running = false;
        S.timer.remainingSec = S.timer.durationSec;
        break;
      case "timer-dur": {
        const list = [5, 15, 25, 45, 60];
        const cur = Math.round(S.timer.durationSec / 60);
        const nxt = list[(list.indexOf(cur) + 1) % list.length];
        S.timer.running = false;
        S.timer.durationSec = nxt * 60;
        S.timer.remainingSec = nxt * 60;
        break;
      }
      case "water-step": S.water.currentMl = Math.min(20000, S.water.currentMl + S.water.stepMl); break;
      case "water-big": S.water.currentMl = Math.min(20000, S.water.currentMl + 500); break;
      case "water-minus": S.water.currentMl = Math.max(0, S.water.currentMl - S.water.stepMl); break;
      case "wc-cycle": S.worldClock = [...S.worldClock.slice(1), S.worldClock[0]]; break;
      case "breathe-toggle": S.breathe.active = !S.breathe.active; break;
      case "breathe-next":
        S.breathe.phaseIdx = (S.breathe.phaseIdx + 1) % 4;
        if (S.breathe.phaseIdx === 0) S.breathe.cycles += 1;
        break;
      case "mood-set": {
        const m = btn.getAttribute("data-mood");
        if (m) { S.mood.today = m; S.mood.history = [...S.mood.history.slice(1), m]; }
        break;
      }
      case "goal-plus": S.goal.current += S.goal.step; break;
      case "goal-minus": S.goal.current = Math.max(0, S.goal.current - S.goal.step); break;
      case "ascii-tap": {
        const sh = E.SHAPES[S.ascii.shapeIdx];
        if (sh.id === "dice") {
          S.ascii.dicePhase = "rolling";
          S.ascii.diceValue = 1 + Math.floor(Math.random() * 6);
          S.ascii.phaseStart = performance.now();
        } else {
          S.ascii.shapeIdx = (S.ascii.shapeIdx + 1) % E.SHAPES.length;
        }
        break;
      }
    }
    renderHero();
    renderSandbox();
    renderMaterialDemos();
    if (simTab === "widgets") renderPhone();
  }

  document.addEventListener("click", (e) => {
    const actBtn = e.target.closest("[data-action]");
    if (actBtn) {
      e.preventDefault();
      handleWidgetAction(actBtn);
    }
  });

  // --- Live 60 FPS animation tick for 3D ASCII + 1s FocusTimer ---
  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  let lastAsciiTs = 0;
  function asciiLoop(now) {
    if (!reducedMotion && now - lastAsciiTs >= 85) {
      lastAsciiTs = now;
      const sh = E.SHAPES[S.ascii.shapeIdx];
      if (sh.id === "dice") {
        if (S.ascii.dicePhase === "rolling") {
          const elapsed = now - S.ascii.phaseStart;
          if (elapsed >= 1200) {
            S.ascii.dicePhase = "hold";
            S.ascii.phaseStart = now;
          } else {
            const p = elapsed / 1200;
            S.ascii.angle += 0.62 * Math.pow(1 - p, 1.6) + 0.05;
          }
        } else if (S.ascii.dicePhase === "hold") {
          if (now - S.ascii.phaseStart >= 2400) {
            S.ascii.dicePhase = "idle";
          }
        } else {
          S.ascii.angle += 0.12;
        }
      } else {
        S.ascii.angle += 0.12;
      }
      const txt = E.renderAscii(sh.id, S.ascii.angle, S.ascii.diceValue);
      document.querySelectorAll("[data-ascii-canvas]").forEach((pre) => { pre.textContent = txt; });
    }
    requestAnimationFrame(asciiLoop);
  }
  requestAnimationFrame(asciiLoop);

  let breatheTick = 0;
  setInterval(() => {
    const now = new Date();
    const clk = document.getElementById("phone-clock");
    if (clk) clk.textContent = `${String(now.getHours()).padStart(2, "0")}:${String(now.getMinutes()).padStart(2, "0")}`;

    if (S.breathe.active) {
      breatheTick += 1;
      if (breatheTick >= 4) {
        breatheTick = 0;
        S.breathe.phaseIdx = (S.breathe.phaseIdx + 1) % 4;
        if (S.breathe.phaseIdx === 0) S.breathe.cycles += 1;
        renderSandbox();
        if (simTab === "widgets") renderPhone();
      }
    } else {
      breatheTick = 0;
    }

    if (S.timer.running) {
      if (S.timer.remainingSec <= 1) {
        S.timer.running = false;
        S.timer.sessions += 1;
        S.timer.remainingSec = S.timer.durationSec;
        renderHero();
        renderSandbox();
        showPhoneToast("Сессия завершена!");
      } else {
        S.timer.remainingSec -= 1;
        const m = String(Math.floor(S.timer.remainingSec / 60)).padStart(2, "0");
        const s = String(S.timer.remainingSec % 60).padStart(2, "0");
        const pct = Math.min(100, Math.round(((S.timer.durationSec - S.timer.remainingSec) / Math.max(1, S.timer.durationSec)) * 100));
        document.querySelectorAll("[data-timer-val]").forEach((el) => { el.textContent = `${m}:${s}`; });
        document.querySelectorAll("[data-timer-bar]").forEach((el) => { el.style.width = `${pct}%`; });
      }
    }
  }, 1000);

  // --- Smartphone GUI Simulator ---
  let simTab = "widgets";
  let simSearch = "";
  let simCat = "all";

  const PALETTES = [
    { name: "Чёрный OLED", theme: "oled", bg: "#000000", primary: "#FFFFFF", secondary: "#B0B0B6", accent: "#FFFFFF" },
    { name: "Liquid Glass", theme: "liquid_glass", bg: "", primary: "", secondary: "", accent: "#2997FF" },
    { name: "Матовое", theme: "blur", bg: "", primary: "", secondary: "", accent: "#5B7CFA" },
    { name: "Контраст Ink", theme: "mono_ink", bg: "#FFFFFF", primary: "#000000", secondary: "#3F3F46", accent: "#000000" },
    { name: "Норд Frost", theme: "nord", bg: "#1E2638", primary: "#ECEFF4", secondary: "#A5B4C7", accent: "#88C0D0" },
    { name: "Изумруд Velvet", theme: "emerald", bg: "#0A2019", primary: "#ECFDF5", secondary: "#86B8A7", accent: "#34D399" },
    { name: "Nordic Paper", theme: "paper", bg: "#F6F4EF", primary: "#1A1D24", secondary: "#5D6575", accent: "#2F50D8" },
    { name: "Nothing Red", theme: "oled", bg: "#000000", primary: "#FFFFFF", secondary: "#9CA3AF", accent: "#D71921" }
  ];

  function renderPhone() {
    const frame = document.getElementById("phone-frame");
    const body = document.getElementById("phone-body");
    const title = document.getElementById("phone-title");
    if (!frame || !body) return;

    frame.setAttribute("data-app-theme", S.appTheme);
    title.textContent = simTab === "widgets" ? "MyWidgets" : simTab === "schedule" ? "Мои уроки" : "Python-студия";

    document.querySelectorAll(".phone-nav-btn").forEach((b) => {
      b.classList.toggle("is-active", b.getAttribute("data-sim-tab") === simTab);
    });

    if (simTab === "widgets") {
      const list = E.CATALOG.filter((w) => {
        const okCat = simCat === "all" || w.cat === simCat;
        const okQ = !simSearch || w.title.toLowerCase().includes(simSearch.toLowerCase());
        return okCat && okQ;
      }).slice(0, 6);

      body.innerHTML = `
        <input class="p-search" id="p-search-input" type="search" placeholder="Поиск среди 27 виджетов..." value="${E.esc(simSearch)}" />
        <div class="p-chips">
          ${[["all","Все"],["study","Учёба"],["productivity","Продукт."],["life","Жизнь"],["weather_time","Погода"],["design","Дизайн"]].map(([id, lbl]) =>
            `<button type="button" class="p-chip ${simCat === id ? "is-active" : ""}" data-p-cat="${id}">${lbl}</button>`
          ).join("")}
        </div>
        ${list.map((w) => `
          <div class="p-card">
            <div style="display:flex;justify-content:space-between;align-items:center">
              <div>
                <div style="font-size:13.5px;font-weight:700">${E.esc(w.title)}</div>
                <div style="font-size:10.5px;color:var(--p-sec)">${E.esc(w.sub)}</div>
              </div>
              <button type="button" class="phone-icon-btn" data-open-preset="${w.id}" aria-label="Пресеты">◐</button>
            </div>
            ${E.renderWidgetHTML(w.id, S.theme, "4x2")}
            <div class="p-btn-row">
              <button type="button" class="p-btn" data-pin-toast="${E.esc(w.title)}">На экран</button>
              <button type="button" class="p-btn p-btn-outline" data-open-preset="${w.id}">Пресеты</button>
            </div>
          </div>
        `).join("")}`;

      const si = document.getElementById("p-search-input");
      if (si) si.addEventListener("input", () => { simSearch = si.value; renderPhone(); });
      body.querySelectorAll("[data-p-cat]").forEach((b) => b.addEventListener("click", () => { simCat = b.getAttribute("data-p-cat"); renderPhone(); }));
      body.querySelectorAll("[data-pin-toast]").forEach((b) => b.addEventListener("click", () => showPhoneToast(`Добавлено: ${b.getAttribute("data-pin-toast")}`)));
      body.querySelectorAll("[data-open-preset]").forEach((b) => b.addEventListener("click", () => openPresetModal(b.getAttribute("data-open-preset"))));
    } else if (simTab === "schedule") {
      const ls = E.getLessonSummary();
      body.innerHTML = `
        <div class="p-card" style="background:linear-gradient(135deg,var(--p-surface-2),var(--p-surface))">
          <div style="font-size:11px;color:var(--p-acc);font-weight:600">${ls.isCurrent ? "Сейчас идёт" : "Следующий урок"}</div>
          <div style="font-size:18px;font-weight:700">${ls.lesson ? E.esc(ls.lesson.subject) : "Уроков нет"}</div>
          <div class="mw-progress" style="--w-track:rgba(108,140,255,0.2);--w-acc:var(--p-acc)"><span style="width:${ls.pct}%"></span></div>
          <div style="font-size:11.5px;color:var(--p-sec)">${ls.status} · Осталось: ${ls.left}</div>
        </div>
        <div class="p-card">
          <div style="font-size:12px;font-weight:600">Добавить урок</div>
          <div style="display:grid;grid-template-columns:1fr 72px;gap:6px">
            <input class="p-input" id="add-l-subj" placeholder="Предмет (напр. Химия)" />
            <input class="p-input" id="add-l-room" placeholder="Каб." />
          </div>
          <button type="button" class="p-btn" id="add-l-btn">Добавить в расписание</button>
        </div>
        ${S.lessons.map((l) => `
          <div class="p-card" style="flex-direction:row;justify-content:space-between;align-items:center">
            <div>
              <div style="font-size:13px;font-weight:600">${E.esc(l.subject)}</div>
              <div style="font-size:11px;color:var(--p-sec)">${l.start}–${l.end}${l.room ? " · каб. " + E.esc(l.room) : ""}</div>
            </div>
            <button type="button" class="phone-icon-btn" data-del-lesson="${l.id}" aria-label="Удалить">×</button>
          </div>
        `).join("")}`;

      const addBtn = document.getElementById("add-l-btn");
      if (addBtn) addBtn.addEventListener("click", () => {
        const subj = (document.getElementById("add-l-subj").value || "").trim();
        const room = (document.getElementById("add-l-room").value || "").trim();
        if (!subj) { showPhoneToast("Введите предмет"); return; }
        S.lessons.push({ id: "l" + Date.now(), day: 1, subject: subj, start: "13:25", end: "14:10", room });
        renderPhone(); renderHero(); renderSandbox(); renderMaterialDemos();
        showPhoneToast(`Урок «${subj}» добавлен`);
      });
      body.querySelectorAll("[data-del-lesson]").forEach((b) => b.addEventListener("click", () => {
        const id = b.getAttribute("data-del-lesson");
        S.lessons = S.lessons.filter((x) => x.id !== id);
        renderPhone(); renderHero(); renderSandbox(); renderMaterialDemos();
      }));
    } else {
      const pyRes = E.evalPython(S.pythonCode);
      body.innerHTML = `
        <div class="p-chips is-wrap">
          ${["{time}", "{next_lesson}", "{temp}", "{battery}", "{day_progress}", "{city}", "{owner}", "{water_ml}"].map((v) =>
            `<button type="button" class="p-chip" data-insert-var="${v}">${v}</button>`
          ).join("")}
        </div>
        <textarea class="p-textarea" id="py-editor" spellcheck="false">${E.esc(S.pythonCode)}</textarea>
        <button type="button" class="p-btn" id="py-run-btn">▶ Запустить и обновить виджет</button>
        <div class="p-card">
          <div style="font-size:11px;color:var(--p-sec);font-weight:600">Предпросмотр на столе</div>
          ${E.renderWidgetHTML("custom_python", S.theme, "4x2")}
        </div>
        <div class="p-card" style="font-size:11px;color:var(--p-sec);font-family:var(--font-mono)">
          title: "${E.esc(pyRes.title)}"<br/>body: "${E.esc(pyRes.body)}"
        </div>`;

      const ed = document.getElementById("py-editor");
      body.querySelectorAll("[data-insert-var]").forEach((b) => b.addEventListener("click", () => {
        if (!ed) return;
        ed.value += ` # ${b.getAttribute("data-insert-var")}`;
        S.pythonCode = ed.value;
      }));
      const run = document.getElementById("py-run-btn");
      if (run) run.addEventListener("click", () => {
        S.pythonCode = ed ? ed.value : S.pythonCode;
        renderPhone(); renderSandbox();
        showPhoneToast("Python-виджет обновлён");
      });
    }
  }

  function closePhoneModal() {
    const m = document.getElementById("phone-modal");
    if (m) { m.hidden = true; m.innerHTML = ""; }
  }

  function openPresetModal(kind) {
    const modal = document.getElementById("phone-modal");
    if (!modal) return;
    let draftTheme = S.theme;
    let draftPreset = { ...S.customPreset };

    function paint() {
      modal.hidden = false;
      modal.innerHTML = `
        <div class="phone-sheet">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <strong style="font-size:15px">Студия пресетов</strong>
            <button type="button" class="phone-icon-btn" id="pm-close">×</button>
          </div>
          ${E.renderWidgetHTML(kind, draftTheme, "4x2", { preset: draftPreset })}
          <div style="font-size:11px;color:var(--p-sec);font-weight:600">Готовые палитры</div>
          <div class="p-chips is-wrap">
            ${PALETTES.map((p, idx) => `<button type="button" class="p-chip" data-pal="${idx}">${p.name}</button>`).join("")}
          </div>
          <div style="font-size:11px;color:var(--p-sec);font-weight:600">Быстрый цвет фона</div>
          <div class="p-swatches">
            ${["#000000", "#16161A", "#1C2232", "#1E1410", "#10241D", "#FFFFFF", "#F6F4EF"].map((hx) =>
              `<button type="button" class="p-swatch" data-bg="${hx}" style="background:${hx}" aria-label="${hx}"></button>`
            ).join("")}
          </div>
          <input class="p-input" id="pm-text" placeholder="Свой текст на виджете..." value="${E.esc(draftPreset.text)}" />
          <div class="p-btn-row">
            <button type="button" class="p-btn p-btn-outline" id="pm-reset">Сброс</button>
            <button type="button" class="p-btn" id="pm-apply">Применить тему</button>
          </div>
        </div>`;

      modal.querySelector("#pm-close").addEventListener("click", closePhoneModal);
      modal.querySelectorAll("[data-pal]").forEach((b) => b.addEventListener("click", () => {
        const p = PALETTES[Number(b.getAttribute("data-pal"))];
        draftTheme = p.theme;
        draftPreset = { bg: p.bg, primary: p.primary, secondary: p.secondary, accent: p.accent, text: draftPreset.text };
        paint();
      }));
      modal.querySelectorAll("[data-bg]").forEach((b) => b.addEventListener("click", () => {
        draftPreset.bg = b.getAttribute("data-bg");
        draftPreset.primary = draftPreset.bg === "#FFFFFF" || draftPreset.bg === "#F6F4EF" ? "#111827" : "#FFFFFF";
        paint();
      }));
      modal.querySelector("#pm-text").addEventListener("input", (e) => { draftPreset.text = e.target.value; });
      modal.querySelector("#pm-reset").addEventListener("click", () => {
        draftPreset = { bg: "", primary: "", secondary: "", accent: "", text: "" };
        paint();
      });
      modal.querySelector("#pm-apply").addEventListener("click", () => {
        S.theme = draftTheme;
        S.heroTheme = draftTheme;
        S.customPreset = draftPreset;
        syncThemeTrackButtons();
        renderHero(); renderSandbox(); renderPhone();
        closePhoneModal();
        showPhoneToast(`Тема: ${draftTheme}`);
      });
    }
    paint();
  }

  function openOwnerEditModal() {
    const modal = document.getElementById("phone-modal");
    if (!modal) return;
    modal.hidden = false;
    const op = S.ownerProfile;
    modal.innerHTML = `
      <div class="phone-sheet">
        <div style="display:flex;justify-content:space-between;align-items:center">
          <strong style="font-size:15px">Обо мне (Визитка)</strong>
          <button type="button" class="phone-icon-btn" id="ow-close">×</button>
        </div>
        <input class="p-input" id="ow-name" placeholder="Имя" value="${E.esc(op.name)}" />
        <input class="p-input" id="ow-handle" placeholder="@handle" value="${E.esc(op.handle)}" />
        <input class="p-input" id="ow-bio" placeholder="Статус / о себе" value="${E.esc(op.bio)}" />
        <input class="p-input" id="ow-contact" placeholder="Контакт / GitHub / TG" value="${E.esc(op.contact)}" />
        <div class="p-btn-row">
          <button type="button" class="p-btn p-btn-outline" id="ow-back">Назад</button>
          <button type="button" class="p-btn" id="ow-save">Сохранить</button>
        </div>
      </div>`;
    modal.querySelector("#ow-close").addEventListener("click", closePhoneModal);
    modal.querySelector("#ow-back").addEventListener("click", openAboutModal);
    modal.querySelector("#ow-save").addEventListener("click", () => {
      S.ownerProfile = {
        name: (modal.querySelector("#ow-name").value || "Mark").trim(),
        handle: (modal.querySelector("#ow-handle").value || "").trim(),
        bio: (modal.querySelector("#ow-bio").value || "").trim(),
        contact: (modal.querySelector("#ow-contact").value || "").trim()
      };
      renderSandbox();
      renderPhone();
      openAboutModal();
      showPhoneToast("Профиль «Обо мне» обновлён");
    });
  }

  function openAboutModal() {
    const modal = document.getElementById("phone-modal");
    if (!modal) return;
    modal.hidden = false;
    modal.innerHTML = `
      <div class="phone-sheet">
        <div style="display:flex;justify-content:space-between;align-items:center">
          <strong style="font-size:15px">О приложении и разработчике</strong>
          <button type="button" class="phone-icon-btn" id="ab-close">×</button>
        </div>
        <div class="p-card" style="background:var(--p-surface-2)">
          <strong style="font-size:16px">MyWidgets v2.4.0</strong>
          <span style="font-size:11px;color:var(--p-sec)">27 виджетов · 10 тем · Android 8–16 · MIT · Без рекламы</span>
        </div>
        <div style="font-size:11px;color:var(--p-sec);font-weight:600">Разработчик</div>
        <div class="p-card">
          <strong style="font-size:13.5px">Mark (blinoed-UWU)</strong>
          <span style="font-size:11px;color:var(--p-sec)">github.com/blinoed-UWU/MyWidgets</span>
        </div>
        <div style="font-size:11px;color:var(--p-sec);font-weight:600">Обо мне (ваш профиль)</div>
        <div class="p-card">
          <strong style="font-size:13.5px">${E.esc(S.ownerProfile.name)} <span style="color:var(--p-acc);font-weight:500">${E.esc(S.ownerProfile.handle)}</span></strong>
          <span style="font-size:11px;color:var(--p-sec)">${E.esc(S.ownerProfile.bio)}</span>
          <button type="button" class="p-btn p-btn-outline" id="ab-edit-owner" style="margin-top:4px">Редактировать профиль</button>
        </div>
        <div class="p-btn-row">
          <button type="button" class="p-btn p-btn-outline" id="ab-back">Назад</button>
          <button type="button" class="p-btn" id="ab-done">Закрыть</button>
        </div>
      </div>`;
    modal.querySelector("#ab-close").addEventListener("click", closePhoneModal);
    modal.querySelector("#ab-done").addEventListener("click", closePhoneModal);
    modal.querySelector("#ab-back").addEventListener("click", openSettingsModal);
    modal.querySelector("#ab-edit-owner").addEventListener("click", openOwnerEditModal);
  }

  function openSettingsModal() {
    const modal = document.getElementById("phone-modal");
    if (!modal) return;
    modal.hidden = false;
    const themeOptions = [
      ["oled", "Чёрный"], ["mono_ink", "Контраст"], ["paper", "Бумага"], ["nord", "Норд"],
      ["emerald", "Изумруд"], ["liquid_glass", "Liquid Glass"], ["blur", "Матовое"],
      ["dark", "Тёмная"], ["light", "Светлая"], ["auto", "Авто"]
    ];
    modal.innerHTML = `
      <div class="phone-sheet">
        <div style="display:flex;justify-content:space-between;align-items:center">
          <strong style="font-size:15px">Настройки</strong>
          <button type="button" class="phone-icon-btn" id="st-close">×</button>
        </div>
        <div style="font-size:11.5px;color:var(--p-sec);font-weight:600">Применить тему ко всем 27 виджетам</div>
        <div class="p-chips is-wrap">
          ${themeOptions.map(([id, lbl]) =>
            `<button type="button" class="p-chip ${S.theme === id ? "is-active" : ""}" data-all-theme="${id}">${lbl}</button>`
          ).join("")}
        </div>
        <div style="font-size:11.5px;color:var(--p-sec);font-weight:600">Формат и углы</div>
        <div class="p-chips is-wrap">
          <button type="button" class="p-chip ${!S.useFahrenheit ? "is-active" : ""}" data-temp="c">°C</button>
          <button type="button" class="p-chip ${S.useFahrenheit ? "is-active" : ""}" data-temp="f">°F</button>
          <button type="button" class="p-chip ${!S.use12h ? "is-active" : ""}" data-clk="24">24ч</button>
          <button type="button" class="p-chip ${S.use12h ? "is-active" : ""}" data-clk="12">12ч</button>
          ${[14, 22, 28].map((r) => `<button type="button" class="p-chip ${S.cornerRadius === r ? "is-active" : ""}" data-rad="${r}">${r}dp</button>`).join("")}
        </div>
        <button type="button" class="p-btn p-btn-outline" id="st-about">О приложении и разработчике</button>
        <div style="font-size:11.5px;color:var(--p-sec);font-weight:600">Предпросмотр JSON-бэкапа (v3)</div>
        <pre style="margin:0;padding:10px;border-radius:12px;background:var(--p-surface-2);font-family:var(--font-mono);font-size:10px;max-height:110px;overflow:auto">${E.esc(JSON.stringify({
          formatVersion: 3,
          appThemeMode: S.appTheme,
          defaultWidgetTheme: S.theme,
          useFahrenheit: S.useFahrenheit,
          use12HourClock: S.use12h,
          cornerRadiusDp: S.cornerRadius,
          waterMl: S.water.currentMl
        }, null, 2))}</pre>
        <button type="button" class="p-btn" id="st-done">Готово</button>
      </div>`;
    modal.querySelector("#st-close").addEventListener("click", closePhoneModal);
    modal.querySelector("#st-done").addEventListener("click", closePhoneModal);
    modal.querySelector("#st-about").addEventListener("click", openAboutModal);
    modal.querySelectorAll("[data-temp]").forEach((b) => b.addEventListener("click", () => {
      S.useFahrenheit = b.getAttribute("data-temp") === "f";
      renderHero(); renderSandbox(); renderMaterialDemos(); openSettingsModal();
    }));
    modal.querySelectorAll("[data-clk]").forEach((b) => b.addEventListener("click", () => {
      S.use12h = b.getAttribute("data-clk") === "12";
      renderSandbox(); openSettingsModal();
    }));
    modal.querySelectorAll("[data-rad]").forEach((b) => b.addEventListener("click", () => {
      S.cornerRadius = Number(b.getAttribute("data-rad"));
      renderHero(); renderSandbox(); renderMaterialDemos(); openSettingsModal();
    }));
    modal.querySelectorAll("[data-all-theme]").forEach((b) => b.addEventListener("click", () => {
      const t = b.getAttribute("data-all-theme");
      S.theme = t; S.heroTheme = t;
      syncThemeTrackButtons();
      renderHero(); renderSandbox(); renderPhone();
      openSettingsModal();
      showPhoneToast(`Все виджеты → ${b.textContent}`);
    }));
  }

  function syncThemeTrackButtons() {
    document.querySelectorAll("#sandbox-theme-track .seg-btn").forEach((b) => {
      b.classList.toggle("is-active", b.getAttribute("data-theme") === S.theme);
    });
    document.querySelectorAll("#hero-theme-track .seg-btn").forEach((b) => {
      b.classList.toggle("is-active", b.getAttribute("data-hero-theme") === S.heroTheme);
    });
    refreshAllThumbs();
  }

  // --- Photo Gallery & Lightbox ---
  const GALLERY_SHOTS = [
    { title: "Рабочий стол · Liquid Glass", sub: "Многослойное оптическое стекло с бликом кромки", wp: "wp-titanium", theme: "liquid_glass", kinds: ["smart_brief", "clock", "next_lesson"] },
    { title: "Чистый чёрный OLED", sub: "Фон #000000 и кристальный белый текст #FFFFFF", wp: "wp-pitch", theme: "oled", kinds: ["next_lesson", "month_dot_matrix", "focus_timer"] },
    { title: "Матовое стекло", sub: "Сатиновая полупрозрачность на светлых обоях", wp: "wp-alpine", theme: "blur", kinds: ["weather_minimal", "smart_brief", "week_strip"] },
    { title: "Светлая тема", sub: "Аккуратный фарфоровый стиль без лишних акцентов", wp: "wp-alpine", theme: "light", kinds: ["daily_schedule", "todo_checklist", "day_progress"] },
    { title: "Северный лес · 3D ASCII", sub: "Интерактивная игральная кость и фокус-инструменты", wp: "wp-botanical", theme: "liquid_glass", kinds: ["ascii_shape", "habit_tracker", "quick_launch"] },
    { title: "Python Studio и сводка", sub: "Живой скрипт обновляет виджет прямо на экране", wp: "wp-titanium", theme: "dark", kinds: ["custom_python", "device_stats", "countdown"] }
  ];

  let lbIdx = 0;
  function renderShotStage(shot) {
    return `<div class="${shot.wp}" style="width:100%;height:100%;border-radius:16px;padding:12px;display:flex;flex-direction:column;gap:8px;justify-content:center;overflow:hidden;min-width:0">
      ${E.renderWidgetHTML(shot.kinds[0], shot.theme, "4x1")}
      <div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px;min-width:0">
        ${E.renderWidgetHTML(shot.kinds[1], shot.theme, "2x2")}
        ${E.renderWidgetHTML(shot.kinds[2], shot.theme, "2x2")}
      </div>
    </div>`;
  }

  function renderGallery() {
    const grid = document.getElementById("gallery-grid");
    if (!grid) return;
    grid.innerHTML = GALLERY_SHOTS.map((sh, i) => `
      <div class="shot-card" role="button" tabindex="0" data-shot="${i}" aria-label="${E.esc(sh.title)}">
        <div class="shot-thumb">${renderShotStage(sh)}</div>
        <div class="shot-meta"><strong>${E.esc(sh.title)}</strong><span>${E.esc(sh.sub)}</span></div>
      </div>
    `).join("");
    grid.querySelectorAll("[data-shot]").forEach((card) => {
      const idx = Number(card.getAttribute("data-shot"));
      card.addEventListener("click", () => openLightbox(idx));
      card.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " ") { e.preventDefault(); openLightbox(idx); }
      });
    });
  }

  let lastLightboxTrigger = null;
  function openLightbox(idx) {
    lastLightboxTrigger = document.activeElement;
    lbIdx = (idx + GALLERY_SHOTS.length) % GALLERY_SHOTS.length;
    const lb = document.getElementById("lightbox");
    const frame = document.getElementById("lb-frame");
    const cap = document.getElementById("lb-caption");
    const sh = GALLERY_SHOTS[lbIdx];
    frame.innerHTML = renderShotStage(sh);
    cap.textContent = `${sh.title} — ${sh.sub}`;
    lb.hidden = false;
    document.getElementById("lb-close")?.focus();
  }

  function closeLightbox() {
    document.getElementById("lightbox").hidden = true;
    if (lastLightboxTrigger && typeof lastLightboxTrigger.focus === "function") {
      lastLightboxTrigger.focus();
    }
    lastLightboxTrigger = null;
  }

  // --- Wire Controls ---
  document.addEventListener("DOMContentLoaded", () => {
    renderHero();
    renderSandbox();
    renderMaterialDemos();
    renderPhone();
    renderGallery();
    requestAnimationFrame(refreshAllThumbs);
    window.addEventListener("resize", refreshAllThumbs);

    // Hero theme switch
    document.querySelectorAll("#hero-theme-track .seg-btn").forEach((b) => {
      b.addEventListener("click", () => {
        S.heroTheme = b.getAttribute("data-hero-theme");
        document.querySelectorAll("#hero-theme-track .seg-btn").forEach((x) => x.classList.toggle("is-active", x === b));
        moveThumb(document.getElementById("hero-theme-track"));
        b.scrollIntoView({ behavior: "smooth", block: "nearest", inline: "center" });
        renderHero();
      });
    });

    // Sandbox theme switch
    document.querySelectorAll("#sandbox-theme-track .seg-btn").forEach((b) => {
      b.addEventListener("click", () => {
        S.theme = b.getAttribute("data-theme");
        document.querySelectorAll("#sandbox-theme-track .seg-btn").forEach((x) => {
          const act = x === b;
          x.classList.toggle("is-active", act);
          x.setAttribute("aria-selected", String(act));
        });
        moveThumb(document.getElementById("sandbox-theme-track"));
        b.scrollIntoView({ behavior: "smooth", block: "nearest", inline: "center" });
        renderSandbox();
        if (simTab === "widgets") renderPhone();
      });
    });

    // Sandbox size switch
    document.querySelectorAll("#sandbox-size-track .seg-btn").forEach((b) => {
      b.addEventListener("click", () => {
        S.size = b.getAttribute("data-size");
        document.querySelectorAll("#sandbox-size-track .seg-btn").forEach((x) => {
          const act = x === b;
          x.classList.toggle("is-active", act);
          x.setAttribute("aria-selected", String(act));
        });
        moveThumb(document.getElementById("sandbox-size-track"));
        renderSandbox();
      });
    });

    // Wallpaper dots
    document.querySelectorAll("#wallpaper-picker .wp-dot").forEach((b) => {
      b.addEventListener("click", () => {
        S.wallpaper = b.getAttribute("data-wp");
        document.querySelectorAll("#wallpaper-picker .wp-dot").forEach((x) => x.classList.toggle("is-active", x === b));
        renderSandbox();
      });
    });

    // Categories
    document.querySelectorAll("#sandbox-cat-pills .cat-pill").forEach((b) => {
      b.addEventListener("click", () => {
        S.cat = b.getAttribute("data-cat");
        document.querySelectorAll("#sandbox-cat-pills .cat-pill").forEach((x) => {
          const act = x === b;
          x.classList.toggle("is-active", act);
          x.setAttribute("aria-selected", String(act));
        });
        renderSandbox();
      });
    });

    // Sandbox live search
    document.getElementById("sandbox-search")?.addEventListener("input", (e) => {
      sandboxQuery = e.target.value || "";
      renderSandbox();
    });

    // Phone nav
    document.querySelectorAll(".phone-nav-btn").forEach((b) => {
      b.addEventListener("click", () => { simTab = b.getAttribute("data-sim-tab"); renderPhone(); });
    });
    document.getElementById("sim-theme-btn")?.addEventListener("click", () => {
      const order = ["dark", "oled", "light"];
      const labels = { dark: "Тёмная тема приложения", oled: "Чёрный OLED", light: "Светлая тема приложения" };
      S.appTheme = order[(order.indexOf(S.appTheme) + 1) % order.length];
      renderPhone();
      showPhoneToast(labels[S.appTheme]);
    });
    document.getElementById("sim-settings-btn")?.addEventListener("click", openSettingsModal);

    // Simulator jump links
    document.querySelectorAll("[data-sim-jump]").forEach((b) => {
      b.addEventListener("click", () => {
        const tgt = b.getAttribute("data-sim-jump");
        document.getElementById("simulator")?.scrollIntoView({ behavior: "smooth" });
        if (tgt === "presets") { simTab = "widgets"; renderPhone(); openPresetModal("next_lesson"); }
        else if (tgt === "settings") { openSettingsModal(); }
        else { simTab = tgt; renderPhone(); }
      });
    });

    // Mobile nav burger
    const burger = document.getElementById("nav-burger");
    const drawer = document.getElementById("nav-drawer");
    burger?.addEventListener("click", () => {
      const open = burger.getAttribute("aria-expanded") !== "true";
      burger.setAttribute("aria-expanded", String(open));
      drawer.hidden = !open;
    });
    drawer?.querySelectorAll("a").forEach((a) => a.addEventListener("click", () => {
      burger.setAttribute("aria-expanded", "false");
      drawer.hidden = true;
    }));

    // Lightbox controls
    document.getElementById("lb-close")?.addEventListener("click", closeLightbox);
    document.getElementById("lb-prev")?.addEventListener("click", () => openLightbox(lbIdx - 1));
    document.getElementById("lb-next")?.addEventListener("click", () => openLightbox(lbIdx + 1));
    document.getElementById("lightbox")?.addEventListener("click", (e) => {
      if (e.target.id === "lightbox") closeLightbox();
    });
    window.addEventListener("keydown", (e) => {
      const lb = document.getElementById("lightbox");
      if (lb && !lb.hidden) {
        if (e.key === "Escape") closeLightbox();
        if (e.key === "ArrowLeft") openLightbox(lbIdx - 1);
        if (e.key === "ArrowRight") openLightbox(lbIdx + 1);
      }
    });

    // Subtle parallax on hero backdrop (pointer fine only)
    if (!reducedMotion && window.matchMedia("(hover: hover) and (pointer: fine)").matches) {
      const hero = document.querySelector(".hero");
      const bd = document.getElementById("hero-backdrop");
      hero?.addEventListener("pointermove", (e) => {
        const dx = ((e.clientX / window.innerWidth) - 0.5) * -18;
        const dy = ((e.clientY / window.innerHeight) - 0.5) * -14;
        bd?.style.setProperty("--bg-px", `${dx}px`);
        bd?.style.setProperty("--bg-py", `${dy}px`);
      });
    }

    // Orchestrated IntersectionObserver reveals
    const revObserver = new IntersectionObserver((entries) => {
      entries.forEach((en) => {
        if (en.isIntersecting) {
          en.target.classList.add("is-visible");
          revObserver.unobserve(en.target);
        }
      });
    }, { threshold: 0.02, rootMargin: "0px 0px -12px 0px" });
    document.querySelectorAll(".reveal").forEach((el) => revObserver.observe(el));

    // Dynamic light/dark sticky nav surface + subtle scroll progress bar
    const nav = document.getElementById("site-nav");
    const navProgress = document.getElementById("nav-progress");
    const lightSections = Array.from(document.querySelectorAll(".section-light"));
    function updateNavTone() {
      const y = 32;
      const onLight = lightSections.some((s) => {
        const r = s.getBoundingClientRect();
        return r.top <= y && r.bottom >= y;
      });
      nav?.classList.toggle("is-light", onLight);
      if (navProgress) {
        const max = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
        const pct = Math.min(1, Math.max(0, window.scrollY / max));
        navProgress.style.transform = `scaleX(${pct.toFixed(4)})`;
      }
    }
    window.addEventListener("scroll", updateNavTone, { passive: true });
    updateNavTone();
  });
})();
