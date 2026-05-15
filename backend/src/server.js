import "dotenv/config";
import express from "express";
import cors from "cors";
import helmet from "helmet";
import { createServer } from "node:http";
import { Server } from "socket.io";
import mongoose from "mongoose";
import hierarchyRoutes from "./routes/hierarchy.routes.js";
import complaintRoutes from "./routes/complaint.routes.js";
import notificationRoutes from "./routes/notification.routes.js";
import userRoutes from "./routes/user.routes.js";
import assignmentRoutes from "./routes/assignment.routes.js";

const app = express();
const httpServer = createServer(app);
export const io = new Server(httpServer, {
  cors: { origin: process.env.CORS_ORIGIN?.split(",") ?? "*" }
});

app.use(helmet());
app.use(cors({ origin: process.env.CORS_ORIGIN?.split(",") ?? "*" }));
app.use(express.json({ limit: "12mb" }));
app.set("io", io);

app.use("/api/hierarchy", hierarchyRoutes);
app.use("/api/complaints", complaintRoutes);
app.use("/api/notifications", notificationRoutes);
app.use("/api/users", userRoutes);
app.use("/api/assignments", assignmentRoutes);

app.get("/health", (_, res) => res.json({ ok: true }));

io.on("connection", (socket) => {
  socket.on("join:gramPanchayat", (gramPanchayatKey) => {
    if (gramPanchayatKey) socket.join(`gp:${gramPanchayatKey}`);
  });
  socket.on("join:user", (userId) => {
    if (userId) socket.join(`user:${userId}`);
  });
  socket.on("join:worker", (workerId) => {
    if (workerId) socket.join(`worker:${workerId}`);
  });
});

const port = Number(process.env.PORT ?? 8080);
await mongoose.connect(process.env.MONGODB_URI ?? "mongodb://127.0.0.1:27017/gram_waste_tracker");
httpServer.listen(port, () => console.log(`Gram Waste backend listening on ${port}`));

app.use((error, _req, res, _next) => {
  console.error(error);
  res.status(error.statusCode ?? 500).json({ error: error.message ?? "Server error" });
});
