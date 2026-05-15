import { Router } from "express";
import { AppNotification, Feedback } from "../models/app.models.js";

const router = Router();

router.get("/", async (req, res, next) => {
  try {
    const query = {};
    for (const key of ["userId", "role", "gramPanchayatKey", "panchayatKey"]) {
      if (req.query[key]) query[key] = req.query[key];
    }
    res.json(await AppNotification.find(query).sort({ createdAt: -1 }));
  } catch (error) {
    next(error);
  }
});

router.post("/", async (req, res, next) => {
  try {
    const notification = await AppNotification.create(req.body);
    const io = req.app.get("io");
    if (notification.userId) io?.to(`user:${notification.userId}`).emit("notification:created", notification);
    if (notification.gramPanchayatKey || notification.panchayatKey) {
      io?.to(`gp:${notification.gramPanchayatKey || notification.panchayatKey}`).emit("notification:created", notification);
    }
    res.status(201).json(notification);
  } catch (error) {
    next(error);
  }
});

router.patch("/:id/read", async (req, res, next) => {
  try {
    const notification = await AppNotification.findByIdAndUpdate(req.params.id, { read: true }, { new: true });
    if (!notification) return res.status(404).json({ error: "Notification not found" });
    res.json(notification);
  } catch (error) {
    next(error);
  }
});

router.get("/feedback", async (req, res, next) => {
  try {
    const query = {};
    if (req.query.gramPanchayatKey) query.gramPanchayatKey = req.query.gramPanchayatKey;
    res.json(await Feedback.find(query).sort({ createdAt: -1 }));
  } catch (error) {
    next(error);
  }
});

router.post("/feedback", async (req, res, next) => {
  try {
    const feedback = await Feedback.create(req.body);
    req.app.get("io")?.to(`gp:${feedback.gramPanchayatKey || feedback.panchayatKey}`).emit("feedback:created", feedback);
    res.status(201).json(feedback);
  } catch (error) {
    next(error);
  }
});

export default router;
