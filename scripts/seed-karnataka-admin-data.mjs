import { readFile } from "node:fs/promises";
import { request } from "node:https";

const databaseUrl = process.env.FIREBASE_DATABASE_URL;
const authToken = process.env.FIREBASE_AUTH_TOKEN;
const seedPath = new URL("./karnataka_admin_seed.json", import.meta.url);

if (!databaseUrl) {
  throw new Error("Set FIREBASE_DATABASE_URL, for example https://your-project-default-rtdb.firebaseio.com");
}

const payload = JSON.parse(await readFile(seedPath, "utf8"));
const target = new URL(`${databaseUrl.replace(/\/$/, "")}/masterData/karnataka.json${authToken ? `?auth=${authToken}` : ""}`);

await putJson(target, payload);
console.log(`Seeded ${payload.districts.length} Karnataka district record(s) to ${target.origin}/masterData/karnataka`);

function putJson(url, body) {
  return new Promise((resolve, reject) => {
    const req = request(
      url,
      {
        method: "PUT",
        headers: {
          "Content-Type": "application/json"
        }
      },
      (res) => {
        const chunks = [];
        res.on("data", (chunk) => chunks.push(chunk));
        res.on("end", () => {
          const text = Buffer.concat(chunks).toString("utf8");
          if (res.statusCode < 200 || res.statusCode >= 300) {
            reject(new Error(`Firebase returned ${res.statusCode}: ${text}`));
            return;
          }
          resolve(text);
        });
      }
    );
    req.on("error", reject);
    req.end(JSON.stringify(body));
  });
}
