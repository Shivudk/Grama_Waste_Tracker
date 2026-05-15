import mongoose from "mongoose";

const common = {
  name: { type: String, required: true, trim: true },
  key: { type: String, required: true, index: true },
  keywords: [{ type: String, index: true }]
};

const districtSchema = new mongoose.Schema(common, { timestamps: true });
districtSchema.index({ key: 1 }, { unique: true });

const talukSchema = new mongoose.Schema({
  ...common,
  districtId: { type: mongoose.Schema.Types.ObjectId, ref: "District", required: true, index: true }
}, { timestamps: true });
talukSchema.index({ districtId: 1, key: 1 }, { unique: true });

const hobliSchema = new mongoose.Schema({
  ...common,
  talukId: { type: mongoose.Schema.Types.ObjectId, ref: "Taluk", required: true, index: true }
}, { timestamps: true });
hobliSchema.index({ talukId: 1, key: 1 }, { unique: true });

const gramPanchayatSchema = new mongoose.Schema({
  ...common,
  hobliId: { type: mongoose.Schema.Types.ObjectId, ref: "Hobli", required: true, index: true }
}, { timestamps: true });
gramPanchayatSchema.index({ hobliId: 1, key: 1 }, { unique: true });

export const District = mongoose.model("District", districtSchema);
export const Taluk = mongoose.model("Taluk", talukSchema);
export const Hobli = mongoose.model("Hobli", hobliSchema);
export const GramPanchayat = mongoose.model("GramPanchayat", gramPanchayatSchema);

export function makeKey(value) {
  return String(value ?? "").trim().toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, "");
}

export function keywords(value) {
  return String(value ?? "").toLowerCase().split(/[^a-z0-9]+/).filter(Boolean);
}
