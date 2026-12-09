const refreshHistory = () => byId("history:reload").click();
function connect() {
    const url = new URL("updates", location.href);
    url.protocol = location.protocol === "https:" ? "wss:" : "ws:";
    const socket = new WebSocket(url);
    socket.onopen = refreshHistory;
    socket.onmessage = refreshHistory;
    socket.onclose = () => setTimeout(connect, 2500);
}
connect();

byId("file").addEventListener("change", async event => {
    const file = event.target.files[0];
    if (!file) return;
    const status = byId("uploadStatus");
    status.textContent = "Проверка…";
    try {
        const response = await fetch("api/check", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "X-CSRF-Token": document.querySelector("#history [name=csrf]").value,
                "Idempotency-Key": crypto.getRandomValues(new Uint32Array(4)).join("-")
            },
            body: file
        });
        const result = await response.json();
        status.textContent = response.ok ? "Проверено точек: " + result.length : result.error;
        if (response.ok) refreshHistory();
    } catch {
        status.textContent = "Не удалось получить ответ сервера";
    } finally {
        event.target.value = "";
    }
});
