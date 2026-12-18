#!/usr/bin/env node
// Builds a stacked DPS bar chart (SVG) from the GameTest CSV report.
// Usage: node scripts/generate-dps-chart.mjs [input.csv] [output.svg]

import fs from "node:fs";
import path from "node:path";

const input = process.argv[2] ?? path.join("build", "gameTestRun", "kots-dps-results.csv");
const output = process.argv[3] ?? path.join("docs", "dps-benchmark.svg");

const text = fs.readFileSync(input, "utf8").replace(/^\uFEFF/, "").trim();
const lines = text.split(/\r?\n/).filter(Boolean);
if (lines.length < 2) throw new Error(`No data rows in ${input}`);

const header = lines[0].split(",");
const hasAbilityBreakdown = header.includes("ability_crit_damage") && header.includes("ability_resonance_damage");
const rows = lines.slice(1).map((line) => {
    const cells = line.split(",");
    const row = {};
    header.forEach((name, index) => {
        row[name] = cells[index] ?? "";
    });
    if (!hasAbilityBreakdown && Math.abs(Number(row.ability_damage) - Number(row.normal_ability_damage)) > 0.001) {
        throw new Error(`CSV lacks the critical/resonance ability breakdown for ${row.element}. Run the benchmark again.`);
    }
    return {
        element: row.element,
        itemId: row.item_id,
        implemented: row.implemented === "true",
        duration: Number(row.duration_seconds),
        total: Number(row.total_damage),
        dps: Number(row.dps),
        ordinaryAttacks: Number(row.ordinary_attack_damage ?? (Number(row.normal_weapon_damage) + Number(row.crit_damage) - Number(row.ability_crit_damage ?? 0))),
        directAbility: Number(row.direct_ability_damage ?? (Number(row.normal_ability_damage) + Number(row.ability_crit_damage ?? 0))),
        other: Number(row.other_damage),
        resonance: Number(row.resonance_damage),
        critHits: Number(row.crit_hits),
        doubleCritHits: Number(row.double_crit_hits),
        critTotal: Number(row.crit_total_damage),
        resonanceExplosions: Number(row.resonance_explosions),
        shatteredResonances: Number(row.shattered_resonances),
        attacks: Number(row.attacks),
        abilityUses: Number(row.ability_uses),
    };
});

const width = 1240;
const left = 170;
const right = 110;
const top = 150;
const rowHeight = 25;
const barHeight = 17;
const plotWidth = width - left - right;
const height = top + rows.length * rowHeight + 80;
const maxDps = Math.max(1, ...rows.map((row) => row.dps));
const scale = plotWidth / maxDps;

const colors = {
    weapon: "#3b82f6",
    ability: "#f97316",
    resonance: "#a855f7",
    other: "#64748b",
    placeholder: "#cbd5e1",
    implementedText: "#0f172a",
    placeholderText: "#64748b",
    grid: "#e2e8f0",
};

function esc(value) {
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;");
}

function num(value, digits = 1) {
    return Number(value).toFixed(digits).replace(/\.0+$/, "");
}

function formatDps(value) {
    if (value >= 1000) return value.toFixed(0);
    if (value >= 100) return value.toFixed(1);
    return value.toFixed(2);
}

const parts = [];
parts.push(`<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}" viewBox="0 0 ${width} ${height}">`);
parts.push(`<rect width="${width}" height="${height}" fill="#ffffff"/>`);
parts.push(`<text x="${left}" y="40" font-family="Segoe UI, Arial, sans-serif" font-size="24" font-weight="700" fill="#0f172a">Keepers of the Stones II — DPS by Stone</text>`);
parts.push(`<text x="${left}" y="66" font-family="Segoe UI, Arial, sans-serif" font-size="13" fill="#475569">${rows[0]?.duration ?? 60} seconds of combat against a neutral cow (0 armor, 0 resistances); extra passives active.</text>`);
parts.push(`<text x="${left}" y="84" font-family="Segoe UI, Arial, sans-serif" font-size="12" fill="#64748b">Critical hits are included in their source's damage. All resonance hits, including shattered ones, are shown separately.</text>`);

const legendY = 112;
const legendItems = [
    ["Normal Attacks", colors.weapon],
    ["Abilities", colors.ability],
    ["Resonance", colors.resonance],
    ["Other", colors.other],
    ["Placeholders (0 DPS)", colors.placeholder],
];
let legendX = left;
for (const [label, color] of legendItems) {
    parts.push(`<rect x="${legendX}" y="${legendY - 10}" width="14" height="14" rx="2" fill="${color}"/>`);
    parts.push(`<text x="${legendX + 20}" y="${legendY + 1}" font-family="Segoe UI, Arial, sans-serif" font-size="12" fill="#334155">${esc(label)}</text>`);
    legendX += 20 + label.length * 7.2 + 26;
}

// Vertical grid lines and axis labels.
const ticks = 5;
for (let tick = 0; tick <= ticks; tick++) {
    const value = (maxDps * tick) / ticks;
    const x = left + value * scale;
    parts.push(`<line x1="${x}" y1="${top - 14}" x2="${x}" y2="${height - 62}" stroke="${colors.grid}" stroke-width="1"/>`);
    parts.push(`<text x="${x}" y="${top - 20}" text-anchor="middle" font-family="Segoe UI, Arial, sans-serif" font-size="11" fill="#64748b">${formatDps(value)}</text>`);
}

rows.forEach((row, index) => {
    const y = top + index * rowHeight;
    const textY = y + barHeight - 4;
    const labelColor = row.implemented ? colors.implementedText : colors.placeholderText;
    const labelWeight = row.implemented ? "700" : "400";
    parts.push(`<text x="${left - 12}" y="${textY}" text-anchor="end" font-family="Segoe UI, Arial, sans-serif" font-size="12" font-weight="${labelWeight}" fill="${labelColor}">${esc(row.element)}</text>`);

    if (!row.implemented || row.dps <= 0) {
        parts.push(`<rect x="${left}" y="${y + 2}" width="${Math.max(1, plotWidth)}" height="${barHeight - 4}" fill="#f8fafc"/>`);
        parts.push(`<text x="${left + 6}" y="${textY}" font-family="Segoe UI, Arial, sans-serif" font-size="11" fill="${colors.placeholderText}">0</text>`);
        return;
    }

    let cursor = left;
    const segments = [
        [row.ordinaryAttacks, colors.weapon, "normal attacks"],
        [row.directAbility, colors.ability, "abilities"],
        [row.resonance, colors.resonance, "resonance"],
        [row.other, colors.other, "other"],
    ];
    const tooltip = `${row.element}: ${formatDps(row.dps)} DPS\n` +
        segments.map(([damage, , name]) => `${name}: ${formatDps(damage / row.duration)} DPS`).join("\n") +
        `\nability uses: ${row.abilityUses}` +
        `\ncrits: ${row.critHits}${row.doubleCritHits > 0 ? ` (double crits: ${row.doubleCritHits})` : ""}` +
        `\nresonances: ${row.resonanceExplosions} threshold, ${row.shatteredResonances} shattered`;
    parts.push(`<g><title>${esc(tooltip)}</title>`);
    for (const [damage, color] of segments) {
        if (damage <= 0) continue;
        const segmentWidth = (damage / row.duration) * scale;
        parts.push(`<rect x="${cursor.toFixed(2)}" y="${y + 2}" width="${Math.max(0.4, segmentWidth).toFixed(2)}" height="${barHeight - 4}" fill="${color}"/>`);
        cursor += segmentWidth;
    }
    parts.push(`<text x="${(cursor + 8).toFixed(2)}" y="${textY}" font-family="Segoe UI, Arial, sans-serif" font-size="12" font-weight="700" fill="#0f172a">${formatDps(row.dps)} DPS</text>`);
    parts.push("</g>");
});

const footerY = height - 28;
parts.push(`<text x="${left}" y="${footerY}" font-family="Segoe UI, Arial, sans-serif" font-size="11" fill="#64748b">Source: ${esc(path.basename(input))}; measurements: ${rows.length}; implemented: ${rows.filter((row) => row.implemented).length}; target has no resistances; fixed seed for reproducibility.</text>`);
parts.push("</svg>");

fs.mkdirSync(path.dirname(output), { recursive: true });
fs.writeFileSync(output, parts.join("\n") + "\n", "utf8");
console.log(`Wrote ${output} (${rows.length} measurements, max DPS ${num(maxDps, 2)})`);
