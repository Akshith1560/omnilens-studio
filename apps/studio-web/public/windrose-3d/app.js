"use strict";
(() => {
    const WORLDS = [
        {
            word: "MISTRAL",
            bg: "#0d56f0",
            ink: "#ffffff",
            muted: "rgba(255,255,255,.82)",
            body: "#d9ff2f",
            rim: "#14213d",
            glass: "#7be8ff",
            num: "04",
            name: "Aero Prime 50mm",
            tag: "Built to cut flare when every stop counts.",
            deg: 233,
            dir: "SW",
            price: "€1,290",
            specs: [
                ["Weight", "410 g"],
                ["Mount", "Full-Frame"],
                ["Aperture", "f/1.2"],
                ["Coating", "Nano-AR"],
            ],
        },
        {
            word: "SIMOOM",
            bg: "#9e4c2d",
            ink: "#ffffff",
            muted: "rgba(255,255,255,.84)",
            body: "#2ec4b6",
            rim: "#2a1810",
            glass: "#ffe5a3",
            num: "07",
            name: "Field Explorer 28mm",
            tag: "Where the paved studio ends, it starts.",
            deg: 315,
            dir: "NW",
            price: "€1,090",
            specs: [
                ["Weight", "385 g"],
                ["Seal", "IP67"],
                ["Aperture", "f/2.0"],
                ["Min Focus", "0.18 m"],
            ],
        },
        {
            word: "CORSO",
            bg: "#dcc9cf",
            ink: "#24191e",
            muted: "rgba(36,25,30,.75)",
            body: "#cfd6df",
            rim: "#c81d38",
            glass: "#ff99aa",
            num: "09",
            name: "Rangefinder 35mm",
            tag: "Tactile alloy mechanics with red-line grip.",
            deg: 358,
            dir: "N",
            price: "€1,450",
            specs: [
                ["Weight", "295 g"],
                ["Body", "Alloy"],
                ["Aperture", "f/1.4"],
                ["Blades", "11 Curved"],
            ],
        },
        {
            word: "HELM",
            bg: "#1c144a",
            ink: "#ffffff",
            muted: "rgba(255,255,255,.78)",
            body: "#5e4bff",
            rim: "#0f0b24",
            glass: "#9ee7ff",
            num: "12",
            name: "Cinema Anamorphic 85mm",
            tag: "Stepped focus gears for 2.39:1 capture.",
            deg: 45,
            dir: "NE",
            price: "€2,900",
            specs: [
                ["Weight", "1.18 kg"],
                ["Drive", "0.8 MOD"],
                ["T-Stop", "T1.5"],
                ["Shell", "Carbon"],
            ],
        },
    ];
    const worldEl = document.getElementById("world");
    const bgWord = document.getElementById("bgWord");
    const rigNum = document.getElementById("rigNum");
    const rigName = document.getElementById("rigName");
    const rigTag = document.getElementById("rigTag");
    const reserveBtn = document.getElementById("reserveBtn");
    const bearing = document.getElementById("bearing");
    const needle = document.getElementById("needle");
    const specsEl = document.getElementById("specs");
    const strip = document.getElementById("worldStrip");
    const kitCount = document.getElementById("kitCount");
    const canvas = document.getElementById("rigCanvas");
    const ctx = canvas.getContext("2d");
    let cur = 0, kit = 0;
    let yaw = -0.35, pitch = 0.22, dragging = false, lx = 0, ly = 0;
    const motion = matchMedia("(prefers-reduced-motion: reduce)");
    WORLDS.forEach((w, i) => {
        const b = document.createElement("button");
        b.type = "button";
        b.className = "w-btn";
        b.setAttribute("role", "tab");
        b.innerHTML = `<span class="dot" style="background:${w.bg}"></span>${w.word}`;
        b.addEventListener("click", () => selectWorld(i));
        strip.appendChild(b);
    });
    function selectWorld(i) {
        cur = (i + WORLDS.length) % WORLDS.length;
        const w = WORLDS[cur];
        worldEl.style.setProperty("--bg", w.bg);
        worldEl.style.setProperty("--ink", w.ink);
        worldEl.style.setProperty("--muted", w.muted);
        worldEl.style.setProperty("--accent", w.body);
        bgWord.textContent = w.word;
        bgWord.style.color =
            cur === 2 ? "rgba(200,29,56,.22)" : "rgba(255,255,255,.26)";
        rigNum.textContent = w.num;
        rigName.textContent = w.name;
        rigTag.textContent = w.tag;
        reserveBtn.textContent = `Add to kit · ${w.price}`;
        specsEl.innerHTML = w.specs
            .map(([k, v]) => `<div class="spec-row"><dt>${k}</dt><dd>${v}</dd></div>`)
            .join("");
        if (motion.matches)
            draw();
        bearing.textContent = `${w.deg}° ${w.dir}`;
        needle.style.transform = `rotate(${w.deg}deg)`;
        [...strip.children].forEach((b, idx) => {
            b.classList.toggle("active", idx === cur);
            b.setAttribute("aria-selected", String(idx === cur));
        });
    }
    reserveBtn.addEventListener("click", () => {
        kit += 1;
        kitCount.textContent = String(kit);
    });
    // 3D wireframe + shaded lens barrel projection
    function proj(x, y, z) {
        const cy = Math.cos(yaw), sy = Math.sin(yaw);
        const cp = Math.cos(pitch), sp = Math.sin(pitch);
        const x1 = x * cy - z * sy;
        const z1 = x * sy + z * cy;
        const y1 = y * cp - z1 * sp;
        const z2 = y * sp + z1 * cp + 520;
        const f = 540 / z2;
        return [canvas.width / 2 + x1 * f, canvas.height / 2 + y1 * f, f];
    }
    function ringPoints(zPos, rad, segs = 40) {
        const pts = [];
        for (let i = 0; i <= segs; i++) {
            const a = (i / segs) * Math.PI * 2;
            pts.push(proj(Math.cos(a) * rad, Math.sin(a) * rad, zPos));
        }
        return pts;
    }
    function draw() {
        const w = WORLDS[cur];
        ctx.clearRect(0, 0, canvas.width, canvas.height);
        // Ground shadow
        ctx.save();
        ctx.fillStyle = "rgba(0,0,0,.28)";
        ctx.beginPath();
        ctx.ellipse(canvas.width / 2, canvas.height * 0.81, 180, 26, 0, 0, Math.PI * 2);
        ctx.fill();
        ctx.restore();
        const rings = [
            { z: -135, r: 92, col: w.rim, w: 12 },
            { z: -98, r: 100, col: w.body, w: 16 },
            { z: -42, r: 106, col: w.rim, w: 18 },
            { z: 18, r: 104, col: w.body, w: 20 },
            { z: 76, r: 94, col: w.rim, w: 16 },
            { z: 118, r: 86, col: w.body, w: 12 },
        ];
        // Sort back-to-front by center Z after yaw
        const ordered = rings
            .map((rg) => {
            const zt = rg.z * Math.cos(yaw);
            return { ...rg, zt };
        })
            .sort((a, b) => b.zt - a.zt);
        // Connecting longitudinal ribs
        ctx.strokeStyle = "rgba(10,12,20,.42)";
        ctx.lineWidth = 2;
        for (let k = 0; k < 16; k++) {
            const a = (k / 16) * Math.PI * 2;
            ctx.beginPath();
            const p0 = proj(Math.cos(a) * 92, Math.sin(a) * 92, -135);
            const p1 = proj(Math.cos(a) * 106, Math.sin(a) * 106, -42);
            const p2 = proj(Math.cos(a) * 86, Math.sin(a) * 86, 118);
            ctx.moveTo(p0[0], p0[1]);
            ctx.lineTo(p1[0], p1[1]);
            ctx.lineTo(p2[0], p2[1]);
            ctx.stroke();
        }
        // Draw rings
        ordered.forEach((rg) => {
            const pts = ringPoints(rg.z, rg.r, 48);
            ctx.beginPath();
            pts.forEach(([x, y], idx) => idx === 0 ? ctx.moveTo(x, y) : ctx.lineTo(x, y));
            ctx.closePath();
            ctx.fillStyle = rg.col;
            ctx.globalAlpha = 0.88;
            ctx.fill();
            ctx.globalAlpha = 1;
            ctx.lineWidth = 3;
            ctx.strokeStyle = "rgba(255,255,255,.34)";
            ctx.stroke();
        });
        // Front optical glass element with specular reflection
        const front = ringPoints(126, 68, 48);
        const [fx, fy, ff] = proj(0, 0, 126);
        const grad = ctx.createRadialGradient(fx - 20 * ff, fy - 24 * ff, 8 * ff, fx, fy, 74 * ff);
        grad.addColorStop(0, "#ffffff");
        grad.addColorStop(0.28, w.glass);
        grad.addColorStop(0.75, w.bg);
        grad.addColorStop(1, "#070912");
        ctx.beginPath();
        front.forEach(([x, y], idx) => idx === 0 ? ctx.moveTo(x, y) : ctx.lineTo(x, y));
        ctx.closePath();
        ctx.fillStyle = grad;
        ctx.fill();
        ctx.lineWidth = 4;
        ctx.strokeStyle = "rgba(255,255,255,.6)";
        ctx.stroke();
        // Update live compass readout offset while orbiting
        const liveDeg = Math.round((((w.deg + (yaw * 180) / Math.PI) % 360) + 360) % 360);
        const dirs = ["N", "NE", "E", "SE", "S", "SW", "W", "NW"];
        bearing.textContent = `${liveDeg}° ${dirs[Math.round(liveDeg / 45) % 8]}`;
        needle.style.transform = `rotate(${liveDeg}deg)`;
    }
    canvas.addEventListener("pointerdown", (e) => {
        dragging = true;
        lx = e.clientX;
        ly = e.clientY;
        canvas.setPointerCapture(e.pointerId);
    });
    canvas.addEventListener("pointermove", (e) => {
        if (!dragging)
            return;
        yaw += (e.clientX - lx) * 0.01;
        pitch = Math.max(-0.8, Math.min(0.8, pitch + (e.clientY - ly) * 0.008));
        lx = e.clientX;
        ly = e.clientY;
        draw();
    });
    canvas.addEventListener("lostpointercapture", () => {
        dragging = false;
    });
    window.addEventListener("keydown", (e) => {
        if (e.key === "ArrowRight")
            selectWorld(cur + 1);
        else if (e.key === "ArrowLeft")
            selectWorld(cur - 1);
    });
    let frame = 0;
    let last = 0;
    function loop(now) {
        if (!dragging && last)
            yaw += Math.min(50, now - last) * 0.00036;
        last = now;
        draw();
        frame = requestAnimationFrame(loop);
    }
    function syncMotion() {
        cancelAnimationFrame(frame);
        last = 0;
        draw();
        if (!motion.matches && !document.hidden)
            frame = requestAnimationFrame(loop);
    }
    motion.addEventListener("change", syncMotion);
    document.addEventListener("visibilitychange", syncMotion);
    selectWorld(0);
    syncMotion();
})();
