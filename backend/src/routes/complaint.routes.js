import { Router } from "express";
import { Assignment, Complaint, User } from "../models/app.models.js";

const router = Router();

router.get("/", async (req, res, next) => {
  try {
    const query = {};
    for (const key of ["status", "reporterId", "assignedDriverId", "gramPanchayatKey", "panchayatKey"]) {
      if (req.query[key]) query[key] = req.query[key];
    }
    const complaints = await Complaint.find(query).sort({ createdAt: -1 });
    res.json(complaints);
  } catch (error) {
    next(error);
  }
});

router.post("/", async (req, res, next) => {
  try {
    const complaint = await Complaint.create(req.body);
    req.app.get("io")?.to(`gp:${complaint.gramPanchayatKey || complaint.panchayatKey}`).emit("complaint:created", complaint);
    res.status(201).json(complaint);
  } catch (error) {
    next(error);
  }
});

router.patch("/:id/status", async (req, res, next) => {
  try {
    const values = {
      status: req.body.status,
      comments: req.body.comments ?? undefined,
      rejectionReason: req.body.rejectionReason ?? undefined,
      completedAt: ["SOLVED", "RESOLVED"].includes(req.body.status) ? Date.now() : undefined
    };
    const complaint = await Complaint.findByIdAndUpdate(req.params.id, compact(values), { new: true });
    if (!complaint) return res.status(404).json({ error: "Complaint not found" });
    req.app.get("io")?.to(`gp:${complaint.gramPanchayatKey || complaint.panchayatKey}`).emit("complaint:updated", complaint);
    res.json(complaint);
  } catch (error) {
    next(error);
  }
});

router.post("/:id/assign", async (req, res, next) => {
  try {
    const complaint = await Complaint.findById(req.params.id);
    const driver = await User.findById(req.body.driverId);
    if (!complaint) return res.status(404).json({ error: "Complaint not found" });
    if (!driver || driver.role !== "TRACTOR_DRIVER" || driver.status !== "ACTIVE") {
      return res.status(400).json({ error: "Select an active driver" });
    }
    const assignment = await Assignment.create({
      reportId: complaint.id,
      driverId: driver.id,
      driverName: driver.name,
      assignedBy: req.body.adminId ?? "",
      priority: complaint.priority,
      district: complaint.district,
      districtKey: complaint.districtKey,
      taluk: complaint.taluk,
      talukKey: complaint.talukKey,
      hobli: complaint.hobli,
      hobliKey: complaint.hobliKey,
      gramPanchayat: complaint.gramPanchayat,
      gramPanchayatKey: complaint.gramPanchayatKey,
      panchayatName: complaint.panchayatName,
      panchayatKey: complaint.panchayatKey
    });
    complaint.assignmentId = assignment.id;
    complaint.assignedDriverId = driver.id;
    complaint.assignedDriverName = driver.name;
    complaint.assignmentStatus = "PENDING";
    complaint.status = "ASSIGNED";
    await complaint.save();
    req.app.get("io")?.to(`worker:${driver.id}`).emit("assignment:created", assignment);
    res.status(201).json({ complaint, assignment });
  } catch (error) {
    next(error);
  }
});

function compact(values) {
  return Object.fromEntries(Object.entries(values).filter(([, value]) => value !== undefined));
}

export default router;
