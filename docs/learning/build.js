// Builds docs/Learn Native Android.docx from docs/learning/learn-native.md.
// Usage (from docs/learning/): npm install && npm run build
// Optional: node build.js <input.md> <output.docx>
const fs = require("fs");
const path = require("path");
const {
  Document, Packer, Paragraph, TextRun, HeadingLevel, Table, TableRow, TableCell,
  WidthType, ShadingType, BorderStyle, LevelFormat, AlignmentType, Footer, PageNumber,
} = require("docx");

const input = process.argv[2] || path.join(__dirname, "learn-native.md");
const output = process.argv[3] || path.join(__dirname, "..", "Learn Native Android.docx");
const lines = fs.readFileSync(input, "utf8").replace(/\r\n/g, "\n").split("\n");

const BODY_FONT = "Calibri";
const CODE_FONT = "Consolas";
const ACCENT = "6D28D9";
const CONTENT_WIDTH = 9026; // A4 with 1" margins, in DXA

// Inline markdown: **bold**, `code`, *italic*, [text](url) -> text
function inlineRuns(text, base = {}) {
  text = text.replace(/\[([^\]]+)\]\(([^)]+)\)/g, "$1");
  const runs = [];
  const re = /(\*\*[^*]+(?:\*(?!\*)[^*]*)*\*\*|`[^`]+`|\*[^*\s][^*]*\*)/g;
  let last = 0;
  let m;
  while ((m = re.exec(text))) {
    if (m.index > last) runs.push(new TextRun({ text: text.slice(last, m.index), ...base }));
    const tok = m[0];
    if (tok.startsWith("**")) runs.push(...inlineRuns(tok.slice(2, -2), { ...base, bold: true }));
    else if (tok.startsWith("`"))
      runs.push(new TextRun({ text: tok.slice(1, -1), ...base, font: CODE_FONT, size: 20, color: "5B21B6" }));
    else runs.push(...inlineRuns(tok.slice(1, -1), { ...base, italics: true }));
    last = m.index + tok.length;
  }
  if (last < text.length) runs.push(new TextRun({ text: text.slice(last), ...base }));
  return runs;
}

const headingLevels = [HeadingLevel.HEADING_1, HeadingLevel.HEADING_2, HeadingLevel.HEADING_3, HeadingLevel.HEADING_4];
const children = [];
let listInstance = 0;
let titleDone = false;

function splitRow(line) {
  return line.trim().replace(/^\|/, "").replace(/\|$/, "").split("|").map((c) => c.trim());
}

function buildTable(rows) {
  const header = rows[0];
  const body = rows.slice(2);
  const cols = header.length;
  const lens = header.map((_, i) =>
    Math.max(...[header, ...body].map((r) => (r[i] || "").replace(/[`*]/g, "").length), 6));
  const total = lens.reduce((a, b) => a + b, 0);
  let widths = lens.map((l) => Math.max(1200, Math.round((l / total) * CONTENT_WIDTH)));
  const scale = CONTENT_WIDTH / widths.reduce((a, b) => a + b, 0);
  widths = widths.map((w) => Math.floor(w * scale));
  widths[cols - 1] += CONTENT_WIDTH - widths.reduce((a, b) => a + b, 0);
  const border = { style: BorderStyle.SINGLE, size: 4, color: "D4D4D8" };
  const borders = { top: border, bottom: border, left: border, right: border };
  const makeRow = (cells, isHeader) =>
    new TableRow({
      tableHeader: isHeader,
      children: cells.map((c, i) =>
        new TableCell({
          width: { size: widths[i], type: WidthType.DXA },
          borders,
          shading: isHeader ? { type: ShadingType.CLEAR, fill: "EDE9FE", color: "auto" } : undefined,
          margins: { top: 60, bottom: 60, left: 100, right: 100 },
          children: [new Paragraph({ children: inlineRuns(c, isHeader ? { bold: true, size: 20 } : { size: 20 }), spacing: { after: 0, line: 264 } })],
        })),
    });
  return new Table({
    width: { size: CONTENT_WIDTH, type: WidthType.DXA },
    columnWidths: widths,
    rows: [makeRow(header, true), ...body.map((r) => makeRow(r, false))],
  });
}

for (let i = 0; i < lines.length; i++) {
  const line = lines[i];

  if (line.startsWith("```")) {
    const code = [];
    for (i++; i < lines.length && !lines[i].startsWith("```"); i++) code.push(lines[i]);
    code.forEach((c, idx) =>
      children.push(new Paragraph({
        children: [new TextRun({ text: c || " ", font: CODE_FONT, size: 18 })],
        shading: { type: ShadingType.CLEAR, fill: "F4F4F5", color: "auto" },
        spacing: { before: idx === 0 ? 120 : 0, after: idx === code.length - 1 ? 160 : 0, line: 260 },
        indent: { left: 120, right: 120 },
      })));
    continue;
  }

  const h = /^(#{1,4}) (.*)$/.exec(line);
  if (h) {
    const level = h[1].length;
    if (level === 1 && !titleDone) {
      titleDone = true;
      children.push(new Paragraph({ heading: HeadingLevel.TITLE, children: inlineRuns(h[2]) }));
    } else {
      children.push(new Paragraph({
        heading: headingLevels[level - 1],
        pageBreakBefore: level === 1 || (level === 2 && /^Module \d+:/.test(h[2]) && !/not started/.test(h[2])),
        children: inlineRuns(h[2]),
      }));
    }
    continue;
  }

  if (line.trim().startsWith("|")) {
    const rows = [];
    for (; i < lines.length && lines[i].trim().startsWith("|"); i++) rows.push(splitRow(lines[i]));
    i--;
    children.push(buildTable(rows));
    children.push(new Paragraph({ children: [], spacing: { after: 120 } }));
    continue;
  }

  if (/^- /.test(line)) {
    children.push(new Paragraph({ numbering: { reference: "bullets", level: 0 }, children: inlineRuns(line.slice(2)) }));
    continue;
  }

  const num = /^(\d+)\. (.*)$/.exec(line);
  if (num) {
    if (num[1] === "1") listInstance++;
    children.push(new Paragraph({
      numbering: { reference: "numbers", level: 0, instance: listInstance },
      children: inlineRuns(num[2]),
    }));
    continue;
  }

  if (line.startsWith("> ")) {
    children.push(new Paragraph({
      children: inlineRuns(line.slice(2), { italics: true, color: "52525B" }),
      border: { left: { style: BorderStyle.SINGLE, size: 18, color: ACCENT, space: 8 } },
      indent: { left: 240 },
      spacing: { before: 120, after: 160 },
    }));
    continue;
  }

  if (line.trim() === "" || line.trim() === "---") continue;

  children.push(new Paragraph({ children: inlineRuns(line) }));
}

const heading = (size, color, before, after) => ({
  run: { font: BODY_FONT, size, bold: true, color },
  paragraph: { spacing: { before, after }, keepNext: true },
});

const doc = new Document({
  creator: "CoShare",
  title: "Learn Native Android",
  styles: {
    default: {
      document: { run: { font: BODY_FONT, size: 22 }, paragraph: { spacing: { after: 120, line: 288 } } },
      title: { run: { font: BODY_FONT, size: 48, bold: true, color: ACCENT }, paragraph: { spacing: { before: 0, after: 240 } } },
      heading1: heading(36, ACCENT, 0, 200),
      heading2: heading(30, "18181B", 360, 160),
      heading3: heading(26, ACCENT, 320, 120),
      heading4: heading(23, "3F3F46", 240, 80),
    },
  },
  numbering: {
    config: [
      { reference: "bullets", levels: [{ level: 0, format: LevelFormat.BULLET, text: "•", alignment: AlignmentType.LEFT,
        style: { paragraph: { indent: { left: 720, hanging: 360 } } } }] },
      { reference: "numbers", levels: [{ level: 0, format: LevelFormat.DECIMAL, text: "%1.", alignment: AlignmentType.LEFT,
        style: { paragraph: { indent: { left: 720, hanging: 360 } } } }] },
    ],
  },
  sections: [{
    properties: { page: { margin: { top: 1440, bottom: 1440, left: 1440, right: 1440 } } },
    footers: {
      default: new Footer({ children: [new Paragraph({ alignment: AlignmentType.CENTER,
        children: [new TextRun({ children: [PageNumber.CURRENT], size: 18, color: "71717A" })] })] }),
    },
    children,
  }],
});

Packer.toBuffer(doc).then((buf) => {
  fs.writeFileSync(output, buf);
  console.log(`Wrote ${path.relative(process.cwd(), output)}`);
});
