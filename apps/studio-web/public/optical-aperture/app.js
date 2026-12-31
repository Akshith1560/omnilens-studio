"use strict";
(function () {
    const ic = document.getElementById("iris-cv"), ictx = ic.getContext("2d");
    const hc = document.getElementById("hist-cv"), hctx = hc.getContext("2d");
    function drawIris() {
        const f = +document.getElementById("ap").value / 10;
        document.getElementById("fstop").textContent = `f / ${f.toFixed(1)}`;
        const t = (f - 1.4) / (16 - 1.4);
        const rOpen = 98 - t * 74;
        const rot = t * 0.8;
        ictx.clearRect(0, 0, 320, 320);
        ictx.save();
        ictx.translate(160, 160);
        // Anodized lens barrel
        ictx.strokeStyle = "#3f3f46";
        ictx.lineWidth = 18;
        ictx.beginPath();
        ictx.arc(0, 0, 130, 0, Math.PI * 2);
        ictx.stroke();
        // 7 iris blades
        ictx.fillStyle = "#18181b";
        ictx.beginPath();
        ictx.arc(0, 0, 122, 0, Math.PI * 2);
        ictx.moveTo(Math.cos(rot) * rOpen, Math.sin(rot) * rOpen);
        const pts = [];
        for (let i = 0; i < 7; i++) {
            const a = rot + (i / 7) * Math.PI * 2;
            pts.push([Math.cos(a) * rOpen, Math.sin(a) * rOpen]);
        }
        for (let i = 6; i >= 0; i--)
            ictx.lineTo(pts[i][0], pts[i][1]);
        ictx.closePath();
        ictx.fill("evenodd");
        // Inner optical lens glow
        const g = ictx.createRadialGradient(-10, -12, 4, 0, 0, Math.max(12, rOpen));
        g.addColorStop(0, "rgba(125,211,252,.5)");
        g.addColorStop(0.5, "rgba(167,139,250,.18)");
        g.addColorStop(1, "rgba(0,0,0,0)");
        ictx.fillStyle = g;
        ictx.beginPath();
        ictx.arc(0, 0, rOpen, 0, Math.PI * 2);
        ictx.fill();
        ictx.strokeStyle = "#d4a373";
        ictx.lineWidth = 1.5;
        ictx.beginPath();
        pts.forEach((p, i) => i ? ictx.lineTo(p[0], p[1]) : ictx.moveTo(p[0], p[1]));
        ictx.closePath();
        ictx.stroke();
        ictx.restore();
    }
    function drawHist() {
        const ev = +document.getElementById("ev").value / 10;
        const ca = +document.getElementById("ca").value / 100;
        document.getElementById("ev-v").textContent =
            (ev > 0 ? "+" : "") + ev.toFixed(1);
        document.getElementById("ca-v").textContent = Math.round(ca * 100) + "%";
        hctx.clearRect(0, 0, 440, 220);
        [
            ["rgba(239,68,68,.5)", -ca * 18, 0.46],
            ["rgba(34,197,94,.5)", 0, 0.52],
            ["rgba(59,130,246,.55)", ca * 18, 0.58],
        ].forEach(([col, sh, mu]) => {
            hctx.fillStyle = col;
            hctx.beginPath();
            hctx.moveTo(0, 210);
            for (let x = 0; x <= 440; x += 4) {
                const nx = x / 440 - ev * 0.09 - sh / 440;
                const y = 210 - Math.exp(-Math.pow((nx - mu) / 0.16, 2)) * 168;
                hctx.lineTo(x, y);
            }
            hctx.lineTo(440, 210);
            hctx.closePath();
            hctx.fill();
        });
    }
    ["ap", "ev", "ca"].forEach((id) => (document.getElementById(id).oninput = () => {
        drawIris();
        drawHist();
    }));
    drawIris();
    drawHist();
})();
