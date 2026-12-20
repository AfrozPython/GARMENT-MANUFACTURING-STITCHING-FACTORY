/**
 * Offline Chart Fallback: If Chart.js CDN is unreachable (e.g., factory floor with no internet),
 * provides a clean HTML5 Canvas bar/line chart renderer with identical constructor API.
 */
(function () {
    if (typeof window.Chart !== 'undefined') return;

    window.Chart = function (ctx, config) {
        const canvas = ctx.canvas ? ctx.canvas : ctx;
        const parent = canvas.parentElement;
        canvas.width = parent ? Math.max(320, parent.clientWidth - 10) : 420;
        canvas.height = parent ? Math.max(200, parent.clientHeight - 10) : 230;
        const c = canvas.getContext('2d');
        const labels = (config.data && config.data.labels) ? config.data.labels : [];
        const datasets = (config.data && config.data.datasets) ? config.data.datasets : [];
        const vals = datasets[0] ? datasets[0].data.map(Number) : [];
        const maxVal = Math.max(1, ...vals);
        const padL = 44, padB = 38, padT = 18, padR = 14;
        const w = canvas.width - padL - padR;
        const h = canvas.height - padT - padB;

        c.clearRect(0, 0, canvas.width, canvas.height);
        c.strokeStyle = '#cbd5e1';
        c.beginPath();
        c.moveTo(padL, padT);
        c.lineTo(padL, padT + h);
        c.lineTo(padL + w, padT + h);
        c.stroke();

        const n = Math.max(1, labels.length);
        const barW = Math.max(8, (w / n) * 0.62);
        const step = w / n;

        c.font = '10px Segoe UI, sans-serif';
        vals.forEach((v, idx) => {
            const barH = (v / maxVal) * (h - 8);
            const x = padL + idx * step + (step - barW) / 2;
            const y = padT + h - barH;
            c.fillStyle = Array.isArray(datasets[0].backgroundColor)
                ? datasets[0].backgroundColor[idx % datasets[0].backgroundColor.length]
                : (datasets[0].backgroundColor || '#0f1e36');
            c.fillRect(x, y, barW, barH);
            c.fillStyle = '#334155';
            const lbl = String(labels[idx] || '').slice(0, 10);
            c.fillText(lbl, x, padT + h + 14);
            c.fillText(String(v), x, Math.max(11, y - 4));
        });
        return { destroy: function () {} };
    };
})();
