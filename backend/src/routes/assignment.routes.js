import { Router } from "express";
import { Assignment, Complaint, DriverTracking } from "../models/app.models.js";

const router = Router();

router.get("/", async (req, res, next) => {
  try {
    const query = {};
    for (const key of ["driverId", "status", "gramPanchayatKey", "panchayatKey"]) {
      if (req.query[key]) query[key] = req.query[key];
    }
    res.json(await Assignment.find(query).sort({ assignedAt: -1 }));
  } catch (error) {
    next(error);
  }
});

router.patch("/:id/status", async (req, res, next) => {
  try {
    const status = req.body.status;
    const values = { status };
    if (status === "IN_PROGRESS") values.acceptedAt = Date.now();
    if (status === "COMPLETED") values.completedAt = Date.now();
    const assignment = await Assignment.findByIdAndUpdate(req.params.id, values, { new: true });
    if (!assignment) return res.status(404).json({ error: "Assignment not found" });
    await Complaint.findByIdAndUpdate(assignment.reportId, {
      assignmentStatus: status,
      status: status === "COMPLETED" ? "SOLVED" : status === "IN_PROGRESS" ? "IN_PROGRESS" : "ASSIGNED"
    });
    req.app.get("io")?.to(`worker:${assignment.driverId}`).emit("assignment:updated", assignment);
    res.json(assignment);
  } catch (error) {
    next(error);
  }
});

router.get("/tracking", async (req, res, next) => {
  try {
    const query = {};
    if (req.query.gramPanchayatKey) query.gramPanchayatKey = req.query.gramPanchayatKey;
    if (req.query.driverId) query._id = req.query.driverId;
    res.json(await DriverTracking.find(query).sort({ lastActiveAt: -1 }));
  } catch (error) {
    next(error);
  }
});

router.put("/tracking/:driverId", async (req, res, next) => {
  try {
    const tracking = await DriverTracking.findByIdAndUpdate(
      req.params.driverId,
      { ...req.body, _id: req.params.driverId, lastActiveAt: Date.now(), online: req.body.online ?? true },
      { new: true, upsert: true }
    );
    req.app.get("io")?.to(`gp:${tracking.gramPanchayatKey || tracking.panchayatKey}`).emit("tracking:updated", tracking);
    res.json(tracking);
  } catch (error) {
    next(error);
  }
});

export default router;
