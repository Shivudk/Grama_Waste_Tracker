import { readFile } from "node:fs/promises";
import { Router } from "express";
import { District, GramPanchayat, Hobli, Taluk, makeKey } from "../models/hierarchy.models.js";

const router = Router();
let cachedMasterData;

router.get("/", async (_, res, next) => {
  try {
    const fromMongo = await District.countDocuments();
    if (fromMongo > 0) {
      const districts = await District.find().sort({ name: 1 }).lean();
      const taluks = await Taluk.find().sort({ name: 1 }).lean();
      const hoblis = await Hobli.find().sort({ name: 1 }).lean();
      const gramPanchayats = await GramPanchayat.find().sort({ name: 1 }).lean();
      res.json(toHierarchy(districts, taluks, hoblis, gramPanchayats));
      return;
    }
    res.json(await masterData());
  } catch (error) {
    next(error);
  }
});

router.get("/districts", async (_, res, next) => {
  try {
    const data = await masterData();
    res.json(data.districts.map((district) => ({
      name: district.districtName ?? district.name,
      key: makeKey(district.districtName ?? district.name)
    })));
  } catch (error) {
    next(error);
  }
});

router.get("/taluks", async (req, res, next) => {
  try {
    const districtKey = makeKey(req.query.district);
    const data = await masterData();
    const district = data.districts.find((item) => makeKey(item.districtName ?? item.name) === districtKey);
    res.json((district?.taluks ?? []).map((taluk) => ({
      name: taluk.talukName ?? taluk.name,
      key: makeKey(taluk.talukName ?? taluk.name)
    })));
  } catch (error) {
    next(error);
  }
});

router.get("/gram-panchayats", async (req, res, next) => {
  try {
    const districtKey = makeKey(req.query.district);
    const talukKey = makeKey(req.query.taluk);
    const data = await masterData();
    const district = data.districts.find((item) => makeKey(item.districtName ?? item.name) === districtKey);
    const taluk = district?.taluks?.find((item) => makeKey(item.talukName ?? item.name) === talukKey);
    res.json(taluk?.gramPanchayats ?? []);
  } catch (error) {
    next(error);
  }
});

async function masterData() {
  if (!cachedMasterData) {
    const url = new URL("../../../app/src/main/assets/karnataka_master_database.json", import.meta.url);
    cachedMasterData = JSON.parse(await readFile(url, "utf8"));
  }
  return cachedMasterData;
}

function toHierarchy(districts, taluks, hoblis, gramPanchayats) {
  return {
    state: "Karnataka",
    totalDistricts: districts.length,
    districts: districts.map((district) => {
      const districtTaluks = taluks.filter((taluk) => String(taluk.districtId) === String(district._id));
      return {
        districtName: district.name,
        taluks: districtTaluks.map((taluk) => {
          const talukHoblis = hoblis.filter((hobli) => String(hobli.talukId) === String(taluk._id));
          return {
            talukName: taluk.name,
            hoblis: talukHoblis.map((hobli) => hobli.name),
            gramPanchayats: gramPanchayats
              .filter((gp) => talukHoblis.some((hobli) => String(gp.hobliId) === String(hobli._id)))
              .map((gp) => gp.name)
          };
        })
      };
    })
  };
}

export default router;
