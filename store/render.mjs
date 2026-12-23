// The Google Play pictures: node render.mjs <dir of raw screens> <out dir>
import { createRequire } from "node:module";
import { readFileSync, mkdirSync, existsSync } from "node:fs";
const require = createRequire(process.env.HOME + "/.founden-tools/node_modules/");
const { chromium } = require("playwright");
const [raw, out] = process.argv.slice(2);
mkdirSync(out, { recursive: true });
const ARM = "M12 46.23L20.52 12.13L32.33 14.1L30.36 21.31L26.21 21.31L26.21 36.83L28.39 36.83C31.67 30.49 39.32 26.99 45.44 28.74C53.22 30.96 54.62 44.04 46.75 48.85C40.78 52.5 24.24 54.1 12 46.23Z";
const img = (f) => `data:image/png;base64,${readFileSync(`${raw}/${f}.png`).toString("base64")}`;
const base = `*{margin:0;box-sizing:border-box}body{background:#1769E8;color:#fff;font-family:Roboto,-apple-system,"SF Pro Display",sans-serif;overflow:hidden;-webkit-font-smoothing:antialiased}`;
const phone = (f, words) => `<style>${base}body{width:1080px;height:1920px;text-align:center}h1{font-size:82px;line-height:1.1;font-weight:700;letter-spacing:-.02em;padding:92px 60px 60px;white-space:pre-line}
.s{width:832px;margin:0 auto;border-radius:52px 52px 0 0;overflow:hidden;box-shadow:0 24px 80px rgba(0,0,0,.28);height:1600px;background:#f5f5f5}.s img{width:100%;display:block}</style><h1>${words}</h1><div class=s><img src="${img(f)}"></div>`;
const shots = [
  ["compare", "01-compare", "What ED meds cost,\nseller by seller"],
  ["lowest", "02-lowest", "FDA-approved generics,\nlowest price first"],
  ["offer", "03-offer", "The whole price,\nand what it includes"],
  ["cost", "04-cost", "What it adds up to\nin a month and a year"],
  ["saved", "05-saved", "Private refill\nreminders"],
  ["filtered", "06-filtered", "Only sellers that\nserve your state"],
];
const pages = [
  ["icon-512", 512, 512, `<style>${base}svg{width:512px;height:512px;display:block}</style><svg viewBox="0 0 64 64"><g transform="translate(32 32) scale(1.02) translate(-32 -32)"><path fill="#fff" d="${ARM}"/></g></svg>`],
  ["feature-1024x500", 1024, 500, `<style>${base}body{width:1024px;height:500px;display:flex;align-items:center;padding-left:72px}svg{width:92px;height:92px;margin-left:-14px}h1{font-size:62px;line-height:1.06;font-weight:700;letter-spacing:-.02em;margin:18px 0 16px}p{font-size:27px;line-height:1.35;opacity:.92}.l{width:500px}.p{position:absolute;left:648px;top:64px;width:310px;border-radius:26px 26px 0 0;overflow:hidden;box-shadow:0 18px 50px rgba(0,0,0,.3);height:440px;background:#f5f5f5}.p img{width:100%;display:block}</style>
   <div class=l><svg viewBox="8 8 48 48"><path fill="#fff" d="${ARM}"/></svg><h1>ED med prices, compared</h1><p>What US clinics and pharmacies charge for the same medicine</p></div>${existsSync(`${raw}/compare.png`) ? `<div class=p><img src="${img("compare")}"></div>` : ""}`],
  ["windows-logo-1080", 1080, 1080, `<style>${base}svg{width:1080px;height:1080px;display:block}</style><svg viewBox="0 0 64 64"><g transform="translate(32 32) scale(.92) translate(-32 -32)"><path fill="#fff" d="${ARM}"/></g></svg>`],
  ["windows-poster-720x1080", 720, 1080, `<style>${base}body{width:720px;height:1080px;text-align:center}svg{width:400px;height:400px;margin-top:210px}h1{font-size:76px;line-height:1.06;font-weight:700;letter-spacing:-.02em;margin-top:64px}</style><svg viewBox="8 8 48 48"><path fill="#fff" d="${ARM}"/></svg><h1>ED Med Prices</h1>`],
  ...shots.filter(([f]) => existsSync(`${raw}/${f}.png`)).map(([f, name, words]) => [`phone-${name}`, 1080, 1920, phone(f, words)]),
];
const browser = await chromium.launch({ headless: true, channel: "chrome" }).catch(() => chromium.launch({ headless: true }));
const page = await browser.newPage();
for (const [name, width, height, html] of pages) {
  await page.setViewportSize({ width, height });
  await page.setContent(`<!doctype html><meta charset=utf-8>${html}`, { waitUntil: "load" });
  await page.screenshot({ path: `${out}/${name}.png` });
  console.log(name);
}
await browser.close();
