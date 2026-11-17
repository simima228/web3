import Decimal from "./decimal.mjs";

const SIZE = 400;
const PADDING = 20;
const UNIT_RATIO = 0.35;
const CENTER = SIZE / 2;
const MINOR = 0.5;
const MAJOR = 1;

const X_VALUES = [-5, -4, -3, -2, -1, 0, 1, 2, 3];
const Y_MIN = -3;
const Y_MAX = 5;
const R_VALUES = [1, 2, 3, 4, 5];

const ENDPOINT = "/fcgi-bin/fcgi-server.jar";

function validate({ x, y, r }) {
    const errors = {};

    if (x === null) {
        errors.x = "Выберите X";
    } else if (!X_VALUES.includes(Number(x))) {
        errors.x = `X должен быть целым от ${X_VALUES[0]} до ${X_VALUES[X_VALUES.length - 1]}`;
    }

    if (y === null) {
        errors.y = "Введите Y";
    } else if (y <= Y_MIN || y >= Y_MAX) {
        errors.y = `Y должен быть больше ${Y_MIN} и меньше ${Y_MAX}`;
    }

    if (!R_VALUES.includes(r)) {
        errors.r = "R должен быть целым числом от 1 до 5";
    }

    return errors;
}

function parseNumber(raw) {
    const text = String(raw ?? "").trim().replace(",", ".");
    if (text === "") {
        return null;
    }
    try {
        const value = new Decimal(text);
        return value.isFinite() ? value : null;
    } catch {
        return null;
    }
}

function formatNumber(value) {
    return String(Number(value));
}

const canvas = document.getElementById("canvas");
const ctx = canvas.getContext("2d");
const form = document.querySelector(".form__point");
const submitButton = form.querySelector("button[type='submit']");
const result = document.getElementById("result");
const historyBody = document.getElementById("history__body");

let records = [];
let flagShown = false;
let requestPending = false;
let currentPayload = null;

function css(name) {
    return getComputedStyle(document.documentElement).getPropertyValue(name).trim();
}

function getCurrentR() {
    const value = Number(form.elements.r.value);
    return R_VALUES.includes(value) ? value : R_VALUES[0];
}

function step() {
    return (SIZE / 2 - PADDING) * UNIT_RATIO * 2 / getCurrentR();
}

function toCanvasX(x) {
    return CENTER + x * step();
}

function toCanvasY(y) {
    return CENTER - y * step();
}

function formatDate(timestamp) {
    return new Intl.DateTimeFormat("ru-RU", {
        day: "2-digit",
        month: "2-digit",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
        second: "2-digit",
    }).format(new Date(timestamp));
}

function renderRow(record) {
    const tr = document.createElement("tr");

    for (const value of [formatNumber(record.x), formatNumber(record.y), String(record.r)]) {
        const td = document.createElement("td");
        td.textContent = value;
        tr.append(td);
    }

    const verdict = document.createElement("td");
    verdict.textContent = record.hit ? "попадание" : "промах";
    verdict.dataset.hit = String(Boolean(record.hit));
    tr.append(verdict);

    const time = document.createElement("td");
    const tag = document.createElement("time");
    tag.dateTime = new Date(record.at).toISOString();
    tag.textContent = formatDate(record.at);
    time.append(tag);
    tr.append(time);

    const duration = document.createElement("td");
    duration.textContent = formatDuration(record.durationNs);
    tr.append(duration);

    historyBody.append(tr);
}

function formatDuration(nanoseconds) {
    const ms = nanoseconds / 1e6;
    return ms < 1 ? `${nanoseconds} нс` : `${ms.toFixed(3)} мс`;
}

function renderHistory() {
    historyBody.replaceChildren();
    for (const record of records) {
        renderRow(record);
    }
}

function showResult(payload) {
    currentPayload = payload;
    const record = payload.current;

    result.className = record.hit ? "result result__hit" : "result result__miss";
    result.textContent = `x = ${formatNumber(record.x)}, y = ${formatNumber(record.y)}, `
        + `R = ${record.r} - ${record.hit ? "точка в области" : "точка вне области"}. `
        + `Время сервера: ${formatDate(payload.serverTime)}, `
        + `обработка: ${formatDuration(record.durationNs)}`;
}

function showErrors(errors) {
    currentPayload = null;
    result.className = "result result__error";
    result.textContent = Object.values(errors).join(". ");
}

function clearResult() {
    currentPayload = null;
    result.className = "result";
    result.textContent = "";
}

function htmlValidity() {
    const errors = {};

    for (const field of [form.elements.x, form.elements.y, form.elements.r]) {
        if (field.validity.valid) {
            continue;
        }

        const name = field.name.toUpperCase();

        if (field.validity.valueMissing) {
            errors[field.name] = `Заполните поле ${name}`;
        } else if (field.validity.badInput) {
            errors[field.name] = `${name}: допустимы только числа`;
        } else if (field.validity.rangeUnderflow) {
            errors[field.name] = `${name} не меньше ${field.min}`;
        } else if (field.validity.rangeOverflow) {
            errors[field.name] = `${name} не больше ${field.max}`;
        } else if (field.validity.stepMismatch) {
            errors[field.name] = `${name}: недопустимый шаг`;
        } else if (field.validity.patternMismatch) {
            errors[field.name] = `${name}: введите десятичное число`;
        } else {
            errors[field.name] = field.validationMessage;
        }
    }

    return errors;
}

function drawGrid() {
    const scale = step();

    ctx.save();
    ctx.lineWidth = 1;

    for (const [unitStep, color] of [[MINOR, css("--grid-light")], [MAJOR, css("--grid")]]) {
        const cell = unitStep * scale;
        const n = Math.ceil(CENTER / cell);

        ctx.strokeStyle = color;
        ctx.beginPath();

        for (let i = -n; i <= n; i++) {
            if (i === 0) {
                continue;
            }
            if (unitStep === MINOR && i % 2 === 0) {
                continue;
            }

            const v = Math.round(toCanvasX(i * unitStep)) + 0.5;
            const h = Math.round(toCanvasY(i * unitStep)) + 0.5;
            ctx.moveTo(v, 0);
            ctx.lineTo(v, SIZE);
            ctx.moveTo(0, h);
            ctx.lineTo(SIZE, h);
        }

        ctx.stroke();
    }

    ctx.restore();
}

function drawArea() {
    const radius = getCurrentR() * step();
    const wingTop = 0.5 * Math.sqrt(1 - 0.425 ** 2);

    ctx.save();
    ctx.translate(CENTER, CENTER);
    ctx.scale(radius, -radius);
    ctx.fillStyle = css("--area-blue") || css("--outline-blue");
    ctx.globalAlpha = 0.75;
    ctx.beginPath();

    for (const side of [-1, 1]) {
        ctx.save();
        ctx.scale(side, 1);
        ctx.moveTo(0, 0.375);
        ctx.lineTo(0.0625, 0.375);
        ctx.lineTo(0.1, 0.5);
        ctx.lineTo(0.1375, 0.2);
        ctx.quadraticCurveTo(0.16875, 0.125, 0.2, 0.125);
        ctx.ellipse(0.2, wingTop, 0.225, wingTop - 0.125, 0, -Math.PI / 2, 0);
        ctx.ellipse(0, 0, 1, 0.5, 0, Math.acos(0.425), -Math.acos(0.5625), true);
        ctx.quadraticCurveTo(0.49375, -0.2, 0.425, -0.2);
        ctx.quadraticCurveTo(0.35625, -0.2, 0.2875, -0.3875);
        ctx.quadraticCurveTo(0.23125, -0.25, 0.175, -0.25);
        ctx.quadraticCurveTo(0.0875, -0.25, 0, -0.5);
        ctx.closePath();
        ctx.restore();
    }

    ctx.fill();
    ctx.restore();
}

function drawArrow(fromX, fromY, toX, toY, options = {}) {
    const {
        length = 12,
        width = 5,
        notch = 3,
        color = css("--border-blue"),
    } = options;

    const angle = Math.atan2(toY - fromY, toX - fromX);

    ctx.save();
    ctx.fillStyle = color;
    ctx.translate(toX, toY);
    ctx.rotate(angle);
    ctx.beginPath();
    ctx.moveTo(0, 0);
    ctx.lineTo(-length, -width);
    ctx.lineTo(-length + notch, 0);
    ctx.lineTo(-length, width);
    ctx.closePath();
    ctx.fill();
    ctx.restore();
}

function drawAxis(x1, y1, x2, y2, options = {}) {
    const { color = css("--border-blue"), lineWidth = 2, length = 12 } = options;

    const angle = Math.atan2(y2 - y1, x2 - x1);
    const endX = x2 - Math.cos(angle) * length;
    const endY = y2 - Math.sin(angle) * length;

    ctx.save();
    ctx.strokeStyle = color;
    ctx.lineWidth = lineWidth;
    ctx.beginPath();
    ctx.moveTo(x1, y1);
    ctx.lineTo(endX, endY);
    ctx.stroke();
    ctx.restore();

    drawArrow(x1, y1, x2, y2, {color, length, ...options});
}

function drawLabels() {
    const r = getCurrentR();
    const labels = [
        [r, "R"],
        [r / 2, "R/2"],
        [-r / 2, "−R/2"],
        [-r, "−R"],
    ];

    ctx.save();
    ctx.font = "12px Rubik, sans-serif";

    for (const [value, label] of labels) {
        const px = toCanvasX(value);
        const py = toCanvasY(value);

        ctx.strokeStyle = css("--border-blue");
        ctx.lineWidth = 2;
        ctx.beginPath();
        ctx.moveTo(px + 0.5, CENTER - 6);
        ctx.lineTo(px + 0.5, CENTER + 6);
        ctx.moveTo(CENTER - 6, py + 0.5);
        ctx.lineTo(CENTER + 6, py + 0.5);
        ctx.stroke();

        ctx.lineWidth = 3;
        ctx.strokeStyle = css("--canvas-bg");
        ctx.fillStyle = css("--blue");

        ctx.textAlign = "center";
        ctx.textBaseline = "top";
        ctx.strokeText(label, px, CENTER + 9);
        ctx.fillText(label, px, CENTER + 9);

        ctx.textAlign = "right";
        ctx.textBaseline = "middle";
        ctx.strokeText(label, CENTER - 9, py);
        ctx.fillText(label, CENTER - 9, py);
    }

    ctx.fillStyle = css("--border-blue");
    ctx.font = "500 14px Rubik, sans-serif";
    ctx.textAlign = "right";
    ctx.textBaseline = "top";
    ctx.fillText("X", SIZE - PADDING, CENTER + 9);
    ctx.textAlign = "left";
    ctx.fillText("Y", CENTER + 9, PADDING);

    ctx.restore();
}

function drawPoints() {
    const r = getCurrentR();
    ctx.save();
    ctx.globalAlpha = 1;
    ctx.lineWidth = 2;
    ctx.strokeStyle = css("--grid");

    for (const point of records) {
        if (Number(point.r) !== r) {
            continue;
        }
        const px = toCanvasX(point.x);
        const py = toCanvasY(point.y);

        if (px < 0 || px > SIZE || py < 0 || py > SIZE) {
            continue;
        }

        ctx.beginPath();
        ctx.arc(px, py, 5, 0, Math.PI * 2);
        ctx.fillStyle = point.hit ? css("--hit") : css("--miss");
        ctx.fill();
        ctx.stroke();
    }

    ctx.restore();
}

function drawFlag() {
    const h = SIZE * 8 / 11;
    const unit = h / 160;
    const radius = 27.5 * unit;
    const blue = "#0038b8";

    ctx.save();
    ctx.globalAlpha = 0.1;
    ctx.translate(0, (SIZE - h) / 2);

    ctx.fillStyle = "#ffffff";
    ctx.fillRect(0, 0, SIZE, h);

    ctx.fillStyle = blue;
    ctx.fillRect(0, 15 * unit, SIZE, 25 * unit);
    ctx.fillRect(0, h - 40 * unit, SIZE, 25 * unit);

    ctx.strokeStyle = blue;
    ctx.lineWidth = 5.5 * unit;
    ctx.lineJoin = "miter";

    for (const offset of [0, Math.PI]) {
        ctx.beginPath();
        for (let k = 0; k < 3; k++) {
            const angle = offset - Math.PI / 2 + k * 2 * Math.PI / 3;
            const x = SIZE / 2 + radius * Math.cos(angle);
            const y = h / 2 + radius * Math.sin(angle);

            if (k === 0) {
                ctx.moveTo(x, y);
            } else {
                ctx.lineTo(x, y);
            }
        }
        ctx.closePath();
        ctx.stroke();
    }

    ctx.restore();
}

function drawPlane() {
    ctx.clearRect(0, 0, SIZE, SIZE);

    if (flagShown) {
        drawFlag();
    }

    drawGrid();
    drawArea();
    drawAxis(PADDING, CENTER, SIZE - PADDING, CENTER);
    drawAxis(CENTER, SIZE - PADDING, CENTER, PADDING);
    drawLabels();
    drawPoints();
}

function pointerToMath(event) {
    const rect = canvas.getBoundingClientRect();
    const px = (event.clientX - rect.left) * SIZE / rect.width;
    const py = (event.clientY - rect.top) * SIZE / rect.height;

    return {
        x: (px - CENTER) / step(),
        y: (CENTER - py) / step(),
    };
}

async function request(params, method = "GET") {
    const response = await fetch(`${ENDPOINT}?${params}`, {
        method,
        cache: "no-store",
        headers: { Accept: "application/json" },
    });

    let data;
    try {
        data = await response.json();
    } catch {
        throw new Error(`Сервер вернул некорректный ответ (${response.status})`);
    }

    if (!response.ok) {
        throw new Error(data.error ?? `Сервер ответил ${response.status}`);
    }

    return data;
}

form.addEventListener("submit", async (event) => {
    event.preventDefault();

    if (requestPending) {
        return;
    }

    const htmlErrors = htmlValidity();
    if (Object.keys(htmlErrors).length > 0) {
        showErrors(htmlErrors);
        return;
    }

    const data = new FormData(form);
    const point = {
        x: parseNumber(data.get("x")),
        y: parseNumber(data.get("y")),
        r: getCurrentR(),
    };

    const errors = validate(point);
    if (Object.keys(errors).length > 0) {
        showErrors(errors);
        return;
    }

    requestPending = true;
    submitButton.disabled = true;

    try {
        const params = new URLSearchParams({
            x: formatNumber(point.x),
            y: formatNumber(point.y),
            r: String(point.r),
        });
        const payload = await request(params);

        records = payload.history;
        renderHistory();
        drawPlane();
        showResult(payload);
    } catch (error) {
        showErrors({ network: error.message });
    } finally {
        requestPending = false;
        submitButton.disabled = false;
    }
});

form.addEventListener("reset", clearResult);

canvas.addEventListener("click", (event) => {
    const { x, y } = pointerToMath(event);

    if (x < X_VALUES[0] || x > X_VALUES[X_VALUES.length - 1] || y <= Y_MIN || y >= Y_MAX) {
        showErrors({ canvas: `X должен быть от ${X_VALUES[0]} до ${X_VALUES[X_VALUES.length - 1]}, Y — больше ${Y_MIN} и меньше ${Y_MAX}` });
        return;
    }

    const selectedX = X_VALUES.reduce((nearest, value) => Math.abs(value - x) < Math.abs(nearest - x) ? value : nearest);
    form.elements.x.value = String(selectedX);
    form.elements.y.value = String(y);
    form.requestSubmit();
});

document.getElementById("clear-history").addEventListener("click", async (event) => {
    if (requestPending) {
        return;
    }

    const button = event.currentTarget;
    requestPending = true;
    button.disabled = true;

    try {
        const payload = await request(new URLSearchParams({ action: "history" }), "DELETE");
        records = payload.history;
        renderHistory();
        clearResult();
        drawPlane();
    } catch (error) {
        showErrors({ network: error.message });
    } finally {
        requestPending = false;
        button.disabled = false;
    }
});

document.querySelector(".header__name-copyright").addEventListener("click", () => {
    flagShown = !flagShown;
    drawPlane();
});

form.elements.r.addEventListener("change", drawPlane);

window.addEventListener("focus", () => {
    renderHistory();
    if (currentPayload !== null) {
        showResult(currentPayload);
    }
});

async function init() {
    drawPlane();

    try {
        const payload = await request(new URLSearchParams({ action: "history" }));
        records = payload.history;
        renderHistory();
        drawPlane();
    } catch (error) {
        showErrors({ network: `История недоступна: ${error.message}` });
    }

    if (document.fonts) {
        await document.fonts.ready;
        drawPlane();
    }
}

init().catch(console.error);

