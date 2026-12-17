const PAGE_LABELS = {
  dashboard: "Overview",
  subjects: "Subjects",
  tasks: "Tasks",
  scheduler: "Scheduler",
  timer: "Focus timer",
  progress: "Progress"
};
const DEFAULT_COLOR = "#7657ED";
const TIMER_STORAGE_KEY = "orbit-focus-timer-v1";
const state = { page: "dashboard", data: null, schedule: null, timer: readTimer(), taskSearch: "", taskStatus: "ALL", taskPriority: "ALL" };
let timerTick = null;
let finishingTimer = false;
let toastTimeout;

const pageContent = document.getElementById("page-content");
const entityDialog = document.getElementById("entity-dialog");
const entityForm = document.getElementById("entity-form");
const profileDialog = document.getElementById("profile-dialog");

function esc(value) {
  return String(value ?? "").replace(/[&<>"']/g, character => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
  })[character]);
}

function readTimer() {
  try {
    const saved = JSON.parse(localStorage.getItem(TIMER_STORAGE_KEY));
    if (saved && ["running", "paused"].includes(saved.status) && Number.isFinite(saved.elapsedMs)
      && Number.isFinite(saved.plannedMinutes) && typeof saved.subjectId === "string") {
      return saved;
    }
  } catch (error) {
    console.warn("Saved focus timer could not be restored.", error);
  }
  return null;
}

function persistTimer() {
  if (state.timer) localStorage.setItem(TIMER_STORAGE_KEY, JSON.stringify(state.timer));
  else localStorage.removeItem(TIMER_STORAGE_KEY);
}

async function api(path, options = {}) {
  let response;
  try {
    response = await fetch(path, {
      ...options,
      headers: { ...(options.body ? { "Content-Type": "application/json" } : {}), ...options.headers }
    });
  } catch (error) {
    throw new Error("Could not reach the planner server. Confirm it is running and try again.");
  }
  let payload;
  try {
    payload = await response.json();
  } catch (error) {
    throw new Error(`The server returned an unreadable response (HTTP ${response.status}).`);
  }
  if (!response.ok) throw new Error(payload.error || `Request failed (HTTP ${response.status}).`);
  return payload;
}

function jsonBody(value) {
  return JSON.stringify(value);
}

async function refreshState(withSchedule = state.page === "scheduler") {
  state.data = await api("/api/state");
  if (withSchedule) state.schedule = await api("/api/schedule");
  updateProfile();
  applyTheme(state.data.student.theme);
  render();
}

function updateProfile() {
  if (!state.data) return;
  document.getElementById("profile-name").textContent = state.data.student.name;
  document.getElementById("profile-initials").textContent = state.data.student.initials;
  document.getElementById("profile-initials").setAttribute("aria-label", state.data.student.name);
  document.getElementById("open-task-count").textContent = state.data.metrics.openTasks;
  document.getElementById("topbar-avatar")?.setAttribute("aria-label", state.data.student.name);
  document.querySelectorAll(".topbar-avatar").forEach(button => button.textContent = state.data.student.initials);
}

function applyTheme(theme) {
  document.body.dataset.theme = theme === "DARK" ? "dark" : "light";
  const toggle = document.getElementById("theme-toggle");
  toggle.textContent = theme === "DARK" ? "☼" : "◐";
  toggle.title = theme === "DARK" ? "Switch to light mode" : "Switch to dark mode";
}

function navigate(page) {
  if (!PAGE_LABELS[page]) return;
  state.page = page;
  if (location.hash !== `#${page}`) history.pushState({ page }, "", `#${page}`);
  closeMobileNav();
  if (page === "scheduler") loadSchedule();
  render();
}

function loadSchedule() {
  state.scheduleError = "";
  api("/api/schedule").then(schedule => {
    state.schedule = schedule;
    state.scheduleError = "";
    render();
  }).catch(error => {
    state.scheduleError = error.message;
    render();
    showError(error);
  });
}

function render() {
  if (!state.data) return;
  document.getElementById("page-label").textContent = PAGE_LABELS[state.page];
  document.querySelectorAll(".nav-link").forEach(link => {
    const active = link.dataset.page === state.page;
    link.classList.toggle("active", active);
    if (active) link.setAttribute("aria-current", "page");
    else link.removeAttribute("aria-current");
  });
  const renderers = {
    dashboard: renderDashboard,
    subjects: renderSubjects,
    tasks: renderTasks,
    scheduler: renderScheduler,
    timer: renderTimer,
    progress: renderProgress
  };
  pageContent.innerHTML = renderers[state.page]();
  if (state.page === "timer") updateTimerDisplay();
  if (state.page === "tasks") {
    const status = document.getElementById("task-status-filter");
    const priority = document.getElementById("task-priority-filter");
    if (status) status.value = state.taskStatus;
    if (priority) priority.value = state.taskPriority;
  }
}

function pageHeading(eyebrow, title, description, action = "") {
  return `<div class="page-heading"><div><span class="eyebrow">${esc(eyebrow)}</span><h1>${title}</h1><p>${description}</p></div>${action}</div>`;
}

function actionButton(label, action, extraClass = "", icon = "") {
  return `<button class="button button-primary ${extraClass}" type="button" data-action="${action}">${icon ? `<span class="icon-plus">${icon}</span>` : ""}${label}</button>`;
}

function statCard(label, value, unit, foot, icon, tone) {
  return `<article class="card stat-card"><div class="stat-top"><span>${label}</span><span class="stat-icon ${tone}">${icon}</span></div><div class="stat-value">${value}<span class="stat-unit">${unit}</span></div><div class="stat-foot">${foot}</div></article>`;
}

function subjectFor(id) {
  return state.data.subjects.find(subject => subject.id === id);
}

function subjectName(id) {
  return subjectFor(id)?.name || "Unknown subject";
}

function dateLabel(date, options = { month: "short", day: "numeric" }) {
  if (!date) return "No deadline";
  return new Intl.DateTimeFormat(undefined, options).format(new Date(`${date}T00:00:00`));
}

function dateAfter(date, days) {
  const result = new Date(`${date}T12:00:00`);
  result.setDate(result.getDate() + days);
  return `${result.getFullYear()}-${String(result.getMonth() + 1).padStart(2, "0")}-${String(result.getDate()).padStart(2, "0")}`;
}

function shortTime(value) {
  return new Intl.DateTimeFormat(undefined, { hour: "numeric", minute: "2-digit" }).format(new Date(value));
}

function durationLabel(seconds) {
  return seconds < 60 ? `${seconds} sec` : `${Math.round(seconds / 60)} min`;
}

function timeDistanceLabel(date) {
  const today = state.data.today;
  if (date === today) return "Today";
  const next = new Date(`${date}T00:00:00`);
  const current = new Date(`${today}T00:00:00`);
  const days = Math.round((next - current) / 86400000);
  if (days === 1) return "Tomorrow";
  if (days === -1) return "1 day overdue";
  if (days < -1) return `${Math.abs(days)} days overdue`;
  return `In ${days} days`;
}

function priorityPill(priority) {
  return `<span class="priority-pill priority-${esc(priority.toLowerCase())}">${esc(priority[0] + priority.slice(1).toLowerCase())}</span>`;
}

function statusPill(status) {
  const labels = { PENDING: "Pending", IN_PROGRESS: "In progress", COMPLETED: "Completed" };
  return `<span class="status-pill status-${esc(status.toLowerCase())}">${labels[status] || esc(status)}</span>`;
}

function taskRow(task, compact = false) {
  const completed = task.status === "COMPLETED";
  const overdue = !completed && task.deadline < state.data.today;
  return `<div class="task-row">
    <button class="check-button ${completed ? "done" : ""}" type="button" data-action="toggle-task" data-id="${esc(task.id)}" aria-label="${completed ? "Reopen" : "Complete"} ${esc(task.title)}">${completed ? "✓" : ""}</button>
    <div class="task-main"><p class="task-title ${completed ? "done-text" : ""}">${esc(task.title)}</p><div class="task-meta"><span>${esc(subjectName(task.subjectId))}</span><span>·</span><span class="task-deadline ${overdue ? "overdue" : ""}">${esc(timeDistanceLabel(task.deadline))}</span></div></div>
    ${compact ? priorityPill(task.priority) : statusPill(task.status)}
  </div>`;
}

function emptyState(icon, heading, description, buttonLabel, action) {
  return `<div class="empty-state"><span class="empty-icon">${icon}</span><strong>${heading}</strong><p>${description}</p>${buttonLabel ? `<button type="button" class="button button-primary button-small" data-action="${action}">${buttonLabel}</button>` : ""}</div>`;
}

function renderDashboard() {
  const { student, metrics, subjects, tasks } = state.data;
  const hour = new Date().getHours();
  const greeting = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
  const date = new Intl.DateTimeFormat(undefined, { weekday: "long", month: "long", day: "numeric" }).format(new Date(`${state.data.today}T12:00:00`));
  const upcoming = tasks.filter(task => task.status !== "COMPLETED").sort((a, b) => a.deadline.localeCompare(b.deadline)).slice(0, 5);
  const daily = metrics.daily;
  const maxHours = Math.max(1, ...daily.map(day => day.hours));
  const maxCompleted = Math.max(1, ...daily.map(day => day.completedTasks));
  const chart = `<div class="chart-wrap"><div class="bar-chart" role="img" aria-label="Study hours and completed tasks in the last seven days">${daily.map(day => `<div class="bar-column" title="${esc(day.day)}: ${day.hours.toFixed(1)} hours, ${day.completedTasks} tasks"><span class="bar" style="height:${Math.max(3, day.hours / maxHours * 100)}%"></span><span class="bar secondary" style="height:${Math.max(3, day.completedTasks / maxCompleted * 100)}%"></span></div>`).join("")}</div><div class="bar-labels">${daily.map(day => `<span>${esc(day.day)}</span>`).join("")}</div></div>`;
  const subjectList = subjects.slice(0, 3).map(subject => {
    const progress = metrics.subjects.find(item => item.subjectId === subject.id);
    return `<div class="subject-mini" style="--subject-color:${esc(subject.colorHex)}"><span class="subject-swatch"></span><span class="subject-mini-copy"><strong>${esc(subject.name)}</strong><small>${(progress?.hoursLast7Days || 0).toFixed(1)} h this week</small></span><span class="subject-mini-value">${progress?.completionPercent.toFixed(0) || 0}%</span></div>`;
  }).join("");

  return `${pageHeading("YOUR STUDY SPACE", `${greeting}, ${esc(student.name.split(" ")[0])} 👋`, `${date} <span aria-hidden="true">·</span> Keep your learning momentum going.`, actionButton("New task", "new-task", "", "+"))}
    <div class="stats-grid">
      ${statCard("Study time today", metrics.todayHours.toFixed(1), "hrs", `Your daily goal is ${student.dailyGoalHours} hours`, "◷", "")}
      ${statCard("Last 7 days", metrics.weeklyHours.toFixed(1), "hrs", `${metrics.activeDays} active days in the last 7 days`, "⌁", "blue")}
      ${statCard("Tasks completed", metrics.completedTasks, ` / ${metrics.totalTasks}`, `${metrics.openTasks} tasks not completed yet`, "✓", "green")}
      ${statCard("Overdue tasks", metrics.overdueTasks, "", metrics.overdueTasks ? "A little attention goes a long way" : "You're right on track", "!", "amber")}
    </div>
    <div class="dashboard-grid">
      <section class="card section-card"><div class="section-header"><div><h2>Your weekly activity</h2><p class="section-subtitle">A little progress, every day</p></div><div class="chart-legend"><span class="legend-item"><i class="legend-dot"></i>Study hours</span><span class="legend-item"><i class="legend-dot blue"></i>Tasks done</span></div></div>${chart}</section>
      <section class="card section-card"><div class="section-header"><div><h2>Upcoming tasks</h2><p class="section-subtitle">Keep the important things moving</p></div><button class="subtle-link" type="button" data-go="tasks">View all →</button></div><div class="task-list">${upcoming.length ? upcoming.map(task => taskRow(task, true)).join("") : emptyState("✓", "All caught up", "Add a task when you're ready for the next step.", "Add a task", "new-task")}</div></section>
    </div>
    <section class="card section-card below-grid"><div class="section-header"><div><h2>Your subjects</h2><p class="section-subtitle">A quick look at this week's study balance</p></div><button class="subtle-link" type="button" data-go="subjects">All subjects →</button></div><div class="subject-quick-list">${subjectList || emptyState("◈", "Start with a subject", "Create a subject to organize your study tasks.", "Add subject", "new-subject")}</div></section>`;
}

function renderSubjects() {
  const { subjects, metrics } = state.data;
  const cards = subjects.map(subject => {
    const progress = metrics.subjects.find(item => item.subjectId === subject.id) || { completionPercent: 0, completedTasks: 0, totalTasks: 0, hoursLast7Days: 0 };
    return `<article class="card subject-card" style="--subject-color:${esc(subject.colorHex)}">
      <div class="subject-card-head"><div><h3>${esc(subject.name)}</h3><span class="priority-pill priority-${esc(subject.priority.toLowerCase())}">${esc(subject.priorityLabel)} priority</span></div><div class="subject-menu"><button type="button" data-action="edit-subject" data-id="${esc(subject.id)}" aria-label="Edit ${esc(subject.name)}">Edit</button><button type="button" data-action="delete-subject" data-id="${esc(subject.id)}" aria-label="Delete ${esc(subject.name)}">Delete</button></div></div>
      <p>${esc(subject.description || "A little study, a lot of progress.")}</p>
      <div class="subject-badges"><span class="status-pill">${progress.completedTasks}/${progress.totalTasks} tasks done</span><span class="status-pill">${subject.weeklyStudyHours}h / week</span></div>
      <div class="progress-track"><div class="progress-fill" style="width:${Math.min(100, progress.completionPercent)}%"></div></div>
      <div class="subject-card-foot"><span>${progress.hoursLast7Days.toFixed(1)} study hours this week</span><strong>${progress.completionPercent.toFixed(0)}%</strong></div>
    </article>`;
  }).join("");
  return `${pageHeading("ORGANIZE YOUR LEARNING", "Your subjects", "Keep each area of study focused, balanced, and moving forward.", actionButton("Add subject", "new-subject", "", "+"))}
    ${subjects.length ? `<div class="subject-grid">${cards}</div>` : `<section class="card">${emptyState("◈", "Your learning starts here", "Add a subject to create a home for your tasks and study sessions.", "Create your first subject", "new-subject")}</section>`}`;
}

function renderTasks() {
  const tasks = state.data.tasks.filter(task => {
    const search = state.taskSearch.toLowerCase();
    const matchesText = !search || `${task.title} ${task.description} ${subjectName(task.subjectId)}`.toLowerCase().includes(search);
    return matchesText
      && (state.taskStatus === "ALL" || task.status === state.taskStatus)
      && (state.taskPriority === "ALL" || task.priority === state.taskPriority);
  }).sort((a, b) => a.deadline.localeCompare(b.deadline));
  const rows = tasks.map(task => `<tr>
    <td><strong>${esc(task.title)}</strong><span class="task-subject">${esc(subjectName(task.subjectId))}</span></td>
    <td>${priorityPill(task.priority)}</td><td>${statusPill(task.status)}</td>
    <td class="${task.status !== "COMPLETED" && task.deadline < state.data.today ? "negative" : ""}">${esc(dateLabel(task.deadline))}</td>
    <td>${task.estimatedMinutes} min</td>
    <td><div class="row-actions"><button type="button" data-action="toggle-task" data-id="${esc(task.id)}" aria-label="${task.status === "COMPLETED" ? "Reopen" : "Complete"} task">${task.status === "COMPLETED" ? "Reopen" : "Complete"}</button><button type="button" data-action="focus-task" data-id="${esc(task.id)}">Focus</button><button type="button" data-action="edit-task" data-id="${esc(task.id)}">Edit</button><button type="button" data-action="delete-task" data-id="${esc(task.id)}">Delete</button></div></td>
  </tr>`).join("");
  return `${pageHeading("MAKE IT HAPPEN", "Your tasks", "Stay on top of deadlines and take the next small step.", actionButton("Add task", "new-task", "", "+"))}
    <section class="card section-card">
      <div class="toolbar"><select class="filter-select" id="task-status-filter" aria-label="Filter by status"><option value="ALL">All statuses</option><option value="PENDING">Pending</option><option value="IN_PROGRESS">In progress</option><option value="COMPLETED">Completed</option></select><select class="filter-select" id="task-priority-filter" aria-label="Filter by priority"><option value="ALL">All priorities</option><option value="HIGH">High priority</option><option value="MEDIUM">Medium priority</option><option value="LOW">Low priority</option></select><span class="section-subtitle">${tasks.length} ${tasks.length === 1 ? "task" : "tasks"}</span></div>
      ${tasks.length ? `<div class="table-wrap"><table class="task-table"><thead><tr><th>Task</th><th>Priority</th><th>Status</th><th>Deadline</th><th>Estimate</th><th></th></tr></thead><tbody>${rows}</tbody></table></div>` : emptyState("▤", "No tasks match", "Try another filter or add a new task.", "Create a task", "new-task")}
    </section>`;
}

function renderScheduler() {
  if (!state.schedule) {
    if (state.scheduleError) return `${pageHeading("A PLAN THAT FITS YOUR DAY", "Today's schedule", "A practical plan based on your goals, open tasks, and study balance.")}<section class="card">${emptyState("!", "Schedule unavailable", esc(state.scheduleError), "Try again", "refresh-schedule")}</section>`;
    return `<div class="loading-state"><span class="spinner"></span><span>Building your schedule…</span></div>`;
  }
  const { blocks, recommendations } = state.schedule;
  const scheduleBlocks = blocks.map(block => `<article class="schedule-block">
    <div class="schedule-time">${shortTime(block.start)} – ${shortTime(block.end)}<small>${block.durationMinutes} minute focus block</small></div>
    <div class="schedule-task" style="--subject-color:${esc(block.subject.colorHex)}"><span class="subject-swatch"></span><div class="schedule-task-copy"><strong>${esc(block.task.title)}</strong><small>${esc(block.subject.name)} · ${esc(block.task.priorityLabel)} priority</small><p class="schedule-reason">${esc(block.reason)}</p></div></div>
    <button class="button button-primary button-small" type="button" data-action="focus-block" data-subject="${esc(block.subject.id)}" data-minutes="${block.durationMinutes}">Start focus</button>
  </article>`).join("");
  const ranked = recommendations.slice(0, 6).map(item => `<div class="recommendation"><div class="recommendation-top"><strong>${esc(item.task.title)}</strong><span class="recommendation-score">${item.score.toFixed(0)} pts</span></div><small>${esc(item.subject.name)} · ${item.suggestedMinutes} min suggested</small><small>${esc(item.explanations[0] || "Recommended next")}</small><button class="subtle-link" type="button" data-action="focus-block" data-subject="${esc(item.subject.id)}" data-minutes="${item.suggestedMinutes}">Start this task →</button></div>`).join("");
  const header = pageHeading("A PLAN THAT FITS YOUR DAY", "Today's schedule", "A practical plan based on your goals, open tasks, and study balance.", `<button class="button button-quiet" type="button" data-action="refresh-schedule">↻ Refresh plan</button>`);
  return `${header}<div class="schedule-columns">
    <section class="card section-card"><div class="section-header"><div><h2>Focus blocks</h2><p class="section-subtitle">Planned from now until your daily goal is reached</p></div></div><div class="schedule-list">${scheduleBlocks.length ? scheduleBlocks : emptyState("▦", "No blocks to schedule", "You may have reached today's study goal, or all your tasks are complete.", "Start a focus session", "go-timer")}</div></section>
    <section class="card section-card"><div class="section-header"><div><h2>Recommended next</h2><p class="section-subtitle">Ranked by urgency, priority, and subject balance</p></div></div>${ranked || emptyState("✦", "You're all caught up", "Add an open task and it will appear here.")}</section>
  </div>`;
}

function timerElapsedMs() {
  if (!state.timer) return 0;
  return state.timer.elapsedMs + (state.timer.status === "running" ? Date.now() - state.timer.startedAtMs : 0);
}

function formatClock(totalSeconds) {
  const safe = Math.max(0, Math.floor(totalSeconds));
  return `${String(Math.floor(safe / 60)).padStart(2, "0")}:${String(safe % 60).padStart(2, "0")}`;
}

function timerProgress() {
  if (!state.timer) return 0;
  return Math.min(100, timerElapsedMs() / (state.timer.plannedMinutes * 60000) * 100);
}

function renderTimer() {
  const timer = state.timer;
  const running = timer?.status === "running";
  const subject = timer && subjectFor(timer.subjectId);
  const remaining = timer ? Math.max(0, timer.plannedMinutes * 60 - Math.floor(timerElapsedMs() / 1000)) : 0;
  const options = state.data.subjects.map(item => `<option value="${esc(item.id)}" ${timer?.subjectId === item.id ? "selected" : ""}>${esc(item.name)}</option>`).join("");
  const controls = running
    ? `<button class="button button-quiet" type="button" data-action="pause-timer">Ⅱ Pause</button><button class="button button-primary" type="button" data-action="finish-timer">Finish session</button>`
    : timer
      ? `<button class="button button-primary" type="button" data-action="resume-timer">▶ Resume</button><button class="button button-quiet" type="button" data-action="finish-timer">Finish session</button><button class="button button-quiet" type="button" data-action="discard-timer">Discard</button>`
      : `<button class="button button-primary" type="button" data-action="start-timer">▶ Start focus</button>`;
  const details = timer
    ? `<div class="timer-fact"><span>Studying</span><strong>${esc(subject?.name || "Subject unavailable")}</strong></div><div class="timer-fact"><span>Session length</span><strong>${timer.plannedMinutes} minutes</strong></div><div class="timer-fact"><span>Time focused</span><strong id="timer-elapsed">${formatClock(Math.floor(timerElapsedMs() / 1000))}</strong></div>`
    : `<label class="field"><span>Choose a subject</span><select id="timer-subject">${options}</select></label><label class="field"><span>Focus duration</span><div class="input-suffix"><input id="timer-duration" type="number" min="15" max="720" step="5" value="25"><span>minutes</span></div></label><div class="timer-fact"><span>Today's study time</span><strong>${state.data.metrics.todayHours.toFixed(1)} hours</strong></div><div class="timer-fact"><span>Daily goal</span><strong>${state.data.student.dailyGoalHours} hours</strong></div>`;
  return `${pageHeading("MAKE SPACE TO FOCUS", "Focus timer", "A quiet space to work on one thing at a time.")}
    <div class="timer-layout">
      <section class="card timer-card"><div><div class="timer-ring" id="timer-ring"><div class="timer-ring-inner"><div class="timer-clock" id="timer-clock">${formatClock(remaining)}</div><div class="timer-label" id="timer-label">${running ? "FOCUS IN PROGRESS" : timer ? "SESSION PAUSED" : "READY WHEN YOU ARE"}</div></div></div><div class="timer-controls">${controls}</div></div></section>
      <section class="card timer-details"><div><span class="eyebrow">YOUR FOCUS SESSION</span><h2>Make this time yours.</h2></div><p>When you finish, your actual study time is saved to your planner and included in your progress.</p>${details}</section>
    </div>
    <section class="card section-card below-grid"><div class="section-header"><div><h2>Recent sessions</h2><p class="section-subtitle">Your latest recorded focus time</p></div><button class="subtle-link" type="button" data-go="progress">View progress →</button></div>${renderSessionHistory()}</section>`;
}

function renderSessionHistory() {
  const sessions = [...state.data.sessions].sort((a, b) => b.startTime.localeCompare(a.startTime)).slice(0, 5);
  if (!sessions.length) return `<p class="section-subtitle">Completed focus sessions will show up here.</p>`;
  return `<div class="task-list">${sessions.map(session => `<div class="task-row"><span class="stat-icon blue">◷</span><div class="task-main"><p class="task-title">${esc(subjectName(session.subjectId))}</p><div class="task-meta"><span>${esc(dateLabel(session.startTime.slice(0, 10), { month: "short", day: "numeric" }))}</span><span>·</span><span>${shortTime(session.startTime)}</span></div></div><span class="priority-pill">${Math.round(session.durationSeconds / 60)} min</span></div>`).join("")}</div>`;
}

function renderProgress() {
  const { metrics } = state.data;
  const daily = metrics.daily;
  const maxHours = Math.max(1, ...daily.map(day => day.hours));
  const chart = `<div class="chart-wrap"><div class="bar-chart" role="img" aria-label="Hours studied on each of the last seven days">${daily.map(day => `<div class="bar-column" title="${esc(day.day)}: ${day.hours.toFixed(1)} hours"><span class="bar" style="height:${Math.max(3, day.hours / maxHours * 100)}%"></span></div>`).join("")}</div><div class="bar-labels">${daily.map(day => `<span>${esc(day.day)}</span>`).join("")}</div></div>`;
  const score = Math.max(0, Math.min(100, metrics.productivityScore));
  const subjectProgress = metrics.subjects.map(item => `<div class="progress-subject-row"><div class="progress-subject-name" style="--subject-color:${esc(item.colorHex)}"><span class="subject-swatch"></span>${esc(item.name)}</div><div><div class="progress-track"><div class="progress-fill" style="width:${Math.min(100, item.completionPercent)}%;--subject-color:${esc(item.colorHex)}"></div></div><small class="section-subtitle">${item.completedTasks}/${item.totalTasks} tasks · ${item.hoursLast7Days.toFixed(1)} study hours this week</small></div><span class="progress-subject-value">${item.completionPercent.toFixed(0)}%</span></div>`).join("");
  const breakdown = [
    ["Task completion", metrics.completionPoints, 40],
    ["Daily goal progress", metrics.goalPoints, 30],
    ["Study consistency", metrics.consistencyPoints, 20],
    ["On-time deadlines", metrics.deadlinePoints, 10]
  ].map(([label, points, weight]) => {
    const percent = points / weight * 100;
    return `<div class="breakdown-row"><span>${label} <small>· ${weight}% weight</small></span><strong>${Math.round(points)} / ${weight}</strong><div class="progress-track"><div class="progress-fill" style="width:${Math.min(100, percent)}%"></div></div></div>`;
  }).join("");
  return `${pageHeading("NOTICE YOUR PROGRESS", "Progress & insights", "A clear view of your study rhythm and the work you're putting in.")}
    <div class="progress-summary">
      <section class="card score-card"><div class="score-ring" style="--score-progress:${score}%"><div class="score-ring-inner"><strong>${score}</strong><small>OUT OF 100</small></div></div><div class="score-copy"><span class="eyebrow">PRODUCTIVITY SCORE</span><h2>${esc(metrics.productivityGrade)}</h2><p>Your score brings together task completion, study consistency, and staying on top of deadlines.</p></div></section>
      <section class="card progress-breakdown">${breakdown}</section>
    </div>
    <div class="dashboard-grid"><section class="card section-card"><div class="section-header"><div><h2>Study time</h2><p class="section-subtitle">${metrics.weeklyHours.toFixed(1)} total hours over the last seven days</p></div></div>${chart}</section><section class="card section-card"><div class="section-header"><div><h2>Weekly snapshot</h2><p class="section-subtitle">Your latest study indicators</p></div></div><div class="task-list"><div class="task-row"><span class="stat-icon">◷</span><span class="task-title">Study time this week</span><strong>${metrics.thisWeekHours.toFixed(1)} h</strong></div><div class="task-row"><span class="stat-icon blue">⌁</span><span class="task-title">Active days</span><strong>${metrics.activeDays} / 7</strong></div><div class="task-row"><span class="stat-icon green">✓</span><span class="task-title">Tasks completed this week</span><strong>${metrics.weeklyCompletedTasks}</strong></div><div class="task-row"><span class="stat-icon amber">!</span><span class="task-title">Open overdue tasks</span><strong>${metrics.overdueTasks}</strong></div></div></section></div>
    <section class="card section-card below-grid"><div class="section-header"><div><h2>Subject progress</h2><p class="section-subtitle">Tasks completed and study hours by subject</p></div><button class="subtle-link" type="button" data-go="subjects">Manage subjects →</button></div>${subjectProgress || `<p class="section-subtitle">Add subjects to see your progress by topic.</p>`}</section>`;
}

function openEntityDialog(kind, item = null) {
  if (kind === "task" && !state.data.subjects.length) {
    showToast("Create a subject before adding a task.", "error");
    navigate("subjects");
    return;
  }
  const isSubject = kind === "subject";
  document.getElementById("entity-eyebrow").textContent = isSubject ? "YOUR STUDY AREAS" : "YOUR NEXT STEP";
  document.getElementById("entity-title").textContent = `${item ? "Edit" : "Add"} ${kind}`;
  document.getElementById("entity-submit").textContent = item ? "Save changes" : `Add ${kind}`;
  document.getElementById("entity-error").textContent = "";
  if (isSubject) {
    document.getElementById("entity-fields").innerHTML = `
      <label class="field"><span>Subject name</span><input name="name" required minlength="2" maxlength="60" placeholder="e.g. Data Structures"></label>
      <label class="field"><span>Description <small>(optional)</small></span><textarea name="description" maxlength="300" placeholder="What are you studying in this subject?"></textarea></label>
      <div class="field-row"><label class="field"><span>Priority</span><select name="priority"><option value="HIGH">High</option><option value="MEDIUM">Medium</option><option value="LOW">Low</option></select></label><label class="field"><span>Weekly study target</span><div class="input-suffix"><input name="weeklyStudyHours" type="number" min="0.5" max="60" step="0.5" value="2" required><span>hours</span></div></label></div>
      <label class="field"><span>Accent color</span><input class="color-field" name="colorHex" type="color" value="${esc(item?.colorHex || DEFAULT_COLOR)}"></label>`;
  } else {
    const deadline = item?.deadline || dateAfter(state.data.today, 3);
    const subjects = state.data.subjects.map(subject => `<option value="${esc(subject.id)}" ${item?.subjectId === subject.id ? "selected" : ""}>${esc(subject.name)}</option>`).join("");
    document.getElementById("entity-fields").innerHTML = `
      <label class="field"><span>Task title</span><input name="title" required minlength="3" maxlength="80" placeholder="e.g. Review chapter three"></label>
      <label class="field"><span>Subject</span><select name="subjectId" required>${subjects}</select></label>
      <div class="field-row"><label class="field"><span>Deadline</span><input name="deadline" type="date" value="${esc(deadline)}" required></label><label class="field"><span>Estimated time</span><div class="input-suffix"><input name="estimatedMinutes" type="number" min="15" max="480" step="5" value="${item?.estimatedMinutes || 60}" required><span>min</span></div></label></div>
      <div class="field-row"><label class="field"><span>Priority</span><select name="priority"><option value="HIGH">High</option><option value="MEDIUM">Medium</option><option value="LOW">Low</option></select></label><label class="field"><span>Status</span><select name="status"><option value="PENDING">Pending</option><option value="IN_PROGRESS">In progress</option><option value="COMPLETED">Completed</option></select></label></div>
      <label class="field"><span>Description <small>(optional)</small></span><textarea name="description" maxlength="500" placeholder="Add a few details to help you get started."></textarea></label>`;
  }
  entityForm.dataset.kind = kind;
  entityForm.dataset.id = item?.id || "";
  if (item) {
    for (const [name, value] of Object.entries(item)) {
      const field = entityForm.elements.namedItem(name);
      if (field && value != null) field.value = value;
    }
  } else {
    entityForm.elements.namedItem("priority").value = "MEDIUM";
  }
  entityDialog.showModal();
  const first = entityForm.querySelector("input[name='name'], input[name='title']");
  first?.focus();
}

async function saveEntity(event) {
  event.preventDefault();
  const kind = entityForm.dataset.kind;
  const id = entityForm.dataset.id;
  const form = new FormData(entityForm);
  const isSubject = kind === "subject";
  const payload = isSubject
    ? { name: form.get("name"), description: form.get("description"), priority: form.get("priority"), weeklyStudyHours: Number(form.get("weeklyStudyHours")), colorHex: form.get("colorHex") }
    : { title: form.get("title"), subjectId: form.get("subjectId"), description: form.get("description"), priority: form.get("priority"), status: form.get("status"), deadline: form.get("deadline"), estimatedMinutes: Number(form.get("estimatedMinutes")) };
  const url = isSubject ? `/api/subjects${id ? `/${encodeURIComponent(id)}` : ""}` : `/api/tasks${id ? `/${encodeURIComponent(id)}` : ""}`;
  try {
    await api(url, { method: id ? "PUT" : "POST", body: jsonBody(payload) });
    entityDialog.close();
    await refreshState();
    showToast(`${kind[0].toUpperCase() + kind.slice(1)} ${id ? "updated" : "added"}.`, "success");
  } catch (error) {
    document.getElementById("entity-error").textContent = error.message;
  }
}

async function toggleTask(id) {
  const task = state.data.tasks.find(item => item.id === id);
  if (!task) return;
  const status = task.status === "COMPLETED" ? "PENDING" : "COMPLETED";
  try {
    await api(`/api/tasks/${encodeURIComponent(id)}/status`, { method: "PATCH", body: jsonBody({ status }) });
    await refreshState();
    showToast(status === "COMPLETED" ? "Task completed. Nice work!" : "Task reopened.", "success");
  } catch (error) { showError(error); }
}

async function deleteEntity(kind, id) {
  const item = kind === "subject" ? subjectFor(id) : state.data.tasks.find(task => task.id === id);
  if (!item) return;
  const message = kind === "subject"
    ? `Delete "${item.name}" and all tasks and study sessions attached to it? This cannot be undone.`
    : `Delete "${item.title}"? This cannot be undone.`;
  if (!window.confirm(message)) return;
  try {
    await api(`/api/${kind === "subject" ? "subjects" : "tasks"}/${encodeURIComponent(id)}`, { method: "DELETE" });
    await refreshState();
    showToast(`${kind === "subject" ? "Subject" : "Task"} deleted.`, "success");
  } catch (error) { showError(error); }
}

function setupTimer(subjectId, minutes, startNow = false) {
  if (!subjectId || !subjectFor(subjectId)) {
    showToast("Choose an available subject to start a focus session.", "error");
    return;
  }
  state.timer = { status: "paused", subjectId, plannedMinutes: Math.max(15, Math.min(720, Number(minutes) || 25)), elapsedMs: 0 };
  if (startNow) {
    state.timer.status = "running";
    state.timer.startedAtMs = Date.now();
  }
  persistTimer();
  navigate("timer");
}

function startTimer() {
  const subject = document.getElementById("timer-subject")?.value;
  const duration = Number(document.getElementById("timer-duration")?.value);
  if (!subject || !Number.isInteger(duration) || duration < 15 || duration > 720) {
    showToast("Choose a subject and a duration between 15 and 720 minutes.", "error");
    return;
  }
  state.timer = { status: "running", subjectId: subject, plannedMinutes: duration, elapsedMs: 0, startedAtMs: Date.now() };
  persistTimer();
  render();
}

function pauseTimer() {
  if (!state.timer || state.timer.status !== "running") return;
  state.timer.elapsedMs = timerElapsedMs();
  state.timer.status = "paused";
  delete state.timer.startedAtMs;
  persistTimer();
  render();
}

function resumeTimer() {
  if (!state.timer || state.timer.status !== "paused") return;
  state.timer.status = "running";
  state.timer.startedAtMs = Date.now();
  persistTimer();
  render();
}

async function finishTimer() {
  if (!state.timer || finishingTimer) return;
  finishingTimer = true;
  const timer = state.timer;
  const durationSeconds = Math.max(1, Math.min(timer.plannedMinutes * 60, Math.floor(timerElapsedMs() / 1000)));
  try {
    await api("/api/sessions", {
      method: "POST",
      body: jsonBody({ subjectId: timer.subjectId, plannedMinutes: timer.plannedMinutes, durationSeconds })
    });
    state.timer = null;
    persistTimer();
    await refreshState();
    showToast(`Focus session saved — ${durationLabel(durationSeconds)} of study time.`, "success");
  } catch (error) {
    showToast(error.message, "error");
  } finally {
    finishingTimer = false;
    if (state.page === "timer") render();
  }
}

function updateTimerDisplay() {
  if (!state.timer) return;
  const remaining = Math.max(0, state.timer.plannedMinutes * 60 - Math.floor(timerElapsedMs() / 1000));
  const clock = document.getElementById("timer-clock");
  const elapsed = document.getElementById("timer-elapsed");
  const ring = document.getElementById("timer-ring");
  const label = document.getElementById("timer-label");
  if (clock) clock.textContent = formatClock(remaining);
  if (elapsed) elapsed.textContent = formatClock(Math.floor(timerElapsedMs() / 1000));
  if (ring) ring.style.setProperty("--timer-progress", `${timerProgress()}%`);
  if (label && remaining === 0) label.textContent = "SESSION COMPLETE";
  if (remaining === 0 && state.timer.status === "running") finishTimer();
}

function startTimerTicker() {
  if (!timerTick) timerTick = window.setInterval(updateTimerDisplay, 1000);
}

function showToast(message, type = "") {
  const region = document.getElementById("toast-region");
  const toast = document.createElement("div");
  toast.className = `toast ${type}`;
  toast.textContent = message;
  region.replaceChildren(toast);
  window.clearTimeout(toastTimeout);
  toastTimeout = window.setTimeout(() => toast.remove(), 4400);
}

function showError(error) {
  showToast(error instanceof Error ? error.message : String(error), "error");
}

function closeMobileNav() {
  document.getElementById("sidebar").classList.remove("open");
  document.getElementById("mobile-scrim").classList.remove("show");
}

async function saveProfile(event) {
  event.preventDefault();
  const fields = new FormData(event.currentTarget);
  const errorBox = document.getElementById("profile-error");
  errorBox.textContent = "";
  try {
    await api("/api/profile", {
      method: "PUT",
      body: jsonBody({ name: fields.get("name"), dailyGoalHours: Number(fields.get("dailyGoalHours")) })
    });
    profileDialog.close();
    await refreshState();
    showToast("Study profile updated.", "success");
  } catch (error) { errorBox.textContent = error.message; }
}

async function toggleTheme() {
  if (!state.data) return;
  const theme = state.data.student.theme === "DARK" ? "LIGHT" : "DARK";
  try {
    const student = await api("/api/profile/theme", { method: "PATCH", body: jsonBody({ theme }) });
    state.data.student = student;
    updateProfile();
    applyTheme(theme);
  } catch (error) { showError(error); }
}

document.addEventListener("click", event => {
  const nav = event.target.closest("[data-page]");
  if (nav) {
    event.preventDefault();
    navigate(nav.dataset.page);
    return;
  }
  const goto = event.target.closest("[data-go]");
  if (goto) {
    navigate(goto.dataset.go);
    return;
  }
  const close = event.target.closest("[data-dialog-close]");
  if (close) {
    close.closest("dialog")?.close();
    return;
  }
  const button = event.target.closest("[data-action]");
  if (!button) return;
  const { action, id } = button.dataset;
  switch (action) {
    case "new-subject": openEntityDialog("subject"); break;
    case "new-task": openEntityDialog("task"); break;
    case "edit-subject": openEntityDialog("subject", subjectFor(id)); break;
    case "edit-task": openEntityDialog("task", state.data.tasks.find(task => task.id === id)); break;
    case "delete-subject": deleteEntity("subject", id); break;
    case "delete-task": deleteEntity("task", id); break;
    case "toggle-task": toggleTask(id); break;
    case "focus-task": {
      const task = state.data.tasks.find(item => item.id === id);
      if (task) setupTimer(task.subjectId, Math.max(15, task.estimatedMinutes));
      break;
    }
    case "focus-block": setupTimer(button.dataset.subject, Number(button.dataset.minutes), true); break;
    case "refresh-schedule": state.schedule = null; loadSchedule(); render(); break;
    case "go-timer": navigate("timer"); break;
    case "start-timer": startTimer(); break;
    case "pause-timer": pauseTimer(); break;
    case "resume-timer": resumeTimer(); break;
    case "finish-timer": finishTimer(); break;
    case "discard-timer":
      if (window.confirm("Discard this focus session without recording it?")) {
        state.timer = null;
        persistTimer();
        render();
      }
      break;
  }
});

document.getElementById("mobile-menu").addEventListener("click", () => {
  document.getElementById("sidebar").classList.add("open");
  document.getElementById("mobile-scrim").classList.add("show");
});
document.getElementById("mobile-scrim").addEventListener("click", closeMobileNav);
document.getElementById("theme-toggle").addEventListener("click", toggleTheme);
document.getElementById("profile-open").addEventListener("click", () => {
  document.querySelector("#profile-form [name='name']").value = state.data.student.name;
  document.querySelector("#profile-form [name='dailyGoalHours']").value = state.data.student.dailyGoalHours;
  document.getElementById("profile-error").textContent = "";
  profileDialog.showModal();
});
document.getElementById("profile-open-top").addEventListener("click", () => document.getElementById("profile-open").click());
entityForm.addEventListener("submit", saveEntity);
document.getElementById("profile-form").addEventListener("submit", saveProfile);
document.addEventListener("change", event => {
  if (event.target.id === "task-status-filter") { state.taskStatus = event.target.value; render(); }
  if (event.target.id === "task-priority-filter") { state.taskPriority = event.target.value; render(); }
});
document.getElementById("global-search").addEventListener("input", event => {
  state.taskSearch = event.target.value.trim();
  if (state.taskSearch && state.page !== "tasks") navigate("tasks");
  else if (state.page === "tasks") render();
});
document.getElementById("global-search").addEventListener("keydown", event => {
  if (event.key === "Escape") {
    event.currentTarget.value = "";
    state.taskSearch = "";
    if (state.page === "tasks") render();
  }
});
document.addEventListener("keydown", event => {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
    event.preventDefault();
    document.getElementById("global-search").focus();
  }
});
window.addEventListener("popstate", () => {
  const page = location.hash.slice(1);
  if (PAGE_LABELS[page]) {
    state.page = page;
    if (page === "scheduler") loadSchedule();
    render();
  }
});

state.page = PAGE_LABELS[location.hash.slice(1)] ? location.hash.slice(1) : "dashboard";
startTimerTicker();
refreshState(state.page === "scheduler").catch(error => {
  pageContent.innerHTML = `<div class="empty-state"><span class="empty-icon">!</span><strong>Planner server unavailable</strong><p>${esc(error.message)}</p><button class="button button-primary button-small" type="button" id="retry-load">Try again</button></div>`;
  document.getElementById("retry-load")?.addEventListener("click", () => refreshState(true).catch(showError));
});
