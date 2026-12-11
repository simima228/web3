const byId = id => document.getElementById(id);
const SIZE = 400;
const PADDING = 20;
const UNIT_RATIO = 0.35;
const CENTER = SIZE / 2;
const MINOR = 0.5;
const MAJOR = 1;
const css = name => getComputedStyle(document.documentElement).getPropertyValue(name).trim();
const decimal = value => /^[+-]?(?:\d+(?:[.,]\d*)?|[.,]\d+)$/.test(value.trim())
    ? Number(value.replace(",", ".")) : NaN;
const read = id => decimal(byId(id).value);
const radiusValue = () => byId("point:r") ? read("point:r") : 3;
const getCurrentR = () => radiusValue() > 2 && radiusValue() < 5 ? radiusValue() : 3;
let ctx, scale;
const step = () => scale;

let flagShown = false;
const toCanvasX = x => CENTER + x * step();
const toCanvasY = y => CENTER - y * step();

function drawGrid() {
    const scale = step();

    ctx.save();
    ctx.lineWidth = 1;

    for (const [unitStep, color] of [[MINOR, css("--grid-light")], [MAJOR, css("--grid")]]) {
        const cell = unitStep * scale;
        if (cell < 2) continue;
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
        [r, r],
        [r / 2, r / 2],
        [-r / 2, -r / 2],
        [-r, -r],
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

function transform(canvas) {
    return ["dx", "dy", "angle"].map(key => {
        const input = byId("edit:" + key);
        return input ? Number.isFinite(read(input.id)) ? read(input.id) : 0 : Number(canvas.dataset[key]);
    });
}

function paint() {
    const canvas = byId("canvas");
    if (!canvas) return;
    ctx = canvas.getContext("2d");
    const [dx, dy, angle] = transform(canvas);
    const r = getCurrentR();
    const extent = Math.max(Math.abs(dx), Math.abs(dy)) + r;
    scale = Math.min((CENTER - PADDING) * UNIT_RATIO * 2 / r, (CENTER - PADDING) / extent);
    ctx.clearRect(0, 0, SIZE, SIZE);
    if (flagShown) drawFlag();
    drawGrid();
    ctx.save();
    ctx.translate(CENTER + dx * scale, CENTER - dy * scale);
    ctx.rotate(-(angle % 360) * Math.PI / 180);
    ctx.translate(-CENTER, -CENTER);
    drawArea();
    ctx.restore();
    drawAxis(PADDING, CENTER, SIZE - PADDING, CENTER);
    drawAxis(CENTER, SIZE - PADDING, CENTER, PADDING);
    drawLabels();
    const marker = byId("marker");
    if (marker && Number(marker.dataset.r) === radiusValue()) {
        ctx.beginPath();
        ctx.arc(CENTER + marker.dataset.x * scale, CENTER - marker.dataset.y * scale, 5, 0, Math.PI * 2);
        ctx.fillStyle = marker.dataset.hit === "true" ? css("--hit") : css("--miss");
        ctx.fill();
        ctx.lineWidth = 3;
        ctx.strokeStyle = css("--grid");
        ctx.stroke();
    }
}

function validPoint() {
    const feedback = byId("feedback");
    const y = read("point:y:value");
    if (!(radiusValue() > 2 && radiusValue() < 5)) feedback.textContent = "Введите R строго между 2 и 5";
    else if (!byId("point:x").value) feedback.textContent = "Выберите X";
    else if (!(y > -3 && y < 3)) feedback.textContent = "Введите Y строго между −3 и 3";
    else { feedback.textContent = ""; return true; }
    return false;
}

document.addEventListener("click", event => {
    if (event.target.id !== "canvas" || !byId("point")) return;
    if (!(radiusValue() > 2 && radiusValue() < 5)) {
        byId("feedback").textContent = "Невозможно определить координаты. Укажите R между 2 и 5.";
        return;
    }
    const rect = event.target.getBoundingClientRect();
    const x = ((event.clientX - rect.left) * SIZE / rect.width - CENTER) / scale;
    const y = (CENTER - (event.clientY - rect.top) * SIZE / rect.height) / scale;
    byId("point:x").value = Math.max(-2, Math.min(2, Math.round(x * 2) / 2)).toFixed(1);
    byId("point:y:value").value = String(Math.max(-2.999999, Math.min(2.999999, +y.toFixed(6))));
    byId("point:check").click();
});
document.addEventListener("input", event => {
    if (event.target.id === "point:r" || event.target.id.startsWith("edit:")) paint();
});
function paintAfter(data) { if (data.status === "success") paint(); }
function showPoint(data) {
    paintAfter(data);
    if (data.status === "success") byId("form").scrollIntoView();
}
paint();

document.querySelector(".header__name-copyright").addEventListener("click", () => {
    flagShown = !flagShown;
    paint();
});
document.fonts.ready.then(paint);
