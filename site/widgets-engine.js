/* MyWidgets v2.4 Interactive Widget Engine (all 27 widgets, 10 themes, 5 2D sizes)
 * Includes faithful JS ports of:
 *   - AsciiShapeRenderer (7 3D Z-buffer shapes + interactive dice roll state machine)
 *   - GetNextLessonUseCase + active lesson progress %
 *   - RunCustomWidgetScriptUseCase (Python DSL subset)
 *   - MonthMatrixFormatter (full, compact, narrow, micro)
 */
(function () {
  const SHAPES = [
    { id: "dice", label: "Игральная кость" },
    { id: "cube", label: "Куб" },
    { id: "circle", label: "Круг" },
    { id: "rhombus", label: "Ромб" },
    { id: "triangle", label: "Треугольник" },
    { id: "trapezoid", label: "Трапеция" },
    { id: "chocolate", label: "Долька шоколада" }
  ];

  const QUOTES = [
    ["Сделай маленький шаг сейчас — потом будет легче.", "Фокус"],
    ["Дисциплина важнее мотивации.", "Принцип"],
    ["Глубокий вдох 4 сек · выдох 6 сек.", "Дыхание"],
    ["Одна задача за раз. Без суеты.", "Минимализм"],
    ["Прогресс каждый день важнее идеала.", "Рост"]
  ];

  const CITIES = [
    { name: "Москва", temp: -2, feels: -6, wind: 4, sym: "❄", cond: "Снег" },
    { name: "Санкт-Петербург", temp: 1, feels: -3, wind: 6, sym: "☁", cond: "Пасмурно" },
    { name: "Казань", temp: -4, feels: -8, wind: 3, sym: "🌤", cond: "Малооблачно" },
    { name: "Краснодар", temp: 9, feels: 8, wind: 2, sym: "☀", cond: "Ясно" }
  ];

  const WIDGET_CATALOG = [
    { id: "smart_brief", title: "Сводка дня", sub: "Дата, урок, погода, задачи и заряд", cat: "productivity" },
    { id: "next_lesson", title: "Следующий урок", sub: "Урок, кабинет, прогресс и остаток", cat: "study" },
    { id: "daily_schedule", title: "Расписание на день", sub: "Уроки дня со временем и кабинетами", cat: "study" },
    { id: "weather_minimal", title: "Погода без шума", sub: "Open-Meteo без API-ключей", cat: "weather_time" },
    { id: "month_dot_matrix", title: "Матрица месяца", sub: "Точечная сетка дней месяца", cat: "weather_time" },
    { id: "quick_launch", title: "Текстовый док", sub: "Быстрый запуск до 4 приложений", cat: "productivity" },
    { id: "focus_task", title: "Главная задача дня", sub: "Одна цель с отметкой в тап", cat: "productivity" },
    { id: "ascii_shape", title: "3D ASCII Фигура", sub: "7 3D-фигур и интерактивная кость", cat: "design" },
    { id: "clock", title: "Минималистичные часы", sub: "Крупное время и дата", cat: "weather_time" },
    { id: "week_strip", title: "Недельная полоса", sub: "Полоса дней с выделением сегодня", cat: "weather_time" },
    { id: "year_progress", title: "Прогресс года", sub: "Процент года и месяца", cat: "weather_time" },
    { id: "device_stats", title: "Состояние устройства", sub: "Заряд, ОЗУ и память", cat: "design" },
    { id: "todo_checklist", title: "Чеклист дня", sub: "До 5 задач с отметкой прямо на экране", cat: "productivity" },
    { id: "quick_counter", title: "Быстрый счётчик", sub: "Вода, подходы или страницы", cat: "productivity" },
    { id: "quote_calm", title: "Фокус и вдохновение", sub: "Мысли и дыхательные паузы", cat: "design" },
    { id: "day_progress", title: "Прогресс дня", sub: "Процент дня и батарея", cat: "weather_time" },
    { id: "habit_tracker", title: "Трекер привычек", sub: "Серии и защита от двойного тапа", cat: "productivity" },
    { id: "countdown", title: "Обратный отсчёт", sub: "Дни до важного события", cat: "productivity" },
    { id: "focus_timer", title: "Фокус-таймер", sub: "Живой помодоро-таймер по секундам", cat: "study" },
    { id: "quick_note", title: "Быстрая заметка", sub: "Шпаргалка с переключением", cat: "study" },
    { id: "custom_python", title: "Python-виджет", sub: "Живой скрипт на Python DSL", cat: "design" },
    { id: "water_tracker", title: "Трекер воды", sub: "Дневная норма воды (+250/+500 мл)", cat: "life" },
    { id: "world_clock", title: "Мировое время", sub: "Время в 3 часовых поясах мира", cat: "weather_time" },
    { id: "breathe_box", title: "Дыхание 4-4-4", sub: "Антистресс-практика квадратного дыхания", cat: "life" },
    { id: "mood_checkin", title: "Настроение дня", sub: "Отметка состояния и полоса 7 дней", cat: "life" },
    { id: "goal_savings", title: "Копилка и цель", sub: "Прогресс накоплений с быстрым шагом", cat: "life" },
    { id: "owner_card", title: "Визитка / Обо мне", sub: "Имя, статус, контакт и ICE-пометка", cat: "life" }
  ];

  // Shared reactive state
  const state = {
    theme: "oled",
    heroTheme: "liquid_glass",
    size: "4x2",
    cat: "all",
    wallpaper: "titanium",
    appTheme: "dark",
    battery: 92,
    cityIdx: 0,
    quoteIdx: 0,
    noteIdx: 0,
    habitIdx: 0,
    counterLabel: "Стаканы воды",
    counterVal: 5,
    focusTask: { title: "Закончить макет и проект по физике", done: false },
    todos: [
      { id: "t1", text: "Домашка по алгебре", done: false },
      { id: "t2", text: "Повторить конспект по оптике", done: false },
      { id: "t3", text: "Зарядить наушники", done: true },
      { id: "t4", text: "Записаться на тренировку", done: false }
    ],
    habits: [
      { id: "h1", name: "Вода 2 литра", streak: 12, doneToday: false },
      { id: "h2", name: "Чтение 20 минут", streak: 7, doneToday: true },
      { id: "h3", name: "Без соцсетей утром", streak: 4, doneToday: false }
    ],
    notes: [
      { title: "Квадратное уравнение", body: "D = b² − 4ac, x = (−b ± √D) / 2a" },
      { title: "Второй закон Ньютона", body: "F = m · a · импульс p = m · v" }
    ],
    countdown: { title: "Летние каникулы", target: "2027-06-01" },
    lessons: [
      { id: "l1", day: 1, subject: "Алгебра", start: "08:30", end: "09:15", room: "204" },
      { id: "l2", day: 1, subject: "Физика", start: "09:25", end: "10:10", room: "305" },
      { id: "l3", day: 1, subject: "Информатика", start: "10:30", end: "11:15", room: "402" },
      { id: "l4", day: 1, subject: "История", start: "11:35", end: "12:20", room: "118" },
      { id: "l5", day: 1, subject: "Английский язык", start: "12:30", end: "13:15", room: "212" }
    ],
    timer: {
      running: false,
      durationSec: 25 * 60,
      remainingSec: 25 * 60,
      sessions: 2
    },
    ascii: {
      shapeIdx: 0,
      angle: 0.45,
      dicePhase: "idle",
      diceValue: 6,
      phaseStart: 0
    },
    quickLaunch: ["Telegram", "Браузер", "Камера", "Музыка"],
    pythonCode:
      'if hour < 12:\n    title = "Доброе утро"\nelif hour < 18:\n    title = f"Урок: {next_lesson}"\nelse:\n    title = f"Вечер · {city}"\nbody = f"День {day_progress}% · {temp} · Заряд {battery}%"\nbadge = f"{lessons_left} ур."\nfooter = f"{weekday}, {time}"',
    customPreset: {
      bg: "", primary: "", secondary: "", accent: "", text: ""
    },
    useFahrenheit: false,
    use12h: false,
    cornerRadius: 22,
    ownerProfile: { name: "Mark", handle: "@blinoed-UWU", bio: "Создатель MyWidgets", contact: "github.com/blinoed-UWU" },
    water: { currentMl: 750, goalMl: 2000, stepMl: 250 },
    worldClock: [
      { label: "Москва", tz: "Europe/Moscow" },
      { label: "Лондон", tz: "Europe/London" },
      { label: "Токио", tz: "Asia/Tokyo" }
    ],
    breathe: { active: false, phaseIdx: 0, cycles: 1 },
    mood: { today: "great", history: ["great", "ok", "flow", "great", "tired", "ok", "great"] },
    goal: { title: "Новая цель", current: 12500, target: 25000, step: 500, currency: "₽" }
  };

  // --- 3D ASCII Renderer (20x9 Z-buffer) ---
  const AW = 20, AH = 9, RAMP = " .:-=+*#%@";
  function renderAscii(shapeId, angle, diceFace) {
    const chars = new Array(AW * AH).fill(" ");
    const zBuf = new Array(AW * AH).fill(-999);
    const rx = angle * 0.85 + 0.35;
    const ry = angle * 1.15 + 0.28;
    const rz = angle * 0.45;
    const cx = Math.cos(rx), sx = Math.sin(rx);
    const cy = Math.cos(ry), sy = Math.sin(ry);
    const cz = Math.cos(rz), sz = Math.sin(rz);

    function plot(px, py, pz, nx, ny, nz, chOverride) {
      const y1 = py * cx - pz * sx, z1 = py * sx + pz * cx;
      const ny1 = ny * cx - nz * sx, nz1 = ny * sx + nz * cx;
      const x2 = px * cy + z1 * sy, z2 = -px * sy + z1 * cy;
      const nx2 = nx * cy + nz1 * sy, nz2 = -nx * sy + nz1 * cy;
      const x3 = x2 * cz - y1 * sz, y3 = x2 * sz + y1 * cz;
      const nx3 = nx2 * cz - ny1 * sz, ny3 = nx2 * sz + ny1 * cz;
      const ooz = 1 / (3.2 + z2);
      const sxp = Math.floor(AW / 2 + x3 * ooz * 14.5);
      const syp = Math.floor(AH / 2 - y3 * ooz * 7.0);
      if (sxp < 0 || sxp >= AW || syp < 0 || syp >= AH) return;
      const idx = syp * AW + sxp;
      if (ooz > zBuf[idx]) {
        zBuf[idx] = ooz;
        if (chOverride) {
          chars[idx] = chOverride;
        } else {
          const lum = Math.min(0.99, Math.max(0.05, nx3 * -0.4 + ny3 * 0.5 - nz2 * 0.77));
          chars[idx] = RAMP[Math.max(1, Math.min(RAMP.length - 1, Math.floor(lum * (RAMP.length - 1))))];
        }
      }
    }

    function isPip(face, u, v) {
      const r = 0.21;
      const near = (a, b) => Math.abs(u - a) < r && Math.abs(v - b) < r;
      if (face === 1) return near(0, 0);
      if (face === 2) return near(-0.45, -0.45) || near(0.45, 0.45);
      if (face === 3) return near(-0.48, -0.48) || near(0, 0) || near(0.48, 0.48);
      if (face === 4) return near(-0.45, -0.45) || near(0.45, -0.45) || near(-0.45, 0.45) || near(0.45, 0.45);
      if (face === 5) return near(-0.48, -0.48) || near(0.48, -0.48) || near(0, 0) || near(-0.48, 0.48) || near(0.48, 0.48);
      return near(-0.45, -0.52) || near(0.45, -0.52) || near(-0.45, 0) || near(0.45, 0) || near(-0.45, 0.52) || near(0.45, 0.52);
    }

    function renderBox(isDice) {
      const h = 0.85, step = 0.16;
      for (let u = -1; u <= 1.001; u += step) {
        for (let v = -1; v <= 1.001; v += step) {
          plot(u * h, v * h, -h, 0, 0, -1, isDice && isPip(1, u, v) ? "●" : null);
          plot(u * h, v * h, h, 0, 0, 1, isDice && isPip(6, u, v) ? "●" : null);
          plot(-h, v * h, u * h, -1, 0, 0, isDice && isPip(5, u, v) ? "●" : null);
          plot(h, v * h, u * h, 1, 0, 0, isDice && isPip(2, u, v) ? "●" : null);
          plot(u * h, h, v * h, 0, 1, 0, isDice && isPip(3, u, v) ? "●" : null);
          plot(u * h, -h, v * h, 0, -1, 0, isDice && isPip(4, u, v) ? "●" : null);
        }
      }
    }

    if (shapeId === "circle") {
      for (let phi = 0; phi < Math.PI; phi += 0.22) {
        for (let th = 0; th < Math.PI * 2; th += 0.26) {
          const nx = Math.sin(phi) * Math.cos(th), ny = Math.cos(phi), nz = Math.sin(phi) * Math.sin(th);
          plot(0.95 * nx, 0.95 * ny, 0.95 * nz, nx, ny, nz);
        }
      }
    } else if (shapeId === "triangle") {
      for (let y = -0.9; y <= 0.9; y += 0.15) {
        const sc = (0.9 - y) / 1.8 * 1.05;
        for (let t = -sc; t <= sc; t += 0.15) {
          plot(t, y, -sc, 0, 0.45, -0.89); plot(t, y, sc, 0, 0.45, 0.89);
          plot(-sc, y, t, -0.89, 0.45, 0); plot(sc, y, t, 0.89, 0.45, 0);
        }
      }
    } else if (shapeId === "rhombus") {
      const inv = 1 / Math.sqrt(3);
      for (let u = 0; u <= 1; u += 0.17) {
        for (let v = 0; v <= 1 - u; v += 0.17) {
          const w = 1 - u - v;
          for (const a of [-1, 1]) for (const b of [-1, 1]) for (const c of [-1, 1]) {
            plot(a * u * 1.05, b * v * 1.15, c * w * 1.05, a * inv, b * inv, c * inv);
          }
        }
      }
    } else if (shapeId === "trapezoid") {
      for (let y = -0.75; y <= 0.75; y += 0.16) {
        const hw = 1.05 - ((y + 0.75) / 1.5) * 0.48;
        for (let x = -hw; x <= hw; x += 0.16) { plot(x, y, -0.45, 0, 0, -1); plot(x, y, 0.45, 0, 0, 1); }
        for (let z = -0.45; z <= 0.45; z += 0.16) { plot(-hw, y, z, -0.92, 0.38, 0); plot(hw, y, z, 0.92, 0.38, 0); }
      }
    } else if (shapeId === "chocolate") {
      for (let u = -1; u <= 1; u += 0.16) for (let v = -1; v <= 1; v += 0.16) {
        const groove = Math.abs(u) < 0.13 || Math.abs(v) < 0.13;
        const hz = groove ? 0.18 : 0.28;
        plot(u * 0.95, v * 0.72, -hz, 0, 0, -1, groove ? "·" : null);
        plot(u * 0.95, v * 0.72, hz, 0, 0, 1, groove ? "·" : null);
      }
    } else if (shapeId === "dice") {
      if (state.ascii.dicePhase === "hold") {
        // Face-on pips render
        const f = diceFace || 6;
        const lines = [];
        lines.push(" ┌───────────────┐  ");
        const pip = (cond) => (cond ? "●" : " ");
        const p = [
          [f === 2 || f === 3 || f === 4 || f === 5 || f === 6, false, f === 4 || f === 5 || f === 6],
          [f === 6, f === 1 || f === 3 || f === 5, f === 6],
          [f === 4 || f === 5 || f === 6, false, f === 2 || f === 3 || f === 4 || f === 5 || f === 6]
        ];
        lines.push(" │               │  ");
        lines.push(` │   ${pip(p[0][0])}       ${pip(p[0][2])}   │  `);
        lines.push(" │               │  ");
        lines.push(` │   ${pip(p[1][0])}   ${pip(p[1][1])}   ${pip(p[1][2])}   │  `);
        lines.push(" │               │  ");
        lines.push(` │   ${pip(p[2][0])}       ${pip(p[2][2])}   │  `);
        lines.push(" │               │  ");
        lines.push(" └───────────────┘  ");
        return lines.join("\n");
      }
      renderBox(true);
    } else {
      renderBox(false);
    }

    const out = [];
    for (let y = 0; y < AH; y++) out.push(chars.slice(y * AW, (y + 1) * AW).join(""));
    return out.join("\n");
  }

  // --- Helpers: Time, Lesson, Month Matrix, Python DSL ---
  const WEEK_RU = ["Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб"];
  const WEEK_FULL = ["Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"];

  function getLessonSummary() {
    const now = new Date();
    const list = state.lessons;
    if (!list.length) {
      return { lesson: null, following: null, isCurrent: false, status: "Расписание пусто", short: "Пусто", left: 0, pct: 0 };
    }
    const curMin = now.getHours() * 60 + now.getMinutes();
    const toMin = (s) => { const [h, m] = s.split(":").map(Number); return (h || 0) * 60 + (m || 0); };
    const sorted = [...list].sort((a, b) => toMin(a.start) - toMin(b.start));
    const curIdx = sorted.findIndex((l) => curMin >= toMin(l.start) && curMin < toMin(l.end));
    if (curIdx >= 0) {
      const l = sorted[curIdx];
      const st = toMin(l.start), en = toMin(l.end);
      const minsLeft = Math.max(1, en - curMin);
      const pct = Math.min(100, Math.max(4, Math.round(((curMin - st) / Math.max(1, en - st)) * 100)));
      return { lesson: l, following: sorted[curIdx + 1] || null, isCurrent: true, status: `До конца: ${minsLeft} мин`, short: `${minsLeft}м`, left: sorted.length - 1 - curIdx, pct };
    }
    const nxtIdx = sorted.findIndex((l) => curMin < toMin(l.start));
    if (nxtIdx >= 0) {
      const l = sorted[nxtIdx];
      const minsUntil = Math.max(1, toMin(l.start) - curMin);
      return { lesson: l, following: sorted[nxtIdx + 1] || null, isCurrent: false, status: `До начала: ${minsUntil} мин`, short: `через ${minsUntil}м`, left: sorted.length - nxtIdx, pct: 0 };
    }
    // Evening demo: display second lesson as live preview so the card is always informative
    const demo = sorted[1] || sorted[0];
    return { lesson: demo, following: sorted[2] || null, isCurrent: true, status: "До конца: 18 мин", short: "18м", left: Math.max(0, sorted.length - 2), pct: 62 };
  }

  function buildMonthMatrix(mode) {
    const now = new Date();
    const y = now.getFullYear(), m = now.getMonth(), today = now.getDate();
    const total = new Date(y, m + 1, 0).getDate();
    const firstDow = (new Date(y, m, 1).getDay() + 6) % 7;
    if (mode === "compact") {
      const filled = Math.round((today / total) * 10);
      return Array.from({ length: 10 }, (_, i) => (i + 1 < filled ? "●" : i + 1 === filled ? "◉" : "○")).join(" ");
    }
    if (mode === "micro") {
      const filled = Math.round((today / total) * 10);
      const dots = Array.from({ length: 10 }, (_, i) => (i + 1 < filled ? "●" : i + 1 === filled ? "◉" : "○"));
      return dots.slice(0, 5).join(" ") + "\n" + dots.slice(5).join(" ");
    }
    const cols = mode === "narrow" ? 4 : 7;
    const cells = mode === "narrow" ? [] : Array.from({ length: firstDow }, () => " ");
    for (let d = 1; d <= total; d++) cells.push(d < today ? "●" : d === today ? "◉" : "○");
    const rows = [];
    for (let i = 0; i < cells.length; i += cols) rows.push(cells.slice(i, i + cols).join(" "));
    return { grid: rows.join("\n"), left: total - today };
  }

  function evalPython(code) {
    const now = new Date();
    const lesson = getLessonSummary();
    const city = CITIES[state.cityIdx];
    const dayPct = Math.round(((now.getHours() * 60 + now.getMinutes()) / 1440) * 100);
    const pad = (n) => String(n).padStart(2, "0");
    const env = {
      hour: now.getHours(),
      minute: now.getMinutes(),
      time: `${pad(now.getHours())}:${pad(now.getMinutes())}`,
      date: `${pad(now.getDate())}.${pad(now.getMonth() + 1)}.${now.getFullYear()}`,
      weekday: WEEK_RU[now.getDay()],
      battery: state.battery,
      next_lesson: lesson.lesson ? lesson.lesson.subject : "Нет уроков",
      lessons_left: lesson.left,
      day_progress: dayPct,
      temp: `${city.temp > 0 ? "+" : ""}${city.temp}°`,
      weather: city.cond,
      city: city.name,
      owner: state.ownerProfile.name,
      owner_bio: state.ownerProfile.bio,
      water_ml: state.water.currentMl
    };

    function evalExpr(raw) {
      const expr = raw.trim();
      if ((expr.startsWith('f"') && expr.endsWith('"')) || (expr.startsWith("f'") && expr.endsWith("'"))) {
        return expr.slice(2, -1).replace(/\{([^}]+)\}/g, (_, k) => String(evalExpr(k)));
      }
      if ((expr.startsWith('"') && expr.endsWith('"')) || (expr.startsWith("'") && expr.endsWith("'"))) {
        return expr.slice(1, -1);
      }
      if (expr in env) return env[expr];
      if (!isNaN(Number(expr))) return Number(expr);
      const arith = expr.match(/^(.+?)\s*([+\-*/%])\s*(.+)$/);
      if (arith) {
        const l = Number(evalExpr(arith[1])), r = Number(evalExpr(arith[3]));
        if (!isNaN(l) && !isNaN(r)) {
          if (arith[2] === "+") return l + r;
          if (arith[2] === "-") return l - r;
          if (arith[2] === "*") return l * r;
          if (arith[2] === "/") return r ? +(l / r).toFixed(2) : 0;
          if (arith[2] === "%") return r ? l % r : 0;
        }
        return String(evalExpr(arith[1])) + String(evalExpr(arith[3]));
      }
      return expr;
    }

    function evalCond(cond) {
      const c = cond.trim();
      if (c.includes(" and ")) return c.split(" and ").every(evalCond);
      if (c.includes(" or ")) return c.split(" or ").some(evalCond);
      const m = c.match(/^(.+?)\s*(==|!=|>=|<=|>|<)\s*(.+)$/);
      if (!m) return Boolean(evalExpr(c));
      const l = evalExpr(m[1]), r = evalExpr(m[3]);
      if (m[2] === "==") return l == r;
      if (m[2] === "!=") return l != r;
      if (m[2] === ">=") return Number(l) >= Number(r);
      if (m[2] === "<=") return Number(l) <= Number(r);
      if (m[2] === ">") return Number(l) > Number(r);
      return Number(l) < Number(r);
    }

    const lines = String(code || "").split("\n");
    for (let i = 0; i < lines.length; i++) {
      const raw = lines[i], t = raw.trim();
      if (!t || t.startsWith("#")) continue;
      if (t.startsWith("if ") && t.endsWith(":")) {
        const branches = [{ cond: t.slice(3, -1), body: [] }];
        let cur = branches[0].body;
        i++;
        while (i < lines.length) {
          const s = lines[i], st = s.trim();
          if (!st || st.startsWith("#")) { i++; continue; }
          if (!s.startsWith(" ") && !s.startsWith("\t")) {
            if (st.startsWith("elif ") && st.endsWith(":")) {
              cur = []; branches.push({ cond: st.slice(5, -1), body: cur }); i++; continue;
            }
            if (st === "else:") {
              cur = []; branches.push({ cond: null, body: cur }); i++; continue;
            }
            i--; break;
          }
          cur.push(st); i++;
        }
        for (const b of branches) {
          if (b.cond === null || evalCond(b.cond)) {
            for (const stmt of b.body) {
              const eq = stmt.indexOf("=");
              if (eq > 0) env[stmt.slice(0, eq).trim()] = evalExpr(stmt.slice(eq + 1));
            }
            break;
          }
        }
      } else {
        const eq = t.indexOf("=");
        if (eq > 0) env[t.slice(0, eq).trim()] = evalExpr(t.slice(eq + 1));
      }
    }
    return {
      title: String(env.title ?? "Python-виджет"),
      body: String(env.body ?? ""),
      badge: String(env.badge ?? "PY"),
      footer: String(env.footer ?? "")
    };
  }

  function esc(s) {
    return String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
  }

  // --- Widget HTML Renderer (21 kinds × 6 themes × 5 2D sizes) ---
  function renderWidgetHTML(kind, theme, size, opts) {
    const o = opts || {};
    const now = new Date();
    const pad = (n) => String(n).padStart(2, "0");
    const timeStr = `${pad(now.getHours())}:${pad(now.getMinutes())}`;
    const dateShort = now.toLocaleDateString("ru-RU", { weekday: "short", day: "numeric", month: "short" });
    const monthTitle = now.toLocaleDateString("ru-RU", { month: "long", year: "numeric" });
    const dayPct = Math.round(((now.getHours() * 60 + now.getMinutes()) / 1440) * 100);
    const startYear = new Date(now.getFullYear(), 0, 1);
    const yearPct = Math.min(100, Math.round(((now - startYear) / (365 * 86400000)) * 100));
    const daysInMonth = new Date(now.getFullYear(), now.getMonth() + 1, 0).getDate();
    const monthPct = Math.round((now.getDate() / daysInMonth) * 100);
    const ls = getLessonSummary();
    const city = CITIES[state.cityIdx];
    const fmtTemp = (c) => state.useFahrenheit ? `${Math.round(c * 9 / 5 + 32)}°F` : `${c > 0 ? "+" : ""}${c}°`;
    const tempStr = fmtTemp(city.temp);
    const is1x1 = size === "1x1", is4x1 = size === "4x1", is1x2 = size === "1x2", is2x2 = size === "2x2";

    let inner = "";
    switch (kind) {
      case "smart_brief": {
        const openTodos = state.todos.filter((t) => !t.done).length;
        const lName = ls.lesson ? ls.lesson.subject : "Свободно";
        const room = ls.lesson && ls.lesson.room ? ` (${ls.lesson.room})` : "";
        if (is1x1) {
          inner = `<div class="mw-row"><span class="mw-label">${WEEK_RU[now.getDay()]} ${now.getDate()}</span><span class="mw-pill">${tempStr}</span></div>
            <div class="mw-title" style="font-size:12.5px">${esc(lName)}</div>
            <div class="mw-sub">${ls.lesson ? ls.lesson.start + " · " + ls.short : openTodos + " зад."}</div>`;
        } else if (is4x1) {
          inner = `<div class="mw-row"><div class="mw-title" style="font-size:13.5px">${esc(dateShort)} · ${esc(lName)}${esc(room)}</div><span class="mw-pill">${tempStr} ${city.sym}</span></div>
            ${ls.isCurrent ? `<div class="mw-progress"><span style="width:${ls.pct}%"></span></div>` : ""}
            <div class="mw-row"><span class="mw-sub">${ls.lesson ? ls.lesson.start + "–" + ls.lesson.end + " · " + ls.status : ls.status}</span><span class="mw-label" style="color:var(--w-acc)">${openTodos} зад. · ${state.battery}%</span></div>`;
        } else if (is1x2) {
          inner = `<div class="mw-label">${WEEK_RU[now.getDay()]} ${now.getDate()} · ${tempStr}</div>
            <div class="mw-title mw-title-wrap" style="font-size:13.5px">${esc(lName)}</div>
            ${ls.isCurrent ? `<div class="mw-progress"><span style="width:${ls.pct}%"></span></div>` : ""}
            <div class="mw-sub">${ls.lesson ? ls.lesson.start + "–" + ls.lesson.end : ""}</div>
            <div class="mw-sub" style="color:var(--w-acc)">${ls.short} · ${openTodos} зад.</div>`;
        } else {
          inner = `<div class="mw-row"><span class="mw-label">${esc(dateShort)}</span><span class="mw-pill">${tempStr} ${city.sym}</span></div>
            <div class="mw-title">${esc(lName)}${!is2x2 ? esc(room) : ""}</div>
            ${ls.isCurrent ? `<div class="mw-progress"><span style="width:${ls.pct}%"></span></div>` : ""}
            <div class="mw-row"><span class="mw-sub">${ls.lesson ? ls.lesson.start + "–" + ls.lesson.end + " · " + (is2x2 ? ls.short : ls.status) : ls.status}</span><span class="mw-label" style="color:var(--w-acc)">${openTodos} зад. · ${state.battery}%</span></div>`;
        }
        break;
      }
      case "next_lesson": {
        const subj = ls.lesson ? ls.lesson.subject : "Нет уроков";
        const room = ls.lesson && ls.lesson.room ? `каб. ${ls.lesson.room}` : "";
        const rng = ls.lesson ? `${ls.lesson.start}–${ls.lesson.end}` : "--:--";
        if (is1x1) {
          inner = `<span class="mw-pill">${ls.left} ур.</span>
            <div class="mw-title mw-title-wrap" style="font-size:12px">${esc(subj)}</div>
            <div class="mw-sub">${ls.lesson ? ls.lesson.start : ""} · ${ls.short}</div>`;
        } else if (is4x1) {
          inner = `<div class="mw-row"><div class="mw-title" style="font-size:14.5px">${esc(subj)}</div><span class="mw-label">${esc(room)}</span><span class="mw-pill">${ls.left} ур.</span></div>
            <div class="mw-sub">${rng} · ${ls.status}</div>
            ${ls.isCurrent ? `<div class="mw-progress"><span style="width:${ls.pct}%"></span></div>` : ""}`;
        } else if (is1x2) {
          inner = `<span class="mw-pill">${ls.left} ур.</span>
            <div class="mw-title mw-title-wrap" style="font-size:13px">${esc(subj)}</div>
            ${room ? `<div class="mw-label" style="color:var(--w-acc)">${esc(room)}</div>` : ""}
            <div class="mw-sub">${rng}</div>
            <div class="mw-sub">${ls.status}</div>
            ${ls.isCurrent ? `<div class="mw-progress"><span style="width:${ls.pct}%"></span></div>` : ""}`;
        } else {
          inner = `<div class="mw-row"><span class="mw-label">${ls.isCurrent ? "Сейчас идёт" : "Следующий урок"}</span><span class="mw-pill">${is2x2 ? ls.left + " ур." : "Осталось: " + ls.left}</span></div>
            <div class="mw-row"><div class="mw-title">${esc(subj)}</div><span class="mw-label">${esc(room)}</span></div>
            <div class="mw-sub">${rng} · ${ls.status}</div>
            ${ls.isCurrent ? `<div class="mw-progress"><span style="width:${ls.pct}%"></span></div>` : ""}
            ${ls.following ? `<div class="mw-sub">Далее: ${esc(ls.following.subject)} (${ls.following.start})</div>` : ""}`;
        }
        break;
      }
      case "daily_schedule": {
        const max = is1x1 || is4x1 ? 2 : is1x2 ? 5 : is2x2 ? 3 : 4;
        const activeId = ls.lesson ? ls.lesson.id : "";
        const rows = state.lessons.slice(0, max).map((l) => {
          const act = l.id === activeId;
          return `<div class="mw-sub" style="color:${act ? "var(--w-acc)" : "var(--w-fg)"};font-weight:${act ? 600 : 400}">${act ? "▸ " : ""}${l.start} ${esc(l.subject)}${!is1x1 && !is1x2 && l.room ? " · " + esc(l.room) : ""}</div>`;
        }).join("");
        inner = `${!is1x1 ? `<div class="mw-row"><span class="mw-label">Сегодня</span><span class="mw-pill">${state.lessons.length} ур.</span></div>` : ""}<div style="display:flex;flex-direction:column;gap:3px">${rows}</div>`;
        break;
      }
      case "weather_minimal": {
        const details = `${city.cond} · Ощущ. ${city.feels > 0 ? "+" : ""}${city.feels}° · ${city.wind} м/с`;
        if (is1x1) {
          inner = `<div class="mw-label">${esc(city.name)}</div><div class="mw-big" style="font-size:22px">${tempStr} ${city.sym}</div><div class="mw-sub">${city.cond}</div>`;
        } else if (is4x1) {
          inner = `<div class="mw-row"><div class="mw-title" style="font-size:18px">${esc(city.name)} &nbsp;${tempStr} ${city.sym}</div><button type="button" class="mw-btn" data-action="weather-next">↻</button></div><div class="mw-sub">${details}</div>`;
        } else {
          inner = `<div class="mw-row"><span class="mw-label">${esc(city.name)}</span><button type="button" class="mw-btn" data-action="weather-next">↻</button></div>
            <div class="mw-big" style="font-size:${is1x2 ? 22 : 28}px">${tempStr} ${city.sym}</div>
            <div class="mw-sub" style="white-space:normal">${details}</div>`;
        }
        break;
      }
      case "month_dot_matrix": {
        const mFull = buildMonthMatrix("full");
        if (is1x1) {
          inner = `<div class="mw-label">${monthTitle.slice(0, 3)}</div><pre class="mw-matrix">${buildMonthMatrix("micro")}</pre><div class="mw-sub" style="color:var(--w-acc)">ост. ${mFull.left} дн.</div>`;
        } else if (is4x1) {
          inner = `<div class="mw-row"><span class="mw-label">${esc(monthTitle)}</span><span class="mw-pill">ост. ${mFull.left} дн.</span></div><pre class="mw-matrix" style="font-size:13px">${buildMonthMatrix("compact")}</pre>`;
        } else if (is1x2) {
          inner = `<div class="mw-row"><span class="mw-label">${monthTitle.slice(0, 3)}</span><span class="mw-label" style="color:var(--w-acc)">${mFull.left}д</span></div><pre class="mw-matrix" style="font-size:10px">${buildMonthMatrix("narrow").grid}</pre>`;
        } else {
          inner = `<div class="mw-row"><span class="mw-label">${esc(monthTitle)}</span><span class="mw-pill">ост. ${mFull.left} дн.</span></div><pre class="mw-matrix">${mFull.grid}</pre>`;
        }
        break;
      }
      case "quick_launch": {
        const cls = is1x2 ? "is-1x2" : is2x2 ? "is-2x2" : "";
        const items = is1x1 ? state.quickLaunch.slice(0, 1) : state.quickLaunch;
        inner = `${!is4x1 && !is1x1 ? `<span class="mw-label">Быстрый запуск</span>` : ""}
          <div class="mw-dock ${cls}" style="${is1x1 ? "grid-template-columns:1fr" : ""}">
            ${items.map((n) => `<button type="button" class="mw-dock-btn" data-action="launch" data-app="${esc(n)}">${esc(n)}</button>`).join("")}
          </div>`;
        break;
      }
      case "focus_task": {
        const done = state.focusTask.done;
        const clamp = is1x1 ? "display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden;line-height:1.22" : "line-height:1.28";
        inner = `${!is1x1 && !is4x1 ? `<span class="mw-label">Главная задача</span>` : ""}
          <button type="button" class="mw-list-item" data-action="toggle-focus" style="font-size:${is1x1 ? 11 : 14.5}px;font-weight:700;align-items:flex-start;min-width:0">
            <span style="color:var(--w-acc);flex-shrink:0">${done ? "●" : "○"}</span>
            <span style="${clamp};${done ? "color:var(--w-sec);text-decoration:line-through" : ""}">${esc(state.focusTask.title)}</span>
          </button>`;
        break;
      }
      case "ascii_shape": {
        const sh = SHAPES[state.ascii.shapeIdx];
        const badge = sh.id === "dice"
          ? (state.ascii.dicePhase === "rolling" ? "Крутится..." : state.ascii.dicePhase === "hold" ? `Выпало: ${state.ascii.diceValue}` : "Бросить")
          : "Сменить";
        if (is4x1) {
          inner = `<div class="mw-row" style="align-items:center;height:100%;gap:10px">
            <div style="display:flex;flex-direction:column;gap:6px;min-width:0">
              <span class="mw-label">${sh.label}</span>
              <button type="button" class="mw-btn" data-action="ascii-tap" style="align-self:flex-start">${badge}</button>
            </div>
            <pre class="mw-ascii" data-ascii-canvas>${esc(renderAscii(sh.id, state.ascii.angle, state.ascii.diceValue))}</pre>
          </div>`;
        } else {
          inner = `<div class="mw-row">${!is1x1 ? `<span class="mw-label">${sh.label}</span>` : ""}<button type="button" class="mw-btn" data-action="ascii-tap">${badge}</button></div>
            <pre class="mw-ascii" data-ascii-canvas style="font-size:${is1x1 || is1x2 ? 5.2 : 8.8}px">${esc(renderAscii(sh.id, state.ascii.angle, state.ascii.diceValue))}</pre>`;
        }
        break;
      }
      case "clock": {
        const ds = now.toLocaleDateString("ru-RU", { weekday: "long", day: "numeric", month: "short" });
        const clkStr = state.use12h
          ? new Intl.DateTimeFormat("en-US", { hour: "2-digit", minute: "2-digit", hour12: true }).format(now)
          : timeStr;
        if (is4x1) {
          inner = `<div class="mw-row" style="align-items:baseline"><span class="mw-big">${clkStr}</span><span class="mw-sub">${esc(ds)}</span></div>`;
        } else {
          inner = `<div class="mw-big" style="font-size:${is1x1 || is1x2 ? 22 : state.use12h ? 30 : 38}px">${clkStr}</div><div class="mw-sub">${esc(ds)}</div>`;
        }
        break;
      }
      case "week_strip": {
        const todayIdx = (now.getDay() + 6) % 7;
        if (is1x1) {
          inner = `<span class="mw-label">${esc(monthTitle.slice(0, 3))}</span><div class="mw-title">${WEEK_FULL[todayIdx]} ${now.getDate()}</div>`;
        } else if (is1x2) {
          inner = `<span class="mw-label">${esc(monthTitle.slice(0, 3))}</span>` +
            WEEK_FULL.map((d, i) => `<div class="mw-sub" style="color:${i === todayIdx ? "var(--w-acc)" : "var(--w-fg)"};font-weight:${i === todayIdx ? 700 : 400}">${i === todayIdx ? `▸ ${d} ${now.getDate()}` : d}</div>`).join("");
        } else {
          const strip = WEEK_FULL.map((d, i) => (i === todayIdx ? `[${d} ${now.getDate()}]` : d)).join(" ");
          inner = `<span class="mw-label">${esc(monthTitle)}</span><div style="font-family:var(--font-mono);font-size:12.5px;font-weight:700;color:var(--w-fg)">${strip}</div>`;
        }
        break;
      }
      case "year_progress":
        inner = `<div class="mw-row"><span class="mw-label">${now.getFullYear()}</span>${!is1x1 ? `<span class="mw-pill">Мес: ${monthPct}%</span>` : ""}</div>
          <div class="mw-big" style="font-size:${is1x1 ? 20 : 26}px">${is1x1 ? yearPct + "%" : "Год: " + yearPct + "%"}</div>
          <div class="mw-progress"><span style="width:${yearPct}%"></span></div>`;
        break;
      case "day_progress":
        inner = `<div class="mw-row"><span class="mw-label">${esc(dateShort)}</span>${!is1x1 ? `<span class="mw-pill">${state.battery}%</span>` : ""}</div>
          <div class="mw-big" style="font-size:${is1x1 ? 20 : 26}px">${is1x1 ? dayPct + "%" : "День: " + dayPct + "%"}</div>
          <div class="mw-progress"><span style="width:${dayPct}%"></span></div>`;
        break;
      case "device_stats":
        inner = `${!is1x1 && !is4x1 ? `<span class="mw-label">Устройство</span>` : ""}
          <div class="mw-title" style="font-size:${is1x1 ? 19 : 21}px">${is1x1 ? state.battery + "%" : "Заряд: " + state.battery + "%"}</div>
          <div class="mw-progress"><span style="width:${state.battery}%"></span></div>
          ${!is1x1 ? `<div class="mw-sub" style="color:var(--w-acc)">ОЗУ: 4.8 ГБ · Диск: 92 ГБ</div>` : ""}`;
        break;
      case "todo_checklist": {
        const max = is1x1 || is4x1 ? 2 : is1x2 ? 4 : 3;
        inner = `${!is1x1 && !is4x1 ? `<span class="mw-label">Чеклист дня</span>` : ""}
          <div style="display:flex;flex-direction:column;gap:2px">${state.todos.slice(0, max).map((t, idx) =>
            `<button type="button" class="mw-list-item ${t.done ? "is-done" : ""}" data-action="todo-toggle" data-idx="${idx}"><span>${t.done ? "☑" : "☐"}</span><span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${esc(t.text)}</span></button>`
          ).join("")}</div>`;
        break;
      }
      case "quick_counter":
        inner = `${!is1x1 ? `<span class="mw-label">${esc(state.counterLabel)}</span>` : ""}
          <div class="mw-big" style="font-size:${is1x1 ? 24 : 30}px">${state.counterVal}</div>
          <div class="mw-row" style="justify-content:flex-start;gap:6px">
            <button type="button" class="mw-btn" data-action="counter-dec">−</button>
            <button type="button" class="mw-btn" data-action="counter-inc">+</button>
            ${!is1x1 && !is1x2 ? `<button type="button" class="mw-btn-ghost" data-action="counter-reset">Сброс</button>` : ""}
          </div>`;
        break;
      case "quote_calm": {
        const [q, tag] = QUOTES[state.quoteIdx];
        inner = `<div class="mw-row"><span class="mw-pill">${tag}</span><button type="button" class="mw-btn-ghost" data-action="quote-next">→</button></div>
          <div class="mw-title mw-title-wrap" style="font-size:${is1x1 ? 11 : 13.5}px;font-weight:600">${esc(q)}</div>`;
        break;
      }
      case "habit_tracker": {
        const h = state.habits[state.habitIdx];
        inner = `<div class="mw-row"><span class="mw-label">${is1x1 ? "Прив." : "Привычка"}</span>${!is1x1 ? `<button type="button" class="mw-btn-ghost" data-action="habit-next">→</button>` : ""}</div>
          <div class="mw-title mw-title-wrap" style="font-size:${is1x1 ? 12 : 15}px">${esc(h.name)}</div>
          <div class="mw-row"><span class="mw-sub" style="color:${h.doneToday ? "var(--w-acc)" : "var(--w-sec)"}">${h.doneToday ? "✓ " : ""}Серия: ${h.streak}</span><button type="button" class="mw-btn" data-action="habit-toggle">${h.doneToday ? "✓" : "+1"}</button></div>`;
        break;
      }
      case "countdown": {
        const tgt = new Date(state.countdown.target + "T00:00:00");
        const delta = Math.round((tgt - new Date(now.getFullYear(), now.getMonth(), now.getDate())) / 86400000);
        const lbl = delta === 0 ? "Сегодня!" : delta === 1 ? "Завтра!" : delta > 1 ? `${delta} дн.` : `Прошло ${-delta} дн.`;
        inner = `<span class="mw-label">${esc(state.countdown.title)}</span>
          <div class="mw-big" style="font-size:${is1x1 ? 20 : 28}px">${lbl}</div>
          ${!is1x1 && !is4x1 ? `<span class="mw-sub" style="color:var(--w-acc)">${esc(state.countdown.target)}</span>` : ""}`;
        break;
      }
      case "focus_timer": {
        const mins = Math.floor(state.timer.remainingSec / 60);
        const secs = state.timer.remainingSec % 60;
        const pct = Math.min(100, Math.round(((state.timer.durationSec - state.timer.remainingSec) / Math.max(1, state.timer.durationSec)) * 100));
        const durMins = Math.round(state.timer.durationSec / 60);
        inner = `${!is1x1 && !is4x1 ? `<div class="mw-row"><span class="mw-label">Фокус-таймер</span><span class="mw-label">Сессий: ${state.timer.sessions}</span></div>` : ""}
          <div class="mw-big" data-timer-val style="font-size:${is1x1 || is1x2 ? 22 : 30}px">${pad(mins)}:${pad(secs)}</div>
          <div class="mw-progress"><span data-timer-bar style="width:${pct}%"></span></div>
          <div class="mw-row" style="justify-content:flex-start;gap:6px">
            <button type="button" class="mw-btn" data-action="timer-toggle">${is1x1 ? (state.timer.running ? "⏸" : "▶") : (state.timer.running ? "Пауза" : "Старт")}</button>
            ${!is1x1 ? `<button type="button" class="mw-btn-ghost" data-action="timer-reset">${is1x2 ? "↺" : "Сброс"}</button>` : ""}
            ${!is1x1 && !is1x2 ? `<button type="button" class="mw-btn-ghost" data-action="timer-dur" style="margin-left:auto;color:var(--w-acc)">${durMins}м</button>` : ""}
          </div>`;
        break;
      }
      case "quick_note": {
        const n = state.notes[state.noteIdx];
        inner = `<div class="mw-row"><div class="mw-title" style="font-size:13px">${esc(n.title)}</div><button type="button" class="mw-btn" data-action="note-next">→</button></div>
          <div class="mw-sub" style="white-space:normal">${esc(n.body)}</div>`;
        break;
      }
      case "custom_python": {
        const out = evalPython(state.pythonCode);
        inner = `<div class="mw-row"><div class="mw-title" style="font-size:14px">${esc(out.title)}</div><span class="mw-pill">${esc(out.badge)}</span></div>
          <div class="mw-sub" style="white-space:normal">${esc(out.body)}</div>
          ${out.footer && !is1x1 && !is4x1 ? `<div class="mw-label" style="color:var(--w-acc)">${esc(out.footer)}</div>` : ""}`;
        break;
      }
      case "water_tracker": {
        const w = state.water;
        const pct = Math.min(100, Math.round((w.currentMl / Math.max(1, w.goalMl)) * 100));
        inner = `<div class="mw-row">${!is1x1 ? `<span class="mw-label">Вода сегодня</span>` : ""}<span class="mw-pill">${pct}%</span></div>
          <div class="mw-big" style="font-size:${is1x1 ? 19 : 22}px">${is1x1 || is1x2 ? w.currentMl + " мл" : w.currentMl + " / " + w.goalMl + " мл"}</div>
          <div class="mw-progress"><span style="width:${pct}%"></span></div>
          ${!is1x1 ? `<div class="mw-row" style="justify-content:flex-start;gap:5px"><button type="button" class="mw-btn" data-action="water-minus">−</button><button type="button" class="mw-btn" data-action="water-step">+${w.stepMl}</button>${!is1x2 ? `<button type="button" class="mw-btn-ghost" data-action="water-big">+500</button>` : ""}</div>` : ""}`;
        break;
      }
      case "world_clock": {
        const fmt = (tz) => {
          try {
            return new Intl.DateTimeFormat("ru-RU", { hour: "2-digit", minute: "2-digit", hour12: state.use12h, timeZone: tz }).format(now);
          } catch (_) { return timeStr; }
        };
        const rows = state.worldClock.map((c) => `${c.label} · ${fmt(c.tz)}`);
        if (is4x1) {
          inner = `<div class="mw-row"><span class="mw-label">Мировое время</span><button type="button" class="mw-btn" data-action="wc-cycle">↻</button></div>
            <div class="mw-sub" style="color:var(--w-fg);font-weight:600">${rows.map(esc).join("  |  ")}</div>`;
        } else {
          inner = `${!is1x1 ? `<div class="mw-row"><span class="mw-label">Мировое время</span><button type="button" class="mw-btn" data-action="wc-cycle">↻</button></div>` : `<span class="mw-label">${esc(state.worldClock[0].label)}</span>`}
            ${rows.slice(0, is1x1 ? 1 : 3).map((r, i) => `<div class="${i === 0 ? "mw-title" : "mw-sub"}" style="font-size:${i === 0 ? (is1x1 ? 13 : 14) : 11.5}px">${esc(i === 0 && is1x1 ? fmt(state.worldClock[0].tz) : r)}</div>`).join("")}`;
        }
        break;
      }
      case "breathe_box": {
        const phases = ["Вдох · 4с", "Пауза · 4с", "Выдох · 4с", "Пауза · 4с"];
        const dots = [0, 1, 2, 3].map((i) => (i < state.breathe.phaseIdx ? "●" : i === state.breathe.phaseIdx ? "◉" : "○")).join(" ");
        inner = `<div class="mw-row">${!is1x1 ? `<span class="mw-label">Дыхание 4-4-4</span>` : ""}<span class="mw-pill">Ц: ${state.breathe.cycles}</span></div>
          <div class="mw-title" style="font-size:${is1x1 ? 13 : 17}px">${phases[state.breathe.phaseIdx]}</div>
          <div class="mw-sub" style="color:var(--w-acc);font-weight:700">${dots}</div>
          ${!is1x1 ? `<div class="mw-row" style="justify-content:flex-start;gap:6px"><button type="button" class="mw-btn" data-action="breathe-toggle">${state.breathe.active ? "Пауза" : "Старт"}</button><button type="button" class="mw-btn-ghost" data-action="breathe-next">Шаг →</button></div>` : ""}`;
        break;
      }
      case "mood_checkin": {
        const map = { great: ["☀", "Отлично"], ok: ["◔", "Норм"], tired: ["☁", "Устал"], flow: ["⚡", "В потоке"] };
        const cur = map[state.mood.today] || map.great;
        const btns = Object.entries(map).map(([k, [sym]]) =>
          `<button type="button" class="mw-btn" data-action="mood-set" data-mood="${k}" style="${state.mood.today === k ? "outline:1.5px solid var(--w-acc)" : ""}">${sym}</button>`
        ).join("");
        inner = `<div class="mw-row">${!is1x1 ? `<span class="mw-label">Настроение</span>` : ""}<span class="mw-pill">${cur[0]} ${is1x1 ? "" : cur[1]}</span></div>
          <div class="mw-row" style="justify-content:flex-start;gap:5px">${is1x1 ? btns.split("</button>").slice(0, 2).join("</button>") + "</button>" : btns}</div>
          ${!is1x1 && !is4x1 ? `<div class="mw-sub" style="text-align:center">${state.mood.history.map((m) => (map[m] || ["·"])[0]).join("  ")}</div>` : ""}`;
        break;
      }
      case "goal_savings": {
        const g = state.goal;
        const pct = Math.min(100, Math.round((g.current / Math.max(1, g.target)) * 100));
        const fmtN = (n) => n.toLocaleString("ru-RU");
        inner = `<div class="mw-row">${!is1x1 ? `<span class="mw-label">${esc(g.title)}</span>` : ""}<span class="mw-pill">${pct}%</span></div>
          <div class="mw-title" style="font-size:${is1x1 ? 13 : 16}px">${is1x1 || is1x2 ? fmtN(g.current) + " " + esc(g.currency) : fmtN(g.current) + " / " + fmtN(g.target) + " " + esc(g.currency)}</div>
          <div class="mw-progress"><span style="width:${pct}%"></span></div>
          ${!is1x1 ? `<div class="mw-row" style="justify-content:flex-start;gap:5px"><button type="button" class="mw-btn-ghost" data-action="goal-minus">−${fmtN(g.step)}</button><button type="button" class="mw-btn" data-action="goal-plus">+${fmtN(g.step)}</button></div>` : ""}`;
        break;
      }
      case "owner_card": {
        const op = state.ownerProfile;
        inner = `${!is1x1 ? `<div class="mw-row"><span class="mw-label">Визитка</span><span class="mw-pill">${esc(op.handle)}</span></div>` : ""}
          <div class="mw-title" style="font-size:${is1x1 ? 14 : 18}px">${esc(op.name)}</div>
          <div class="mw-sub" style="white-space:normal">${esc(op.bio)}</div>
          ${!is1x1 ? `<div class="mw-label" style="color:var(--w-acc)">${esc(op.contact)}</div>` : ""}`;
        break;
      }
    }

    let customStyle = state.cornerRadius && state.cornerRadius !== 22 ? `border-radius:${state.cornerRadius}px;` : "";
    if (o.preset) {
      if (o.preset.bg) customStyle += `--w-bg:${o.preset.bg};`;
      if (o.preset.primary) customStyle += `--w-fg:${o.preset.primary};`;
      if (o.preset.secondary) customStyle += `--w-sec:${o.preset.secondary};`;
      if (o.preset.accent) customStyle += `--w-acc:${o.preset.accent};--w-pill:${o.preset.accent}28;--w-track:${o.preset.accent}33;`;
    }
    const overlayText = o.preset && o.preset.text && !is1x1 && !is4x1 && !is1x2
      ? `<div class="mw-label" style="color:var(--w-acc)">${esc(o.preset.text)}</div>` : "";

    return `<div class="mw-widget theme-${theme} mw-size-${size}" data-widget-kind="${kind}" ${customStyle ? `style="${customStyle}"` : ""}>${inner}${overlayText}</div>`;
  }

  window.MyWidgetsEngine = {
    state,
    CATALOG: WIDGET_CATALOG,
    SHAPES,
    CITIES,
    renderWidgetHTML,
    renderAscii,
    evalPython,
    getLessonSummary,
    esc
  };
})();
