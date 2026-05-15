import { Router } from "express";
import { User } from "../models/app.models.js";

const router = Router();

router.get("/", async (req, res, next) => {
  try {
    const query = {};
    for (const key of ["role", "status", "gramPanchayatKey", "panchayatKey"]) {
      if (req.query[key]) query[key] = req.query[key];
    }
    res.json(await User.find(query).sort({ createdAt: -1 }));
  } catch (error) {
    next(error);
  }
});

router.post("/", async (req, res, next) => {
  try {
    const id = req.body.id || req.body.phone;
    if (!id) return res.status(400).json({ error: "id or phone is required" });
    const user = await User.findByIdAndUpdate(id, { ...req.body, _id: id }, { new: true, upsert: true });
    res.status(201).json(user);
  } catch (error) {
    next(error);
  }
});

router.patch("/:id/approve-driver", async (req, res, next) => {
  try {
    const user = await User.findOneAndUpdate(
      { _id: req.params.id, role: "TRACTOR_DRIVER" },
      { status: "ACTIVE", approvedBy: req.body.adminId ?? "", approvedAt: Date.now() },
      { new: true }
    );
    if (!user) return res.status(404).json({ error: "Driver not found" });
    req.app.get("io")?.to(`user:${user.id}`).emit("driver:approved", user);
    res.json(user);
  } catch (error) {
    next(error);
  }
});

router.patch("/:id/reject-driver", async (req, res, next) => {
  try {
    const user = await User.findOneAndUpdate(
      { _id: req.params.id, role: "TRACTOR_DRIVER" },
      { status: "REJECTED", approvedBy: req.body.adminId ?? "", approvedAt: Date.now() },
      { new: true }
    );
    if (!user) return res.status(404).json({ error: "Driver not found" });
    req.app.get("io")?.to(`user:${user.id}`).emit("driver:rejected", user);
    res.json(user);
  } catch (error) {
    next(error);
  }
});

export default router;
