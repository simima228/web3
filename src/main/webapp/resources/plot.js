const byId = id => document.getElementById(id);
const SIZE = 600, CENTER = SIZE / 2;
const css = name => getComputedStyle(document.documentElement).getPropertyValue(name);
const decimal = value => /^[+-]?(?:\d+(?:[.,]\d*)?|[.,]\d+)$/.test(value.trim())
    ? Number(value.replace(",", ".")) : NaN;
const read = id => decimal(byId(id).value);
const radiusValue = () => byId("point:r") ? read("point:r") : 3;
const getCurrentR = () => radiusValue() > 2 && radiusValue() < 5 ? radiusValue() : 3;
let ctx, scale;
const step = () => scale;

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
    const extent = Math.max(3.4, Math.abs(dx) + r, Math.abs(dy) + r);
    scale = 268 / extent;
    ctx.clearRect(0, 0, SIZE, SIZE);
    ctx.font = "16px system-ui";
    ctx.fillStyle = "#52677e";
    ctx.lineWidth = 1;
    const spacing = Math.max(1, Math.ceil(extent / 6));
    for (let i = -6; i <= 6; i++) {
        const n = i * spacing;
        const pos = CENTER + n * scale;
        if (pos < 14 || pos > SIZE - 14) continue;
        ctx.strokeStyle = i ? "#e1e9f4" : "#334d6b";
        ctx.beginPath();
        ctx.moveTo(6, pos); ctx.lineTo(SIZE - 6, pos);
        ctx.moveTo(pos, 6); ctx.lineTo(pos, SIZE - 6);
        ctx.stroke();
        if (i) {
            ctx.fillText(n, pos - 5, CENTER + 21);
            ctx.fillText(-n, CENTER + 7, pos - 5);
        }
    }
    ctx.fillText("X", 580, 288);
    ctx.fillText("Y", 277, 20);
    ctx.save();
    ctx.translate(CENTER + dx * scale, CENTER - dy * scale);
    ctx.rotate(-(angle % 360) * Math.PI / 180);
    ctx.translate(-CENTER, -CENTER);
    drawArea();
    ctx.restore();
    const marker = byId("marker");
    if (marker && Number(marker.dataset.r) === radiusValue()) {
        ctx.beginPath();
        ctx.arc(CENTER + marker.dataset.x * scale, CENTER - marker.dataset.y * scale, 8, 0, Math.PI * 2);
        ctx.fillStyle = marker.dataset.hit === "true" ? "#00815a" : "#d23d40";
        ctx.fill();
        ctx.lineWidth = 3;
        ctx.strokeStyle = "white";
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
    if (data.status === "success") byId("point").scrollIntoView();
}
paint();
