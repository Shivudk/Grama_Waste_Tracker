import "dotenv/config";
import { readFile } from "node:fs/promises";
import mongoose from "mongoose";
import { District, GramPanchayat, Hobli, Taluk, keywords, makeKey } from "../models/hierarchy.models.js";

const mongoUri = process.env.MONGODB_URI ?? "mongodb://127.0.0.1:27017/gram_waste_tracker";
const dataUrl = new URL("../../../app/src/main/assets/karnataka_master_database.json", import.meta.url);
const data = JSON.parse(await readFile(dataUrl, "utf8"));

await mongoose.connect(mongoUri);
await Promise.all([
  District.deleteMany({}),
  Taluk.deleteMany({}),
  Hobli.deleteMany({}),
  GramPanchayat.deleteMany({})
]);

let talukCount = 0;
let hobliCount = 0;
let gramPanchayatCount = 0;

for (const districtInput of data.districts ?? []) {
  const districtName = districtInput.districtName ?? districtInput.name;
  const district = await District.create({
    name: districtName,
    key: makeKey(districtName),
    keywords: keywords(districtName)
  });

  for (const talukInput of districtInput.taluks ?? []) {
    const talukName = talukInput.talukName ?? talukInput.name;
    const taluk = await Taluk.create({
      name: talukName,
      key: makeKey(talukName),
      districtId: district._id,
      keywords: keywords(`${districtName} ${talukName}`)
    });
    talukCount += 1;

    const hobliNames = (talukInput.hoblis?.length ? talukInput.hoblis : [`${talukName} Hobli`]);
    const gps = talukInput.gramPanchayats?.length ? talukInput.gramPanchayats : [talukName];

    for (const hobliName of hobliNames) {
      const hobli = await Hobli.create({
        name: hobliName,
        key: makeKey(hobliName),
        talukId: taluk._id,
        keywords: keywords(`${districtName} ${talukName} ${hobliName}`)
      });
      hobliCount += 1;

      for (const gpName of gps) {
        await GramPanchayat.updateOne(
          { hobliId: hobli._id, key: makeKey(gpName) },
          {
            name: gpName,
            key: makeKey(gpName),
            hobliId: hobli._id,
            keywords: keywords(`${districtName} ${talukName} ${hobliName} ${gpName}`)
          },
          { upsert: true }
        );
      }
      gramPanchayatCount += gps.length;
    }
  }
}

console.log(`Seeded ${data.districts?.length ?? 0} districts, ${talukCount} taluks, ${hobliCount} hoblis, ${gramPanchayatCount} gram panchayat entries.`);
await mongoose.disconnect();
