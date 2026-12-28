"use strict";

// Frontend może działać oddzielnie na porcie 5500 lub być serwowany przez Spring Boot.
const API_URL = location.port === "5500" ? "http://localhost:8080/api/runs" : "/api/runs";
const $ = id => document.getElementById(id);
const form = $("run-form");
const typeNames = {
    EASY: "Spokojny", LONG: "Długie wybieganie", INTERVAL: "Interwały",
    TEMPO: "Tempo", RACE: "Zawody", OTHER: "Inny"
};

let runs = [];
let summary = null;
let busy = false;
const decimal = new Intl.NumberFormat("pl-PL", { maximumFractionDigits: 2 });

function localDate(date = new Date()) {
    return date.getFullYear() + "-" + String(date.getMonth() + 1).padStart(2, "0")
        + "-" + String(date.getDate()).padStart(2, "0");
}

function readableDate(value) {
    return new Intl.DateTimeFormat("pl-PL", { day: "numeric", month: "short", year: "numeric" })
        .format(new Date(value + "T12:00:00"));
}

function durationText(seconds) {
    const h = Math.floor(seconds / 3600);
    const m = Math.floor(seconds % 3600 / 60);
    const s = String(Math.floor(seconds % 60)).padStart(2, "0");
    return h ? h + ":" + String(m).padStart(2, "0") + ":" + s : m + ":" + s;
}

function paceText(seconds) {
    return Math.floor(seconds / 60) + ":" + String(seconds % 60).padStart(2, "0");
}

function totalDuration() {
    return Number($("hours").value) * 3600 + Number($("minutes").value) * 60 + Number($("seconds").value);
}

function showPreview() {
    const km = Number($("distanceKm").value);
    const seconds = totalDuration();
    const valid = ["hours", "minutes", "seconds"].every(id => $(id).validity.valid);
    $("preview-pace").textContent = valid && seconds > 0 && seconds <= 604800 && km >= .01 && km <= 1000 && $("distanceKm").validity.valid
        ? paceText(Math.round(seconds / km)) + " /km" : "— /km";
}

function setConnection(online) {
    $("connection").className = "connection " + (online ? "online" : "offline");
    $("connection-label").textContent = online ? "API połączone" : "Brak połączenia z API";
}

function notify(message, error = false) {
    $("alert").className = "alert" + (error ? " error" : "");
    $("alert").textContent = message;
    $("alert").hidden = false;
}

function clearAlert() { $("alert").hidden = true; }

async function request(path = "", options = {}) {
    let response;
    try {
        response = await fetch(API_URL + path, {
            ...options,
            headers: options.body ? { "Content-Type": "application/json" } : {},
            signal: AbortSignal.timeout(10000)
        });
    } catch (error) {
        setConnection(false);
        throw new Error("Nie można połączyć się z API. Uruchom backend i odśwież listę.");
    }
    setConnection(true);
    if (!response.ok) {
        if (response.status === 400) throw new Error("Sprawdź datę, dystans, czas i rodzaj treningu.");
        if (response.status === 404) throw new Error("Trening nie istnieje. Odśwież listę.");
        throw new Error("API zwróciło błąd HTTP " + response.status + ".");
    }
    return response.status === 204 ? null : response.json();
}

function element(tag, className, value) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (value !== undefined) node.textContent = value; // Bez wstrzykiwania HTML z notatek.
    return node;
}

function renderStats() {
    if (!summary) return;
    $("hero-distance").textContent = decimal.format(summary.totalDistanceKm);
    $("hero-subtitle").textContent = "Zapisane aktywności: " + summary.runCount;
    $("stat-distance").textContent = decimal.format(summary.totalDistanceKm);
    $("stat-count").textContent = summary.runCount;
    $("stat-pace").textContent = summary.runCount ? paceText(summary.averagePaceSecondsPerKm) : "—";
    $("stat-time").textContent = durationText(summary.totalDurationSeconds);
    $("longest-run").textContent = decimal.format(summary.longestRunKm);
}

function renderChart() {
    if (!summary) return;
    const days = [];
    for (let offset = 6; offset >= 0; offset--) {
        const date = new Date();
        date.setDate(date.getDate() - offset);
        const iso = localDate(date);
        // Sumowanie setnych części kilometra ogranicza błędy zmiennoprzecinkowe w JS.
        const km = runs.filter(run => run.trainingDate === iso)
            .reduce((sum, run) => sum + Math.round(run.distanceKm * 100), 0) / 100;
        days.push({ date, iso, km });
    }
    const max = Math.max(1, ...days.map(day => day.km));
    $("chart-range").textContent = readableDate(days[0].iso) + " – " + readableDate(days[6].iso);
    $("week-total").textContent = decimal.format(days.reduce((sum, day) => sum + Math.round(day.km * 100), 0) / 100);
    const chart = $("week-chart");
    chart.replaceChildren();
    for (const [index, day] of days.entries()) {
        const col = element("div", "chart-col");
        col.setAttribute("role", "listitem");
        col.setAttribute("aria-label", readableDate(day.iso) + ": " + decimal.format(day.km) + " km");
        const value = element("div", "bar-value", decimal.format(day.km));
        const space = element("div", "chart-bar-space");
        const bar = element("div", "chart-bar" + (index === 6 ? " today" : "") + (!day.km ? " zero" : ""));
        bar.style.height = (day.km / max * 100) + "%";
        space.append(bar);
        const label = element("div", "bar-day");
        label.append(element("strong", "", new Intl.DateTimeFormat("pl-PL", {weekday:"short"}).format(day.date)),
            element("span", "", day.date.getDate() + "." + (day.date.getMonth() + 1)));
        col.append(value, space, label);
        chart.append(col);
    }
}

function metric(value, label) {
    const node = element("div", "run-metric");
    node.append(element("strong", "", value), element("small", "", label));
    return node;
}

function runRow(run) {
    const row = element("article", "run-row");
    const name = element("div", "run-name");
    const icon = element("span", "run-icon", "↗");
    icon.setAttribute("aria-hidden", "true");
    const details = element("div");
    details.append(element("p", "run-title", typeNames[run.type] || run.type),
                   element("div", "run-date", readableDate(run.trainingDate)));
    if (run.notes) details.append(element("div", "run-notes", run.notes));
    name.append(icon, details);
    const remove = element("button", "delete-button", "×");
    remove.type = "button";
    remove.title = "Usuń trening";
    remove.setAttribute("aria-label", "Usuń trening " + run.id);
    remove.disabled = busy;
    remove.addEventListener("click", () => deleteRun(run));
    row.append(name, metric(decimal.format(run.distanceKm) + " km", "Dystans"),
        metric(durationText(run.durationSeconds), "Czas"),
        metric(paceText(run.paceSecondsPerKm), "Tempo /km"), remove);
    return row;
}

function renderHistory() {
    if (!summary) return;
    const type = $("type-filter").value;
    const search = $("search-input").value.trim().toLocaleLowerCase("pl-PL");
    const visible = runs.filter(run => (type === "ALL" || run.type === type)
        && (run.notes || "").toLocaleLowerCase("pl-PL").includes(search));
    $("history-count").textContent = "Widoczne: " + visible.length + " z " + runs.length;
    $("run-list").replaceChildren(...visible.map(runRow));
    $("empty-state").hidden = visible.length > 0;
    $("empty-title").textContent = runs.length ? "Nie znaleziono treningów" : "Nie masz jeszcze treningów";
    $("empty-text").textContent = runs.length ? "Zmień typ lub wyszukiwaną frazę." : "Dodaj pierwszy bieg, aby rozpocząć historię.";
}

function setBusy(value) {
    busy = value;
    $("submit-button").disabled = value || !summary;
    $("refresh-button").disabled = value;
    $("submit-button").textContent = value ? "Proszę czekać…" : "+ Dodaj trening";
    renderHistory();
}

// GET: zarówno historia, jak i podsumowanie są pobierane z backendu.
async function loadRuns() {
    const [newRuns, newSummary] = await Promise.all([request(), request("/summary")]);
    runs = newRuns;
    summary = newSummary;
    renderStats();
    renderChart();
    renderHistory();
}

async function refresh() {
    if (busy) return;
    clearAlert();
    setBusy(true);
    try {
        await loadRuns();
    } catch (error) {
        if (!summary) $("history-count").textContent = "Nie udało się pobrać aktywności";
        notify(error.message, true);
    } finally { setBusy(false); }
}

form.addEventListener("submit", async event => {
    event.preventDefault();
    if (busy || !summary) return;
    const durationSeconds = totalDuration();
    if (durationSeconds <= 0 || durationSeconds > 604800) {
        notify("Podaj czas treningu od 1 sekundy do 168 godzin.", true);
        return;
    }
    const data = {
        trainingDate: $("trainingDate").value,
        distanceKm: Number($("distanceKm").value),
        durationSeconds,
        type: $("type").value,
        notes: $("notes").value.trim()
    };
    clearAlert();
    setBusy(true);
    let saved = false;
    try {
        // POST: przesłanie danych formularza jako JSON.
        await request("", { method:"POST", body:JSON.stringify(data) });
        saved = true;
        form.reset();
        $("trainingDate").value = localDate();
        $("type-filter").value = "ALL";
        $("search-input").value = "";
        showPreview();
        await loadRuns();
        notify("Trening zapisany. Statystyki zostały zaktualizowane.");
    } catch (error) {
        notify(saved ? "Trening zapisano, ale nie udało się odświeżyć statystyk. Kliknij Odśwież." : error.message, true);
    } finally { setBusy(false); }
});

async function deleteRun(run) {
    if (busy || !window.confirm("Usunąć trening z dnia " + readableDate(run.trainingDate) + "?")) return;
    clearAlert();
    setBusy(true);
    let removed = false;
    try {
        await request("/" + run.id, { method: "DELETE" });
        removed = true;
        await loadRuns();
        notify("Trening usunięto.");
    } catch (error) {
        notify(removed ? "Trening usunięto. Kliknij Odśwież." : error.message, true);
    } finally { setBusy(false); }
}

for (const id of ["distanceKm", "hours", "minutes", "seconds"]) $(id).addEventListener("input", showPreview);
$("type-filter").addEventListener("change", renderHistory);
$("search-input").addEventListener("input", renderHistory);
$("refresh-button").addEventListener("click", refresh);
$("jump-to-form").addEventListener("click", () => $("trainingDate").focus());
$("today-label").textContent = new Intl.DateTimeFormat("pl-PL", {
    weekday:"long", day:"numeric", month:"long", year:"numeric"
}).format(new Date());
$("trainingDate").value = localDate();
$("trainingDate").max = localDate();
refresh();
